package io.github.mrjimin.chzzk4k.session.socket

import io.github.mrjimin.chzzk4k.internal.ChzzkJson
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.encodedPath
import io.ktor.http.isSecure
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

/** Socket.IO v2 (Engine.IO 3) WebSocket 패킷 생성과 해석. 치지직 세션 서버용 */
internal object SocketIoProtocol {

    /** 클라이언트가 보내는 핑 */
    const val PING = "2"

    /** 서버 핑에 대한 퐁 */
    const val PONG = "3"

    private const val ENGINE_IO_VERSION = "3"
    private const val DEFAULT_PING_INTERVAL_MS = 25_000L
    private const val DEFAULT_PING_TIMEOUT_MS = 60_000L

    /** 세션 주소를 Socket.IO WebSocket 주소로 변환 (`/socket.io/?EIO=3&transport=websocket`) */
    fun webSocketUrl(sessionUrl: String): String {
        val builder = URLBuilder(sessionUrl)
        builder.protocol = if (builder.protocol.isSecure()) URLProtocol.WSS else URLProtocol.WS
        builder.encodedPath = "/socket.io/"
        builder.parameters.append("EIO", ENGINE_IO_VERSION)
        builder.parameters.append("transport", "websocket")
        return builder.buildString()
    }

    /** 패킷 해석 결과 */
    sealed interface Packet {

        /**
         * Engine.IO 연결 열림
         *
         * @property pingIntervalMillis 핑 간격
         * @property pingTimeoutMillis 퐁 대기 한도
         */
        data class Open(val pingIntervalMillis: Long, val pingTimeoutMillis: Long) : Packet

        /** 서버 핑 */
        data object Ping : Packet

        /** 서버 퐁 */
        data object Pong : Packet

        /** 네임스페이스 연결 */
        data object Connected : Packet

        /** 네임스페이스 끊김 또는 Engine.IO 종료 */
        data object Disconnected : Packet

        /**
         * 이벤트
         *
         * @property name 이벤트 이름. 예: `SYSTEM`, `CHAT`
         * @property data 첫 번째 인자. 문자열에 담긴 JSON은 풀어서 넣음
         */
        data class Event(val name: String, val data: JsonElement?) : Packet

        /**
         * 서버 오류
         *
         * @property message 오류 내용
         */
        data class Error(val message: String?) : Packet

        /** 처리할 필요 없는 패킷 */
        data object Ignored : Packet
    }

    /** 텍스트 프레임 해석 */
    fun parse(text: String): Packet = when (text.firstOrNull()) {
        '0' -> parseOpen(text.substring(1))
        '1' -> Packet.Disconnected
        '2' -> Packet.Ping
        '3' -> Packet.Pong
        '4' -> parseMessage(text.substring(1))
        else -> Packet.Ignored
    }

    private fun parseOpen(json: String): Packet {
        val handshake = runCatching { ChzzkJson.parseToJsonElement(json).jsonObject }.getOrNull()
        val pingInterval = (handshake?.get("pingInterval") as? JsonPrimitive)?.longOrNull ?: DEFAULT_PING_INTERVAL_MS
        val pingTimeout = (handshake?.get("pingTimeout") as? JsonPrimitive)?.longOrNull ?: DEFAULT_PING_TIMEOUT_MS
        return Packet.Open(pingInterval, pingTimeout)
    }

    /** Socket.IO 패킷. 네임스페이스(`/nsp,`)와 ack ID는 건너뜀 */
    private fun parseMessage(message: String): Packet = when (message.firstOrNull()) {
        '0' -> Packet.Connected
        '1' -> Packet.Disconnected
        '2' -> parseEvent(message.substring(1))
        '4' -> Packet.Error(message.substring(1).ifEmpty { null })
        else -> Packet.Ignored
    }

    private fun parseEvent(body: String): Packet {
        val arrayStart = body.indexOf('[')
        if (arrayStart < 0) return Packet.Ignored
        val arguments = ChzzkJson.parseToJsonElement(body.substring(arrayStart)) as? JsonArray ?: return Packet.Ignored
        val name = (arguments.firstOrNull() as? JsonPrimitive)?.contentOrNull ?: return Packet.Ignored
        return Packet.Event(name, arguments.getOrNull(1)?.let(::unwrapJsonString))
    }

    /** 문자열 안에 JSON이 들어 있으면 풀어서 반환 */
    private fun unwrapJsonString(element: JsonElement): JsonElement {
        val text = (element as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return element
        return runCatching { ChzzkJson.parseToJsonElement(text) }.getOrDefault(element)
    }
}
