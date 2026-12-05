package io.github.mrjimin.chzzk4k.chat

import kotlinx.serialization.Serializable

/**
 * 채팅 설정
 *
 * @property chatAvailableCondition 채팅 조건
 * @property chatAvailableGroup 채팅 가능 그룹
 * @property minFollowerMinute 팔로워 채팅에 필요한 최소 팔로우 시간(분). [MIN_FOLLOWER_MINUTES] 중 하나
 * @property allowSubscriberInFollowerMode 팔로워 모드에서 구독자 허용 여부
 * @property chatSlowModeSec 저속 모드 간격(초). [SLOW_MODE_SECONDS] 중 하나, 0이면 끔
 * @property chatEmojiMode 이모티콘 모드 여부
 */
@Serializable
data class ChatSettings(
    val chatAvailableCondition: ChatAvailableCondition = ChatAvailableCondition.NONE,
    val chatAvailableGroup: ChatAvailableGroup = ChatAvailableGroup.ALL,
    val minFollowerMinute: Int = 0,
    val allowSubscriberInFollowerMode: Boolean = false,
    val chatSlowModeSec: Int = 0,
    val chatEmojiMode: Boolean = false,
) {
    companion object {
        /** [minFollowerMinute]에 쓸 수 있는 값 */
        val MIN_FOLLOWER_MINUTES: Set<Int> =
            setOf(0, 5, 10, 30, 60, 1440, 10080, 43200, 86400, 129600, 172800, 216000, 259200)

        /** [chatSlowModeSec]에 쓸 수 있는 값 */
        val SLOW_MODE_SECONDS: Set<Int> = setOf(0, 3, 5, 10, 30, 60, 120, 300)
    }
}

/** 채팅 조건 */
@Serializable
enum class ChatAvailableCondition {
    /** 제한 없음 */
    NONE,

    /** 본인 인증한 시청자만 */
    REAL_NAME,
}

/** 채팅 가능 그룹 */
@Serializable
enum class ChatAvailableGroup {
    /** 모두 */
    ALL,

    /** 팔로워 */
    FOLLOWER,

    /** 관리자 */
    MANAGER,

    /** 구독자 */
    SUBSCRIBER,
}
