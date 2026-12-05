package io.github.mrjimin.chzzk4k.channel

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 치지직 채널 정보
 *
 * @property channelId 채널 ID `chzzk.naver.com/{channelId}`
 * @property channelName 채널 이름
 * @property channelImageUrl 채널 프로필 이미지 주소
 * @property verifiedMark 인증 마크가 있으면 true
 * @property channelDescription 채널 소개글
 * @property followerCount 팔로워 수
 * @property isLive 지금 방송 중이면 true
 */
@Serializable
data class Channel(
    val channelId: String,
    val channelName: String = "",
    val channelImageUrl: String? = null,
    val verifiedMark: Boolean = false,
    val channelDescription: String = "",
    val followerCount: Int = 0,
    @SerialName("openLive") val isLive: Boolean = false,
)

/**
 * 채널의 채팅 규칙
 *
 * @property agree 시청자가 규칙에 동의했으면 true
 * @property channelId 채널 ID
 * @property rule 규칙 본문
 * @property updatedDate 규칙을 마지막으로 고친 시각
 * @property serviceAgree 서비스 이용 동의 여부
 */
@Serializable
data class ChatRules(
    val agree: Boolean = false,
    val channelId: String? = null,
    val rule: String? = null,
    val updatedDate: String? = null,
    val serviceAgree: Boolean = false,
)

/**
 * 다른 API 응답에 들어 있는 간단한 채널 정보
 *
 * @property channelId 채널 ID
 * @property channelName 채널 이름
 * @property channelImageUrl 채널 프로필 이미지 주소
 * @property verifiedMark 인증 마크가 있으면 true
 * @property personalData 로그인한 사용자와 이 채널의 관계
 */
@Serializable
data class ChannelSummary(
    val channelId: String,
    val channelName: String = "",
    val channelImageUrl: String? = null,
    val verifiedMark: Boolean = false,
    val personalData: ChannelPersonalData? = null,
)

/**
 * 로그인한 사용자와 채널의 관계
 *
 * @property following 팔로우 정보
 * @property privateUserBlock 이 채널을 차단했으면 true
 */
@Serializable
data class ChannelPersonalData(
    val following: FollowingInfo? = null,
    val privateUserBlock: Boolean = false,
)

/**
 * 팔로우 정보
 *
 * @property following 팔로우 중이면 true
 * @property notification 방송 알림을 켰으면 true
 * @property followDate 팔로우한 시각
 */
@Serializable
data class FollowingInfo(
    val following: Boolean = false,
    val notification: Boolean = false,
    val followDate: String? = null,
)
