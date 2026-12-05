package io.github.mrjimin.chzzk4k.session.socket

import kotlinx.serialization.Serializable

/**
 * 세션 채팅 이벤트
 *
 * @property channelId 방송 채널 ID
 * @property senderChannelId 보낸 사람 채널 ID
 * @property chatChannelId 채팅 채널 ID. 임시 제한, 메시지 숨기기에 사용
 * @property profile 보낸 사람 프로필
 * @property userRoleCode 역할. 예: `streamer`, `common_user`
 * @property content 채팅 내용
 * @property emojis 이모티콘 ID → 이미지 주소
 * @property messageTime 보낸 시각(밀리초)
 */
@Serializable
data class SessionChat(
    val channelId: String = "",
    val senderChannelId: String = "",
    val chatChannelId: String = "",
    val profile: SessionProfile? = null,
    val userRoleCode: String? = null,
    val content: String = "",
    val emojis: Map<String, String> = emptyMap(),
    val messageTime: Long = 0,
)

/**
 * 세션 채팅 보낸 사람 프로필
 *
 * @property nickname 닉네임
 * @property badges 배지
 * @property verifiedMark 인증 마크가 있으면 true
 */
@Serializable
data class SessionProfile(
    val nickname: String = "",
    val badges: List<SessionBadge> = emptyList(),
    val verifiedMark: Boolean = false,
)

/**
 * 배지
 *
 * @property imageUrl 배지 이미지 주소
 */
@Serializable
data class SessionBadge(val imageUrl: String? = null)

/**
 * 세션 후원 이벤트
 *
 * @property donationType 후원 종류. 예: `CHAT`, `VIDEO`
 * @property channelId 방송 채널 ID
 * @property donatorChannelId 후원자 채널 ID
 * @property donatorNickname 후원자 닉네임
 * @property payAmount 후원 금액(원)
 * @property donationText 후원 메시지
 * @property emojis 이모티콘 ID → 이미지 주소
 */
@Serializable
data class SessionDonation(
    val donationType: String? = null,
    val channelId: String = "",
    val donatorChannelId: String = "",
    val donatorNickname: String = "",
    val payAmount: Int = 0,
    val donationText: String = "",
    val emojis: Map<String, String> = emptyMap(),
)

/**
 * 세션 구독 이벤트
 *
 * @property channelId 방송 채널 ID
 * @property subscriberChannelId 구독자 채널 ID
 * @property subscriberNickname 구독자 닉네임
 * @property tierNo 구독 티어 (1, 2)
 * @property tierName 구독 티어 이름
 * @property month 구독 개월 수
 */
@Serializable
data class SessionSubscription(
    val channelId: String = "",
    val subscriberChannelId: String = "",
    val subscriberNickname: String = "",
    val tierNo: Int = 0,
    val tierName: String = "",
    val month: Int = 0,
)
