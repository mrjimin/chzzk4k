package io.github.mrjimin.chzzk4k.live

import io.github.mrjimin.chzzk4k.ChzzkException
import io.github.mrjimin.chzzk4k.CursorPage
import io.github.mrjimin.chzzk4k.category.CategoryType
import io.github.mrjimin.chzzk4k.internal.ChzzkHttp
import io.github.mrjimin.chzzk4k.internal.ChzzkUrls
import io.github.mrjimin.chzzk4k.internal.RawCursorPage
import io.github.mrjimin.chzzk4k.internal.decode
import io.github.mrjimin.chzzk4k.internal.orNotFound
import io.github.mrjimin.chzzk4k.internal.requireSize
import io.github.mrjimin.chzzk4k.internal.stringField
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** 방송 조회와 설정 (`chzzk.lives`) */
class LiveService internal constructor(private val http: ChzzkHttp) {

    /** 폴링용 가벼운 방송 상태 */
    suspend fun status(channelId: String): LiveStatus =
        http.get("${ChzzkUrls.API}/polling/v2/channels/$channelId/live-status")
            .orNotFound(channelNotFound(channelId))
            .decode()

    /** 방송 상세 정보 */
    suspend fun detail(channelId: String): LiveDetail =
        http.get("${ChzzkUrls.API}/service/v2/channels/$channelId/live-detail")
            .orNotFound(channelNotFound(channelId))
            .decode()

    /** 채팅 채널 ID. 로그인 없이 연령 제한 방송이면 [ChzzkException.ChatUnavailable] */
    suspend fun chatChannelId(channelId: String): String =
        http.get("${ChzzkUrls.API}/service/v3/channels/$channelId/live-detail")
            .orNotFound(channelNotFound(channelId))
            .stringField("chatChannelId")
            ?: throw ChzzkException.ChatUnavailable(
                "Failed to fetch chatChannelId! (Login with NID cookies or OAuth: it's mostly caused by age restriction)",
            )

    /** 시청자 많은 순 라이브 목록 (API 키). 다음 페이지는 [CursorPage.next] */
    suspend fun list(size: Int = MAX_LIST_SIZE, next: String? = null): CursorPage<LiveSummary> {
        requireSize(size, 1..MAX_LIST_SIZE)
        http.requireApiKey("fetch the live list")
        val url = ChzzkUrls.withQuery("${ChzzkUrls.OPEN_API}/open/v1/lives", "size" to size, "next" to next)
        return http.get(url, withAccessToken = false).decode<RawCursorPage<LiveSummary>>().toCursorPage()
    }

    /** 내 방송 기본 설정 (OAuth, `방송 설정 조회` 권한) */
    suspend fun setting(): LiveSetting {
        http.requireOAuth("fetch the live setting")
        return http.get("${ChzzkUrls.OPEN_API}/open/v1/lives/setting").decode()
    }

    /** 내 방송 기본 설정 일부 변경. null은 그대로, 빈 [categoryId]·[tags]는 삭제 (OAuth, `방송 설정 변경` 권한) */
    suspend fun updateSetting(
        defaultLiveTitle: String? = null,
        categoryType: CategoryType? = null,
        categoryId: String? = null,
        tags: List<String>? = null,
    ) {
        require(defaultLiveTitle == null || defaultLiveTitle.isNotBlank()) { "defaultLiveTitle must not be blank" }
        http.requireOAuth("update the live setting")
        val body = buildJsonObject {
            defaultLiveTitle?.let { put("defaultLiveTitle", it) }
            categoryType?.let { put("categoryType", it.name) }
            categoryId?.let { put("categoryId", it) }
            tags?.let { put("tags", JsonArray(it.map(::JsonPrimitive))) }
        }
        http.patch("${ChzzkUrls.OPEN_API}/open/v1/lives/setting", body)
    }

    /** 내 방송 스트림 키 (OAuth, `방송 스트림키 조회` 권한) */
    suspend fun streamKey(): String {
        http.requireOAuth("fetch the stream key")
        return http.get("${ChzzkUrls.OPEN_API}/open/v1/streams/key").stringField("streamKey")
            ?: throw ChzzkException.NotFound("The stream key is missing")
    }

    private fun channelNotFound(channelId: String) = "The channel does not exist: $channelId"

    private companion object {
        const val MAX_LIST_SIZE = 20
    }
}
