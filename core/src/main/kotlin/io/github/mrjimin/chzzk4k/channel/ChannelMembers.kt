package io.github.mrjimin.chzzk4k.channel

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 내 채널의 팔로워
 *
 * @property channelId 팔로워 채널 ID
 * @property channelName 팔로워 채널 이름
 * @property createdDate 팔로우한 시각
 */
@Serializable
data class Follower(
    val channelId: String,
    val channelName: String = "",
    val createdDate: String? = null,
)

/**
 * 내 채널의 구독자
 *
 * @property channelId 구독자 채널 ID
 * @property channelName 구독자 채널 이름
 * @property month 구독 개월 수
 * @property tierNo 구독 티어 (1, 2)
 * @property createdDate 구독 시각
 */
@Serializable
data class Subscriber(
    val channelId: String,
    val channelName: String = "",
    val month: Int = 0,
    val tierNo: Int = 0,
    val createdDate: String? = null,
)

/** 구독자 정렬 순서 */
enum class SubscriberSort {
    /** 최신 구독 순 */
    RECENT,

    /** 구독 개월 순 */
    LONGER,
}

/**
 * 내 채널의 관리자
 *
 * @property managerChannelId 관리자 채널 ID
 * @property managerChannelName 관리자 채널 이름
 * @property userRole 역할
 * @property createdDate 지정된 시각
 */
@Serializable
data class ChannelManager(
    val managerChannelId: String,
    val managerChannelName: String = "",
    val userRole: ChannelRole? = null,
    val createdDate: String? = null,
)

/** 채널 관리 역할 */
@Serializable
enum class ChannelRole {
    /** 채널 소유자 */
    @SerialName("STREAMING_CHANNEL_OWNER") CHANNEL_OWNER,

    /** 채널 관리자 */
    @SerialName("STREAMING_CHANNEL_MANAGER") CHANNEL_MANAGER,

    /** 채팅 운영자 */
    @SerialName("STREAMING_CHAT_MANAGER") CHAT_MANAGER,

    /** 정산 관리자 */
    @SerialName("STREAMING_SETTLEMENT_MANAGER") SETTLEMENT_MANAGER,
}
