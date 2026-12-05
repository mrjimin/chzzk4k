package io.github.mrjimin.chzzk4k.chat.socket

/** [ChatSocket.events]로 오는 이벤트 */
sealed interface ChatEvent {

    /**
     * 채팅 서버 연결 완료
     *
     * @property reconnecting 자동 재연결이면 true
     */
    data class Connected(val reconnecting: Boolean) : ChatEvent

    /**
     * 연결 끊김
     *
     * @property code WebSocket 종료 코드
     * @property reason 끊긴 이유
     * @property willReconnect 곧 자동 재연결하면 true
     */
    data class Closed(val code: Int?, val reason: String?, val willReconnect: Boolean) : ChatEvent

    /**
     * 연결 중 오류. 연결을 끊지 않는 오류 포함
     *
     * @property cause 원인
     */
    data class Failure(val cause: Throwable) : ChatEvent

    /**
     * 일반 채팅
     *
     * @property message 채팅
     */
    data class Message(val message: ChatMessage) : ChatEvent

    /**
     * 후원
     *
     * @property message 후원과 함께 온 채팅
     * @property amount 후원 금액(치즈)
     * @property donationType 후원 종류. 예: `CHAT`, `MISSION`
     */
    data class Donation(
        val message: ChatMessage,
        val amount: Int,
        val donationType: String?,
    ) : ChatEvent {

        /** 미션 후원이면 true */
        val isMission: Boolean get() = donationType.equals("MISSION", ignoreCase = true)
    }

    /**
     * 구독
     *
     * @property message 구독과 함께 온 채팅
     * @property months 누적 구독 개월 수
     * @property tierName 구독 티어 이름
     */
    data class Subscription(
        val message: ChatMessage,
        val months: Int,
        val tierName: String,
    ) : ChatEvent

    /**
     * [ChatSocket.requestRecentChats] 응답
     *
     * @property events 최근 채팅, 오래된 순
     * @property userCount 지금 채팅 참여자 수
     */
    data class RecentChats(val events: List<ChatEvent>, val userCount: Int) : ChatEvent
}
