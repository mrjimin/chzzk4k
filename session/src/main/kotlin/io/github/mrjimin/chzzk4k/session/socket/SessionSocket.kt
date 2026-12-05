package io.github.mrjimin.chzzk4k.session.socket

import io.github.mrjimin.chzzk4k.Chzzk
import io.github.mrjimin.chzzk4k.ChzzkException
import io.github.mrjimin.chzzk4k.chat.ChatService
import io.github.mrjimin.chzzk4k.internal.ChzzkJson
import io.github.mrjimin.chzzk4k.internal.decode
import io.github.mrjimin.chzzk4k.session.SessionEventType
import io.github.mrjimin.chzzk4k.session.SessionType
import io.github.mrjimin.chzzk4k.session.socket.SocketIoProtocol.Packet
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * 공식 세션 소켓 연결. [events]를 먼저 collect한 뒤 [connect], 필요한 이벤트는 [subscribe]
 *
 * @property type 세션 종류
 */
class SessionSocket internal constructor(
    private val chzzk: Chzzk,
    val type: SessionType,
    private val autoReconnect: Boolean,
    private val webSocketClient: HttpClient,
    private val ownsWebSocketClient: Boolean,
) : AutoCloseable {

    private val _events = MutableSharedFlow<SessionEvent>(
        extraBufferCapacity = EVENT_BUFFER_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /** 세션 이벤트. 최대 512개 버퍼, 넘치면 오래된 것부터 버림 */
    val events: SharedFlow<SessionEvent> = _events.asSharedFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lifecycleLock = Mutex()
    private var connectionJob: Job? = null

    /** 재연결 후에도 다시 구독할 이벤트 */
    private val subscriptions: MutableSet<SessionEventType> = ConcurrentHashMap.newKeySet()

    /** [disconnect], [close]가 불렸으면 true. 재연결 중단 */
    @Volatile
    private var stopRequested = false

    /** [close]가 불렸으면 true. 다시 연결 불가 */
    @Volatile
    private var closed = false

    /** 지금 세션 키. 연결 전이면 null */
    @Volatile
    var sessionKey: String? = null
        private set

    /** 연결돼 있으면 true */
    val isConnected: Boolean get() = sessionKey != null

    /** 서버가 연결을 닫은 이유 */
    private class SessionEnd(val reason: String?)

    /** `SYSTEM` 메시지 원본 */
    @Serializable
    private data class SystemMessage(val type: String = "", val data: JsonObject? = null)

    /** `SYSTEM` 메시지의 `data` 원본 */
    @Serializable
    private data class SystemData(
        val sessionKey: String? = null,
        val eventType: SessionEventType? = null,
        val channelId: String? = null,
    )

    /** 연결 후 `connected` 메시지와 구독 적용까지 대기. 첫 연결 실패는 예외, 이후 끊김은 [SessionEvent.Closed] */
    suspend fun connect() {
        val handshake = CompletableDeferred<Unit>()
        val job = lifecycleLock.withLock {
            check(!closed) { "This session is already closed!" }
            check(connectionJob?.isActive != true) { "Already connected!" }
            stopRequested = false
            scope.launch { runConnectionLoop(handshake) }.also { connectionJob = it }
        }
        try {
            handshake.await()
        } catch (e: CancellationException) {
            job.cancel()
            throw e
        }
    }

    /** [eventType] 구독. 연결 전이면 연결될 때 적용, 재연결 후에도 유지 (OAuth 필요) */
    suspend fun subscribe(eventType: SessionEventType) {
        subscriptions.add(eventType)
        sessionKey?.let { chzzk.sessions.subscribe(it, eventType) }
    }

    /** [eventType] 구독 취소 */
    suspend fun unsubscribe(eventType: SessionEventType) {
        subscriptions.remove(eventType)
        sessionKey?.let { chzzk.sessions.unsubscribe(it, eventType) }
    }

    /** 연결 끊기. 다시 [connect] 가능, 구독 목록은 유지 */
    suspend fun disconnect() {
        stopRequested = true
        lifecycleLock.withLock {
            connectionJob?.cancelAndJoin()
            connectionJob = null
        }
    }

    /** 영구 종료. [Chzzk.sessionSocket]에 넘긴 클라이언트는 안 닫음 */
    override fun close() {
        closed = true
        stopRequested = true
        scope.cancel()
        if (ownsWebSocketClient) webSocketClient.close()
    }

    /** 세션 반복. 세션 주소는 매번 새로 발급, 첫 실패는 [connect]로 전달, 취소되면 대기 중인 [connect]도 깨움 */
    private suspend fun runConnectionLoop(handshake: CompletableDeferred<Unit>) {
        var isReconnect = false
        var backoffMillis = INITIAL_BACKOFF_MS
        try {
            while (true) {
                val sessionEnd: SessionEnd? = try {
                    runSession(isReconnect, handshake).also { backoffMillis = INITIAL_BACKOFF_MS }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (handshake.completeExceptionally(e)) return
                    _events.emit(SessionEvent.Failure(e))
                    null
                }

                val willReconnect = autoReconnect && !stopRequested
                _events.emit(SessionEvent.Closed(sessionEnd?.reason, willReconnect))
                if (!willReconnect) return

                delay(backoffMillis)
                backoffMillis = (backoffMillis * 2).coerceAtMost(MAX_BACKOFF_MS)
                isReconnect = true
            }
        } catch (e: CancellationException) {
            handshake.completeExceptionally(IllegalStateException("Disconnected before the session was connected"))
            withContext(NonCancellable) {
                _events.emit(SessionEvent.Closed("Closed by client", willReconnect = false))
            }
            throw e
        }
    }

    /** 세션 하나 처리. 메시지 하나를 못 읽으면 [SessionEvent.Failure]만 보내고 계속 */
    private suspend fun runSession(isReconnect: Boolean, handshake: CompletableDeferred<Unit>): SessionEnd {
        val sessionUrl = chzzk.sessions.createUrl(type)
        var connected = false

        var sessionEnd = SessionEnd(null)
        webSocketClient.webSocket(SocketIoProtocol.webSocketUrl(sessionUrl)) {
            val lastPongAt = AtomicLong(System.currentTimeMillis())
            var heartbeatJob: Job? = null
            try {
                for (frame in incoming) {
                    if (frame !is Frame.Text) continue
                    val packet = try {
                        SocketIoProtocol.parse(frame.readText())
                    } catch (e: Exception) {
                        _events.emit(SessionEvent.Failure(e))
                        continue
                    }
                    when (packet) {
                        is Packet.Open -> {
                            lastPongAt.set(System.currentTimeMillis())
                            heartbeatJob?.cancel()
                            heartbeatJob = launch { heartbeat(packet, lastPongAt) }
                        }
                        Packet.Ping -> send(Frame.Text(SocketIoProtocol.PONG))
                        Packet.Pong -> lastPongAt.set(System.currentTimeMillis())
                        Packet.Disconnected -> break
                        is Packet.Error -> throw ChzzkException.SessionUnavailable("Session error: ${packet.message}")
                        is Packet.Event -> {
                            val becameConnected = try {
                                handleEvent(packet, isReconnect)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                _events.emit(SessionEvent.Failure(e))
                                false
                            }
                            if (becameConnected) {
                                connected = true
                                handshake.complete(Unit)
                            }
                        }
                        Packet.Connected, Packet.Ignored -> Unit
                    }
                }
            } finally {
                heartbeatJob?.cancel()
                sessionKey = null
            }
            sessionEnd = SessionEnd(closeReason.await()?.message)
        }

        if (!connected) {
            throw ChzzkException.SessionUnavailable("The session server closed the connection before connecting")
        }
        return sessionEnd
    }

    /** 이벤트를 [SessionEvent]로 보냄. `connected` 메시지였으면 true */
    private suspend fun handleEvent(event: Packet.Event, isReconnect: Boolean): Boolean {
        val data = event.data ?: return false
        when (event.name) {
            "SYSTEM" -> return handleSystem(data, isReconnect)
            "CHAT" -> _events.emit(SessionEvent.Chat(data.decode()))
            "DONATION" -> _events.emit(SessionEvent.Donation(data.decode()))
            "SUBSCRIPTION" -> _events.emit(SessionEvent.Subscription(data.decode()))
        }
        return false
    }

    /** `SYSTEM` 메시지 처리. `connected`면 구독을 다시 적용하고 true */
    private suspend fun handleSystem(element: JsonElement, isReconnect: Boolean): Boolean {
        val message = ChzzkJson.decodeFromJsonElement<SystemMessage>(element)
        val data = message.data?.let { ChzzkJson.decodeFromJsonElement<SystemData>(it) } ?: SystemData()
        when (message.type.lowercase()) {
            "connected" -> {
                val key = data.sessionKey ?: throw ChzzkException.SessionUnavailable("The sessionKey is missing")
                sessionKey = key
                applySubscriptions(key)
                _events.emit(SessionEvent.Connected(key, isReconnect))
                return true
            }
            "subscribed" -> _events.emit(SessionEvent.Subscribed(data.eventType, data.channelId))
            "unsubscribed" -> _events.emit(SessionEvent.Unsubscribed(data.eventType, data.channelId))
            "revoked" -> {
                data.eventType?.let(subscriptions::remove)
                _events.emit(SessionEvent.Revoked(data.eventType, data.channelId))
            }
        }
        return false
    }

    /** 구독 목록을 새 세션에 적용. 실패한 건 [SessionEvent.Failure]로 알리고 계속 */
    private suspend fun applySubscriptions(sessionKey: String) {
        for (eventType in subscriptions.toList()) {
            try {
                chzzk.sessions.subscribe(sessionKey, eventType)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(SessionEvent.Failure(e))
            }
        }
    }

    /** 핑 간격마다 핑, 퐁이 한도 넘게 없으면 연결 종료 */
    private suspend fun DefaultClientWebSocketSession.heartbeat(open: Packet.Open, lastPongAt: AtomicLong) {
        while (true) {
            delay(open.pingIntervalMillis)
            if (System.currentTimeMillis() - lastPongAt.get() > open.pingIntervalMillis + open.pingTimeoutMillis) {
                close(CloseReason(CloseReason.Codes.GOING_AWAY, "Ping timeout"))
                return
            }
            send(Frame.Text(SocketIoProtocol.PING))
        }
    }

    internal companion object {
        const val INITIAL_BACKOFF_MS = 1_000L
        const val MAX_BACKOFF_MS = 30_000L
        const val EVENT_BUFFER_CAPACITY = 512
    }
}

/** 세션 소켓 연결 생성. 연결은 [SessionSocket.connect]. [httpClient]는 `WebSockets` 설치 필요 */
fun Chzzk.sessionSocket(
    type: SessionType = SessionType.USER,
    autoReconnect: Boolean = true,
    httpClient: HttpClient? = null,
): SessionSocket = SessionSocket(
    chzzk = this,
    type = type,
    autoReconnect = autoReconnect,
    webSocketClient = httpClient ?: HttpClient(CIO) { install(WebSockets) },
    ownsWebSocketClient = httpClient == null,
)

/** 세션으로 받은 채팅 숨기기 */
suspend fun ChatService.blind(chat: SessionChat) =
    blind(chat.chatChannelId, chat.messageTime, chat.senderChannelId)
