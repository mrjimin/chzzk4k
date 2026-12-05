package io.github.mrjimin.chzzk4k.chat.socket

import io.github.mrjimin.chzzk4k.Chzzk
import io.github.mrjimin.chzzk4k.ChzzkException
import io.github.mrjimin.chzzk4k.chat.socket.ChatProtocol.ServerFrame
import io.github.mrjimin.chzzk4k.internal.ChzzkUrls
import io.github.mrjimin.chzzk4k.internal.orNotFound
import io.github.mrjimin.chzzk4k.internal.stringField
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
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
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

/**
 * 한 채널의 채팅 연결. [events]를 먼저 collect한 뒤 [connect]
 *
 * @property channelId 방송 채널 ID
 */
class ChatSocket internal constructor(
    private val chzzk: Chzzk,
    val channelId: String,
    private val autoReconnect: Boolean,
    private val webSocketClient: HttpClient,
    private val ownsWebSocketClient: Boolean,
) : AutoCloseable {

    private val _events = MutableSharedFlow<ChatEvent>(
        extraBufferCapacity = EVENT_BUFFER_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /** 채팅 이벤트. 최대 512개 버퍼, 넘치면 오래된 것부터 버림 */
    val events: SharedFlow<ChatEvent> = _events.asSharedFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lifecycleLock = Mutex()
    private var connectionJob: Job? = null

    /** [disconnect], [close]가 불렸으면 true. 재연결 중단 */
    @Volatile
    private var stopRequested = false

    /** [close]가 불렸으면 true. 다시 연결 불가 */
    @Volatile
    private var closed = false

    @Volatile
    private var activeSession: ActiveSession? = null

    /** 핸드셰이크를 마친 연결 */
    private class ActiveSession(
        val socket: DefaultClientWebSocketSession,
        val chatChannelId: String,
        val sessionId: String,
    )

    /** 서버가 연결을 닫은 이유 */
    private class SessionEnd(val code: Int?, val reason: String?)

    /** 연결돼 있으면 true */
    val isConnected: Boolean get() = activeSession != null

    /** 연결 후 핸드셰이크까지 대기. 첫 연결 실패는 예외, 이후 끊김은 [ChatEvent.Closed] */
    suspend fun connect() {
        val handshake = CompletableDeferred<Unit>()
        val job = lifecycleLock.withLock {
            check(!closed) { "This chat is already closed!" }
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

    /** 연결 끊기. 다시 [connect] 가능 */
    suspend fun disconnect() {
        stopRequested = true
        lifecycleLock.withLock {
            connectionJob?.cancelAndJoin()
            connectionJob = null
        }
    }

    /** 채팅 전송. 로그인 필요 */
    suspend fun send(content: String) {
        chzzk.http.requireLogin("send chat")
        val session = checkNotNull(activeSession) { "Connect to send chat!" }
        val frame = ChatProtocol.sendChatFrame(
            chatChannelId = session.chatChannelId,
            channelId = channelId,
            sessionId = session.sessionId,
            content = content,
            sentAtMillis = System.currentTimeMillis(),
        )
        session.socket.send(Frame.Text(frame))
    }

    /** 최근 채팅 [count]개 요청. 결과는 [ChatEvent.RecentChats]로 옴 */
    suspend fun requestRecentChats(count: Int = DEFAULT_RECENT_CHAT_COUNT) {
        require(count in 1..MAX_RECENT_CHAT_COUNT) { "count must be in 1..$MAX_RECENT_CHAT_COUNT: $count" }
        val session = checkNotNull(activeSession) { "Connect to request recent chats!" }
        session.socket.send(Frame.Text(ChatProtocol.recentChatFrame(session.chatChannelId, session.sessionId, count)))
    }

    /** 영구 종료. [Chzzk.chatSocket]에 넘긴 클라이언트는 안 닫음 */
    override fun close() {
        closed = true
        stopRequested = true
        scope.cancel()
        if (ownsWebSocketClient) webSocketClient.close()
    }

    /** 세션 반복. 첫 실패는 [connect]로 전달, 서버 거절은 재연결 안 함, 취소되면 대기 중인 [connect]도 깨움 */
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

                    _events.emit(ChatEvent.Failure(e))
                    if (e is ChzzkException.ChatRejected) {
                        _events.emit(ChatEvent.Closed(null, e.message, willReconnect = false))
                        return
                    }
                    null
                }

                val willReconnect = autoReconnect && !stopRequested
                _events.emit(ChatEvent.Closed(sessionEnd?.code, sessionEnd?.reason, willReconnect))
                if (!willReconnect) return

                delay(backoffMillis)
                backoffMillis = (backoffMillis * 2).coerceAtMost(MAX_BACKOFF_MS)
                isReconnect = true
            }
        } catch (e: CancellationException) {
            handshake.completeExceptionally(IllegalStateException("Disconnected before the handshake completed"))
            withContext(NonCancellable) {
                _events.emit(ChatEvent.Closed(NORMAL_CLOSURE_CODE, "Closed by client", willReconnect = false))
            }
            throw e
        }
    }

    /** 세션 하나 처리. 깨진 프레임은 [ChatEvent.Failure]만 보내고 계속, 핸드셰이크 전 종료는 실패 처리 */
    private suspend fun runSession(isReconnect: Boolean, handshake: CompletableDeferred<Unit>): SessionEnd? {
        val http = chzzk.http
        val chatChannelId = chzzk.lives.chatChannelId(channelId)
        val userId = if (http.isAnonymous) "" else chzzk.users.me().userId.orEmpty()
        val accessToken = fetchChatAccessToken(chatChannelId)
        val url = "wss://kr-ss${chatServerNumber(channelId)}.chat.naver.com/chat"

        var handshakeCompleted = false
        var sessionEnd: SessionEnd? = null
        webSocketClient.webSocket(url) {
            val lastPingAt = AtomicLong(System.currentTimeMillis())
            val lastActivityAt = AtomicLong(lastPingAt.get())
            var keepAliveJob: Job? = null

            send(Frame.Text(ChatProtocol.connectFrame(chatChannelId, accessToken, userId, canSend = !http.isAnonymous)))
            try {
                for (frame in incoming) {
                    if (frame !is Frame.Text) continue

                    val serverFrame = try {
                        ChatProtocol.parse(frame.readText())
                    } catch (e: Exception) {
                        _events.emit(ChatEvent.Failure(e))
                        continue
                    }

                    when (serverFrame) {
                        ServerFrame.Ping -> send(Frame.Text(ChatProtocol.pongFrame()))
                        is ServerFrame.Connected -> {
                            handshakeCompleted = true
                            activeSession = ActiveSession(this, chatChannelId, serverFrame.sessionId)
                            keepAliveJob = launch { keepAlive(lastPingAt, lastActivityAt) }
                            _events.emit(ChatEvent.Connected(isReconnect))
                            handshake.complete(Unit)
                        }
                        is ServerFrame.ConnectRejected ->
                            throw ChzzkException.ChatRejected(serverFrame.returnCode, serverFrame.returnMessage)
                        is ServerFrame.Events -> {
                            lastActivityAt.set(System.currentTimeMillis())
                            serverFrame.events.forEach { _events.emit(it) }
                        }
                        is ServerFrame.RecentChats -> _events.emit(serverFrame.recentChats)
                        ServerFrame.Ignored -> Unit
                    }
                }
            } finally {
                keepAliveJob?.cancel()
                activeSession = null
            }

            val reason = closeReason.await()
            sessionEnd = SessionEnd(reason?.code?.toInt(), reason?.message)
        }

        if (!handshakeCompleted) {
            throw ChzzkException.ChatUnavailable("The chat server closed the connection before the handshake")
        }
        return sessionEnd
    }

    /** 마지막 핑 후 [PING_INTERVAL_MS] 또는 마지막 채팅 후 [IDLE_PING_MS]가 지나면 핑 */
    private suspend fun DefaultClientWebSocketSession.keepAlive(lastPingAt: AtomicLong, lastActivityAt: AtomicLong) {
        while (true) {
            delay(KEEP_ALIVE_CHECK_INTERVAL_MS)
            val now = System.currentTimeMillis()
            if (now - lastPingAt.get() >= PING_INTERVAL_MS || now - lastActivityAt.get() >= IDLE_PING_MS) {
                send(Frame.Text(ChatProtocol.pingFrame()))
                lastPingAt.set(now)
                lastActivityAt.set(now)
            }
        }
    }

    private suspend fun fetchChatAccessToken(chatChannelId: String): String =
        chzzk.http
            .get("${ChzzkUrls.GAME_API}/v1/chats/access-token?channelId=$chatChannelId&chatType=STREAMING")
            .orNotFound("Failed to fetch the chat access token")
            .stringField("accessToken")
            ?: throw ChzzkException.ChatUnavailable("The chat access token is missing")

    internal companion object {
        const val INITIAL_BACKOFF_MS = 1_000L
        const val MAX_BACKOFF_MS = 30_000L
        const val PING_INTERVAL_MS = 60_000L
        const val IDLE_PING_MS = 20_000L
        const val KEEP_ALIVE_CHECK_INTERVAL_MS = 1_000L
        const val NORMAL_CLOSURE_CODE = 1000
        const val EVENT_BUFFER_CAPACITY = 512
        const val CHAT_SERVER_COUNT = 9
        const val DEFAULT_RECENT_CHAT_COUNT = 50
        const val MAX_RECENT_CHAT_COUNT = 50

        /** 채널 ID 글자의 숫자 값 합으로 고른 1..9번 채팅 서버 (chzzk4j와 같은 방식) */
        fun chatServerNumber(channelId: String): Int =
            abs(channelId.sumOf { Character.getNumericValue(it) }) % CHAT_SERVER_COUNT + 1
    }
}

/** 채널 채팅 연결 생성. 연결은 [ChatSocket.connect]. [httpClient]는 `WebSockets` 설치 필요 */
fun Chzzk.chatSocket(
    channelId: String,
    autoReconnect: Boolean = true,
    httpClient: HttpClient? = null,
): ChatSocket = ChatSocket(
    chzzk = this,
    channelId = channelId,
    autoReconnect = autoReconnect,
    webSocketClient = httpClient ?: HttpClient(CIO) { install(WebSockets) },
    ownsWebSocketClient = httpClient == null,
)
