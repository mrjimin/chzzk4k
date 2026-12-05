package io.github.mrjimin.chzzk4k.chat.socket

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.time.Instant

/**
 * 채팅 한 건. 후원, 구독 이벤트도 이걸 담음
 *
 * @property userId 보낸 사람의 사용자 ID
 * @property content 채팅 내용. 이모티콘은 `{:emojiId:}`
 * @property createdAt 서버가 채팅을 받은 시각
 * @property profile 보낸 사람 프로필. 못 읽으면 null
 * @property extras 후원 금액, 이모티콘 같은 부가 정보. 못 읽으면 null
 * @property typeCode 메시지 종류 코드 (1 일반, 10 후원, 11 구독)
 * @property raw 서버가 보낸 원본 JSON
 */
data class ChatMessage(
    val userId: String,
    val content: String,
    val createdAt: Instant,
    val profile: ChatProfile?,
    val extras: ChatExtras?,
    val typeCode: Int,
    val raw: String,
)

/**
 * 채팅 보낸 사람 프로필
 *
 * @property nickname 닉네임
 * @property profileImageUrl 프로필 이미지 주소
 * @property userRoleCode 채널 안에서의 역할. 예: `streamer`, `streaming_chat_manager`, `common_user`
 * @property verifiedMark 인증 마크가 있으면 true
 * @property streamingProperty 구독 같은 채널 관련 정보
 */
@Serializable
data class ChatProfile(
    val nickname: String = "",
    val profileImageUrl: String? = null,
    val userRoleCode: String? = null,
    val verifiedMark: Boolean = false,
    val streamingProperty: StreamingProperty? = null,
)

/**
 * 보낸 사람과 채널 사이 정보
 *
 * @property subscription 구독 정보. 미구독이면 null
 */
@Serializable
data class StreamingProperty(
    val subscription: SubscriptionInfo? = null,
)

/**
 * 구독 정보
 *
 * @property accumulativeMonth 누적 구독 개월 수. 서버 필드명 오타 `accmulativeMonth` 그대로 받음
 * @property tier 구독 티어
 */
@Serializable
data class SubscriptionInfo(
    @SerialName("accmulativeMonth") val accumulativeMonth: Int = 0,
    val tier: Int = 0,
)

/**
 * 채팅 부가 정보
 *
 * @property emojis 이모티콘 원본 JSON. 보통은 [emojiMap] 사용
 * @property osType 보낸 기기 종류. 예: `PC`
 * @property donationType 후원 종류. 예: `CHAT`, `MISSION`
 * @property payAmount 후원 금액. 후원이 아니면 -1
 * @property month 구독 개월 수
 * @property tierName 구독 티어 이름
 * @property durationTime 서버가 주는 `durationTime` 값
 * @property missionDonationId 미션 후원 ID
 * @property missionCreatedTime 미션을 만든 시각
 * @property missionEndTime 미션이 끝나는 시각
 * @property missionText 미션 내용
 * @property status 서버가 주는 `status` 값
 * @property success 미션에 성공했으면 true
 */
@Serializable
data class ChatExtras(
    val emojis: JsonElement? = null,
    val osType: String? = null,
    val donationType: String? = null,
    val payAmount: Int = -1,
    val month: Int = 0,
    val tierName: String = "",
    val durationTime: Int = 0,
    val missionDonationId: String? = null,
    val missionCreatedTime: String? = null,
    val missionEndTime: String? = null,
    val missionText: String? = null,
    val status: String? = null,
    val success: Boolean = false,
) {
    /** 이모티콘 ID → 이미지 주소 */
    val emojiMap: Map<String, String>
        get() = (emojis as? JsonObject)
            ?.mapNotNull { (emojiId, imageUrl) ->
                (imageUrl as? JsonPrimitive)?.contentOrNull?.let { emojiId to it }
            }
            ?.toMap()
            .orEmpty()
}
