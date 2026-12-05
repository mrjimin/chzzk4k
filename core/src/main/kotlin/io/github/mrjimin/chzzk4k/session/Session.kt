package io.github.mrjimin.chzzk4k.session

import kotlinx.serialization.Serializable

/** 세션 종류 */
enum class SessionType {
    /** 사용자 토큰으로 만든 세션. 이벤트 구독 가능 */
    USER,

    /** 클라이언트 키로 만든 세션 */
    CLIENT,
}

/** 세션으로 구독할 수 있는 이벤트 */
@Serializable
enum class SessionEventType {
    /** 채팅 */
    CHAT,

    /** 후원 */
    DONATION,

    /** 구독 */
    SUBSCRIPTION,
}

/**
 * 세션 목록의 세션 하나
 *
 * @property sessionKey 세션 키
 * @property connectedDate 연결된 시각
 * @property disconnectedDate 끊긴 시각. 연결 중이면 null
 * @property subscribedEvents 구독 중인 이벤트
 */
@Serializable
data class SessionInfo(
    val sessionKey: String,
    val connectedDate: String? = null,
    val disconnectedDate: String? = null,
    val subscribedEvents: List<SubscribedEvent> = emptyList(),
)

/**
 * 세션이 구독 중인 이벤트
 *
 * @property eventType 이벤트 종류
 * @property channelId 채널 ID
 */
@Serializable
data class SubscribedEvent(
    val eventType: SessionEventType? = null,
    val channelId: String? = null,
)
