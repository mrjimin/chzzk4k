package io.github.mrjimin.chzzk4k.session.socket

import io.github.mrjimin.chzzk4k.session.SessionEventType

/** [SessionSocket.events]로 오는 이벤트 */
sealed interface SessionEvent {

    /**
     * 세션 연결 완료
     *
     * @property sessionKey 세션 키
     * @property reconnecting 자동 재연결이면 true
     */
    data class Connected(val sessionKey: String, val reconnecting: Boolean) : SessionEvent

    /**
     * 이벤트 구독 완료
     *
     * @property eventType 이벤트 종류
     * @property channelId 채널 ID
     */
    data class Subscribed(val eventType: SessionEventType?, val channelId: String?) : SessionEvent

    /**
     * 이벤트 구독 취소 완료
     *
     * @property eventType 이벤트 종류
     * @property channelId 채널 ID
     */
    data class Unsubscribed(val eventType: SessionEventType?, val channelId: String?) : SessionEvent

    /**
     * 권한 회수로 구독 해지됨
     *
     * @property eventType 이벤트 종류
     * @property channelId 채널 ID
     */
    data class Revoked(val eventType: SessionEventType?, val channelId: String?) : SessionEvent

    /**
     * 채팅
     *
     * @property chat 채팅
     */
    data class Chat(val chat: SessionChat) : SessionEvent

    /**
     * 후원
     *
     * @property donation 후원
     */
    data class Donation(val donation: SessionDonation) : SessionEvent

    /**
     * 구독
     *
     * @property subscription 구독
     */
    data class Subscription(val subscription: SessionSubscription) : SessionEvent

    /**
     * 오류. 연결을 끊지 않는 오류 포함
     *
     * @property cause 원인
     */
    data class Failure(val cause: Throwable) : SessionEvent

    /**
     * 연결 끊김
     *
     * @property reason 끊긴 이유
     * @property willReconnect 곧 새 세션으로 재연결하면 true
     */
    data class Closed(val reason: String?, val willReconnect: Boolean) : SessionEvent
}
