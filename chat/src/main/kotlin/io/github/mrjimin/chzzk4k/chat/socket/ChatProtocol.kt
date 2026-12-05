package io.github.mrjimin.chzzk4k.chat.socket

import io.github.mrjimin.chzzk4k.internal.ChzzkJson
import io.github.mrjimin.chzzk4k.internal.intField
import io.github.mrjimin.chzzk4k.internal.stringField
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import java.time.Instant

/** 채팅 WebSocket 프레임 생성과 해석. 네트워크와 무관 */
internal object ChatProtocol {

    /** 프레임 `cmd` 값 */
    object Command {
        const val PING = 0
        const val PONG = 10000
        const val CONNECT = 100
        const val CONNECTED = 10100
        const val REQUEST_RECENT_CHAT = 5101
        const val RECENT_CHAT = 15101
        const val SEND_CHAT = 3101
        const val CHAT = 93101
        const val DONATION = 93102
    }

    /** 채팅 `msgTypeCode` 값 */
    object MessageType {
        const val TEXT = 1
        const val DONATION = 10
        const val SUBSCRIPTION = 11
    }

    private const val PROTOCOL_VERSION = "3"
    private const val SERVICE_ID = "game"
    private const val CONNECT_TRANSACTION_ID = 1
    private const val RECENT_CHAT_TRANSACTION_ID = 2
    private const val SEND_CHAT_TRANSACTION_ID = 3
    private const val HANDSHAKE_SUCCESS = 0
    private const val SYSTEM_USER_ID = "@OPEN"

    /** 연결 요청. [canSend]면 `SEND`, 아니면 `READ` 권한 */
    fun connectFrame(chatChannelId: String, accessToken: String, userId: String, canSend: Boolean): String =
        buildJsonObject {
            put("cid", chatChannelId)
            put("svcid", SERVICE_ID)
            put("ver", PROTOCOL_VERSION)
            put("cmd", Command.CONNECT)
            put("tid", CONNECT_TRANSACTION_ID)
            put("bdy", buildJsonObject {
                put("accTkn", accessToken)
                put("auth", if (canSend) "SEND" else "READ")
                put("devName", "Google Chrome/141.0.0.0")
                put("devType", 2001)
                put("libVer", "4.9.3")
                put("locale", "ko-KR")
                put("osVer", "Windows/10")
                put("timezone", "Asia/Seoul")
                put("uid", userId)
            })
        }.toString()

    /** 연결 유지용 핑 */
    fun pingFrame(): String = heartbeatFrame(Command.PING)

    /** 서버 핑에 대한 퐁 */
    fun pongFrame(): String = heartbeatFrame(Command.PONG)

    private fun heartbeatFrame(command: Int): String = buildJsonObject {
        put("cmd", command)
        put("ver", PROTOCOL_VERSION)
    }.toString()

    /** 최근 채팅 [count]개 요청 */
    fun recentChatFrame(chatChannelId: String, sessionId: String, count: Int): String = buildJsonObject {
        put("cid", chatChannelId)
        put("svcid", SERVICE_ID)
        put("ver", PROTOCOL_VERSION)
        put("cmd", Command.REQUEST_RECENT_CHAT)
        put("tid", RECENT_CHAT_TRANSACTION_ID)
        put("sid", sessionId)
        put("bdy", buildJsonObject { put("recentMessageCount", count) })
    }.toString()

    /** 채팅 전송. `extras`는 JSON을 문자열로 한 번 더 감싼 값 */
    fun sendChatFrame(
        chatChannelId: String,
        channelId: String,
        sessionId: String,
        content: String,
        sentAtMillis: Long,
    ): String = buildJsonObject {
        put("cid", chatChannelId)
        put("svcid", SERVICE_ID)
        put("ver", PROTOCOL_VERSION)
        put("cmd", Command.SEND_CHAT)
        put("tid", SEND_CHAT_TRANSACTION_ID)
        put("sid", sessionId)
        put("bdy", buildJsonObject {
            put("extras", buildJsonObject {
                put("chatType", "STREAMING")
                put("osType", "PC")
                put("streamingChannelId", channelId)
                put("emojis", "")
            }.toString())
            put("msg", content)
            put("msgTime", sentAtMillis)
            put("msgTypeCode", MessageType.TEXT)
        })
    }.toString()

    /** 서버 프레임 해석 결과 */
    sealed interface ServerFrame {

        /** 서버 핑. 퐁으로 답해야 함 */
        data object Ping : ServerFrame

        /**
         * 연결 완료
         *
         * @property sessionId 채팅 전송용 세션 ID
         */
        data class Connected(val sessionId: String) : ServerFrame

        /**
         * 연결 거절
         *
         * @property returnCode 서버의 `retCode`
         * @property returnMessage 서버의 `retMsg`
         */
        data class ConnectRejected(val returnCode: Int, val returnMessage: String?) : ServerFrame

        /**
         * 채팅, 후원, 구독. 시스템 메시지는 빠짐
         *
         * @property events 이벤트
         */
        data class Events(val events: List<ChatEvent>) : ServerFrame

        /**
         * 최근 채팅 응답
         *
         * @property recentChats 최근 채팅 이벤트
         */
        data class RecentChats(val recentChats: ChatEvent.RecentChats) : ServerFrame

        /** 처리할 필요 없는 프레임 */
        data object Ignored : ServerFrame
    }

    /** 실시간 채팅 원본. [extras], [profile]은 JSON 문자열 */
    @Serializable
    private data class RawChat(
        @SerialName("uid") val userId: String? = null,
        @SerialName("msg") val content: String? = null,
        @SerialName("msgTypeCode") val typeCode: Int = MessageType.TEXT,
        @SerialName("ctime") val createdAtMillis: Long = 0,
        val extras: String? = null,
        val profile: String? = null,
    )

    /** 최근 채팅 원본. 필드명이 [RawChat]과 다름 */
    @Serializable
    private data class RawRecentChat(
        val userId: String? = null,
        val content: String? = null,
        @SerialName("messageTypeCode") val typeCode: Int = MessageType.TEXT,
        @SerialName("createTime") val createdAtMillis: Long = 0,
        val extras: String? = null,
        val profile: String? = null,
    )

    /** 최근 채팅 응답 본문 원본 */
    @Serializable
    private data class RawRecentChatBody(
        val messageList: List<JsonElement> = emptyList(),
        val userCount: Int = 0,
    )

    /** 텍스트 프레임 해석. JSON이 깨졌으면 예외 */
    fun parse(text: String): ServerFrame {
        val root = ChzzkJson.parseToJsonElement(text) as? JsonObject ?: return ServerFrame.Ignored
        return when (root.intField("cmd")) {
            Command.PING -> ServerFrame.Ping
            Command.CONNECTED -> parseHandshake(root)
            Command.CHAT, Command.DONATION -> {
                val chats = root["bdy"] as? JsonArray ?: return ServerFrame.Ignored
                ServerFrame.Events(chats.mapNotNull(::liveChatToEvent))
            }
            Command.RECENT_CHAT -> {
                val body = root["bdy"] as? JsonObject ?: return ServerFrame.Ignored
                val recent = ChzzkJson.decodeFromJsonElement<RawRecentChatBody>(body)
                ServerFrame.RecentChats(
                    ChatEvent.RecentChats(recent.messageList.mapNotNull(::recentChatToEvent), recent.userCount),
                )
            }
            else -> ServerFrame.Ignored
        }
    }

    private fun parseHandshake(root: JsonObject): ServerFrame {
        val returnCode = root.intField("retCode") ?: HANDSHAKE_SUCCESS
        if (returnCode != HANDSHAKE_SUCCESS) {
            return ServerFrame.ConnectRejected(returnCode, root.stringField("retMsg"))
        }
        val sessionId = root["bdy"]?.stringField("sid").orEmpty()
        return ServerFrame.Connected(sessionId)
    }

    private fun liveChatToEvent(element: JsonElement): ChatEvent? {
        val chat = ChzzkJson.decodeFromJsonElement<RawChat>(element)
        return toEvent(chat.userId, chat.content, chat.typeCode, chat.createdAtMillis, chat.extras, chat.profile, element)
    }

    private fun recentChatToEvent(element: JsonElement): ChatEvent? {
        val chat = ChzzkJson.decodeFromJsonElement<RawRecentChat>(element)
        return toEvent(chat.userId, chat.content, chat.typeCode, chat.createdAtMillis, chat.extras, chat.profile, element)
    }

    /** 채팅 한 건을 이벤트로. 시스템 메시지면 null, 후원 코드가 아니어도 금액이 있으면 후원 */
    private fun toEvent(
        userId: String?,
        content: String?,
        typeCode: Int,
        createdAtMillis: Long,
        rawExtras: String?,
        rawProfile: String?,
        element: JsonElement,
    ): ChatEvent? {
        if (userId == SYSTEM_USER_ID) return null

        val extras = rawExtras.decodeOrNull<ChatExtras>()
        val message = ChatMessage(
            userId = userId.orEmpty(),
            content = content.orEmpty(),
            createdAt = Instant.ofEpochMilli(createdAtMillis),
            profile = rawProfile.decodeOrNull<ChatProfile>(),
            extras = extras,
            typeCode = typeCode,
            raw = element.toString(),
        )

        val payAmount = extras?.payAmount ?: 0
        return when {
            typeCode == MessageType.DONATION || payAmount > 0 ->
                ChatEvent.Donation(message, payAmount.coerceAtLeast(0), extras?.donationType)
            typeCode == MessageType.SUBSCRIPTION ->
                ChatEvent.Subscription(message, extras?.month ?: 0, extras?.tierName.orEmpty())
            else -> ChatEvent.Message(message)
        }
    }

    /** JSON 문자열을 [T]로. 비었거나 깨졌으면 null (`SerializationException`은 [IllegalArgumentException] 하위) */
    private inline fun <reified T> String?.decodeOrNull(): T? {
        if (isNullOrBlank() || this == "null") return null
        return try {
            ChzzkJson.decodeFromString<T>(this)
        } catch (e: IllegalArgumentException) {
            null
        }
    }
}
