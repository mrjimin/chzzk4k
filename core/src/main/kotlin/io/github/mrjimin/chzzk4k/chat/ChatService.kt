package io.github.mrjimin.chzzk4k.chat

import io.github.mrjimin.chzzk4k.ChzzkException
import io.github.mrjimin.chzzk4k.internal.ChzzkHttp
import io.github.mrjimin.chzzk4k.internal.ChzzkUrls
import io.github.mrjimin.chzzk4k.internal.decode
import io.github.mrjimin.chzzk4k.internal.stringField
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** 공식 OpenAPI 채팅 (`chzzk.chats`). 모두 OAuth 필요 */
class ChatService internal constructor(private val http: ChzzkHttp) {

    /** 내 방송에 채팅 전송 후 메시지 ID 반환 (`채팅 메시지 쓰기` 권한) */
    suspend fun send(message: String): String {
        requireMessage(message)
        http.requireOAuth("send chat")
        return http.post("${ChzzkUrls.OPEN_API}/open/v1/chats/send", buildJsonObject { put("message", message) })
            .stringField("messageId")
            ?: throw ChzzkException.Api(200, null, null, "The messageId is missing")
    }

    /** 새 메시지로 채팅 공지 등록 (`채팅 공지 쓰기` 권한) */
    suspend fun postNotice(message: String) {
        requireMessage(message)
        http.requireOAuth("post a chat notice")
        http.post("${ChzzkUrls.OPEN_API}/open/v1/chats/notice", buildJsonObject { put("message", message) })
    }

    /** 이미 보낸 메시지를 채팅 공지로 등록 (`채팅 공지 쓰기` 권한) */
    suspend fun pinNotice(messageId: String) {
        http.requireOAuth("pin a chat notice")
        http.post("${ChzzkUrls.OPEN_API}/open/v1/chats/notice", buildJsonObject { put("messageId", messageId) })
    }

    /** 내 채팅 설정 (`채팅 설정 조회` 권한) */
    suspend fun settings(): ChatSettings {
        http.requireOAuth("fetch chat settings")
        return http.get("${ChzzkUrls.OPEN_API}/open/v1/chats/settings").decode()
    }

    /** 내 채팅 설정 전체 변경 (`채팅 설정 변경` 권한) */
    suspend fun updateSettings(settings: ChatSettings) {
        require(settings.minFollowerMinute in ChatSettings.MIN_FOLLOWER_MINUTES) {
            "minFollowerMinute must be one of ${ChatSettings.MIN_FOLLOWER_MINUTES}: ${settings.minFollowerMinute}"
        }
        require(settings.chatSlowModeSec in ChatSettings.SLOW_MODE_SECONDS) {
            "chatSlowModeSec must be one of ${ChatSettings.SLOW_MODE_SECONDS}: ${settings.chatSlowModeSec}"
        }
        http.requireOAuth("update chat settings")
        val body = buildJsonObject {
            put("chatAvailableCondition", settings.chatAvailableCondition.name)
            put("chatAvailableGroup", settings.chatAvailableGroup.name)
            put("minFollowerMinute", settings.minFollowerMinute)
            put("allowSubscriberInFollowerMode", settings.allowSubscriberInFollowerMode)
            put("chatSlowModeSec", settings.chatSlowModeSec)
            put("chatEmojiMode", settings.chatEmojiMode)
        }
        http.put("${ChzzkUrls.OPEN_API}/open/v1/chats/settings", body)
    }

    /** 채팅 메시지 숨기기 (`채팅 메시지 쓰기` 권한) */
    suspend fun blind(chatChannelId: String, messageTime: Long, senderChannelId: String) {
        http.requireOAuth("blind a chat message")
        val body = buildJsonObject {
            put("chatChannelId", chatChannelId)
            put("messageTime", messageTime)
            put("senderChannelId", senderChannelId)
        }
        http.post("${ChzzkUrls.OPEN_API}/open/v1/chats/blind-message", body)
    }

    private fun requireMessage(message: String) {
        require(message.isNotBlank()) { "message must not be blank" }
        require(message.length <= MAX_MESSAGE_LENGTH) { "message must be at most $MAX_MESSAGE_LENGTH characters" }
    }

    private companion object {
        const val MAX_MESSAGE_LENGTH = 100
    }
}
