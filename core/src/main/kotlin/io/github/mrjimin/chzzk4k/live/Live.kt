package io.github.mrjimin.chzzk4k.live

import io.github.mrjimin.chzzk4k.category.Category
import io.github.mrjimin.chzzk4k.category.CategoryType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** [LiveStatus]와 [LiveDetail]이 함께 가진 방송 정보 */
interface LiveInfo {

    /** 방송 제목 */
    val liveTitle: String?

    /** 방송 상태. 방송 중이면 `OPEN` */
    val status: String?

    /** 지금 시청자 수 */
    val concurrentUserCount: Int

    /** 누적 시청자 수 */
    val accumulateCount: Int

    /** 연령 제한 방송이면 true */
    val adult: Boolean

    /** 채팅 서버에 연결할 때 쓰는 채팅 채널 ID. 연령 제한 방송은 로그인하지 않으면 null */
    val chatChannelId: String?

    /** 방송 태그 */
    val tags: List<String>

    /** 카테고리 종류. 예: `GAME`, `ETC` */
    val categoryType: String?

    /** 카테고리 ID */
    val liveCategory: String?

    /** 화면에 보이는 카테고리 이름 */
    val liveCategoryValue: String?

    /** 방송 중이면 true */
    val isOnline: Boolean get() = status.equals("open", ignoreCase = true)
}

/**
 * 자주 조회해도 부담이 적은 방송 상태
 *
 * @property paidPromotion 유료 광고가 포함된 방송이면 true
 * @property clipActive 클립 만들기를 허용하면 true
 * @property livePollingStatusJson 서버가 주는 폴링 상태 원본 JSON 문자열
 * @property faultStatus 방송 장애 상태 원본
 * @property userAdultStatus 사용자 성인 인증 상태 원본
 * @property chatActive 채팅이 켜져 있으면 true
 * @property chatAvailableGroup 채팅할 수 있는 사용자 그룹
 * @property chatAvailableCondition 채팅 조건
 * @property minFollowerMinute 팔로워 채팅일 때 필요한 최소 팔로우 시간(분)
 * @property chatDonationRankingExposure 후원 순위를 보여주면 true
 */
@Serializable
data class LiveStatus(
    override val liveTitle: String? = null,
    override val status: String? = null,
    override val concurrentUserCount: Int = 0,
    override val accumulateCount: Int = 0,
    val paidPromotion: Boolean = false,
    override val adult: Boolean = false,
    val clipActive: Boolean = false,
    override val chatChannelId: String? = null,
    override val tags: List<String> = emptyList(),
    override val categoryType: String? = null,
    override val liveCategory: String? = null,
    override val liveCategoryValue: String? = null,
    val livePollingStatusJson: String? = null,
    val faultStatus: JsonElement? = null,
    val userAdultStatus: JsonElement? = null,
    val chatActive: Boolean = false,
    val chatAvailableGroup: String? = null,
    val chatAvailableCondition: String? = null,
    val minFollowerMinute: Int = 0,
    val chatDonationRankingExposure: Boolean = false,
) : LiveInfo

/**
 * 방송 상세 정보
 *
 * @property liveId 방송 ID
 * @property liveImageUrl 썸네일 주소 틀. `{type}`은 [liveImageUrl]로 채움
 * @property defaultThumbnailImageUrl 기본 썸네일 주소
 * @property openDate 방송 시작 시각
 * @property closeDate 방송 종료 시각. 방송 중이면 null
 * @property chatActive 채팅이 켜져 있으면 true
 * @property chatAvailableGroup 채팅할 수 있는 사용자 그룹
 * @property chatAvailableCondition 채팅 조건
 * @property minFollowerMinute 팔로워 채팅일 때 필요한 최소 팔로우 시간(분)
 * @property channel 방송 중인 채널
 */
@Serializable
data class LiveDetail(
    val liveId: Long = 0,
    override val liveTitle: String? = null,
    override val status: String? = null,
    val liveImageUrl: String? = null,
    val defaultThumbnailImageUrl: String? = null,
    override val concurrentUserCount: Int = 0,
    override val accumulateCount: Int = 0,
    val openDate: String? = null,
    val closeDate: String? = null,
    override val adult: Boolean = false,
    override val chatChannelId: String? = null,
    override val tags: List<String> = emptyList(),
    override val categoryType: String? = null,
    override val liveCategory: String? = null,
    override val liveCategoryValue: String? = null,
    val chatActive: Boolean = false,
    val chatAvailableGroup: String? = null,
    val chatAvailableCondition: String? = null,
    val minFollowerMinute: Int = 0,
    val channel: LiveChannel? = null,
) : LiveInfo {

    /** [type] 크기(예: `"720"`)의 썸네일 주소 */
    fun liveImageUrl(type: String): String? = liveImageUrl?.replace("{type}", type)
}

/**
 * [LiveDetail]의 간단한 채널 정보
 *
 * @property channelId 채널 ID
 * @property channelName 채널 이름
 * @property channelImageUrl 채널 프로필 이미지 주소
 * @property verifiedMark 인증 마크가 있으면 true
 */
@Serializable
data class LiveChannel(
    val channelId: String? = null,
    val channelName: String = "",
    val channelImageUrl: String? = null,
    val verifiedMark: Boolean = false,
)

/**
 * 공식 OpenAPI 라이브 목록의 방송 하나
 *
 * @property liveId 방송 ID
 * @property liveTitle 방송 제목
 * @property liveThumbnailImageUrl 썸네일 주소
 * @property concurrentUserCount 지금 시청자 수
 * @property openDate 방송 시작 시각
 * @property adult 연령 제한 방송이면 true
 * @property tags 방송 태그
 * @property categoryType 카테고리 종류
 * @property liveCategory 카테고리 ID
 * @property liveCategoryValue 카테고리 이름
 * @property channelId 채널 ID
 * @property channelName 채널 이름
 * @property channelImageUrl 채널 프로필 이미지 주소
 */
@Serializable
data class LiveSummary(
    val liveId: Long = 0,
    val liveTitle: String = "",
    val liveThumbnailImageUrl: String? = null,
    val concurrentUserCount: Int = 0,
    val openDate: String? = null,
    val adult: Boolean = false,
    val tags: List<String> = emptyList(),
    val categoryType: CategoryType? = null,
    val liveCategory: String? = null,
    val liveCategoryValue: String? = null,
    val channelId: String = "",
    val channelName: String = "",
    val channelImageUrl: String? = null,
)

/**
 * 방송 기본 설정
 *
 * @property defaultLiveTitle 기본 방송 제목
 * @property category 카테고리
 * @property tags 방송 태그
 */
@Serializable
data class LiveSetting(
    val defaultLiveTitle: String = "",
    val category: Category? = null,
    val tags: List<String> = emptyList(),
)
