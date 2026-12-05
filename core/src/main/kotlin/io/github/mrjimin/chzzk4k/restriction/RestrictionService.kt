package io.github.mrjimin.chzzk4k.restriction

import io.github.mrjimin.chzzk4k.CursorPage
import io.github.mrjimin.chzzk4k.internal.ChzzkHttp
import io.github.mrjimin.chzzk4k.internal.ChzzkUrls
import io.github.mrjimin.chzzk4k.internal.RawCursorPage
import io.github.mrjimin.chzzk4k.internal.decode
import io.github.mrjimin.chzzk4k.internal.requireSize
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** 내 채널 활동 제한 (`chzzk.restrictions`). 모두 OAuth 필요 */
class RestrictionService internal constructor(private val http: ChzzkHttp) {

    /** 활동 제한 목록 (`활동제한 조회` 권한). 다음 페이지는 [CursorPage.next] */
    suspend fun list(size: Int = MAX_SIZE, next: String? = null): CursorPage<RestrictedChannel> {
        requireSize(size, 1..MAX_SIZE)
        http.requireOAuth("fetch restricted channels")
        val url = ChzzkUrls.withQuery(RESTRICT_URL, "size" to size, "next" to next)
        return http.get(url).decode<RawCursorPage<RestrictedChannel>>().toCursorPage()
    }

    /** 채널 활동 제한 (`활동제한 쓰기` 권한) */
    suspend fun add(targetChannelId: String) {
        http.requireOAuth("restrict a channel")
        http.post(RESTRICT_URL, target(targetChannelId))
    }

    /** 채널 활동 제한 해제 (`활동제한 쓰기` 권한) */
    suspend fun remove(targetChannelId: String) {
        http.requireOAuth("unrestrict a channel")
        http.delete(RESTRICT_URL, target(targetChannelId))
    }

    /** 이번 방송 채팅에서 임시 제한 (`활동제한 쓰기` 권한) */
    suspend fun addTemporary(targetChannelId: String, chatChannelId: String) {
        http.requireOAuth("temporarily restrict a channel")
        http.post(TEMPORARY_RESTRICT_URL, target(targetChannelId, chatChannelId))
    }

    /** 임시 제한 해제 (`활동제한 쓰기` 권한) */
    suspend fun removeTemporary(targetChannelId: String, chatChannelId: String) {
        http.requireOAuth("release a temporary restriction")
        http.delete(TEMPORARY_RESTRICT_URL, target(targetChannelId, chatChannelId))
    }

    private fun target(targetChannelId: String, chatChannelId: String? = null): JsonObject = buildJsonObject {
        put("targetChannelId", targetChannelId)
        chatChannelId?.let { put("chatChannelId", it) }
    }

    private companion object {
        const val MAX_SIZE = 30
        const val RESTRICT_URL = "${ChzzkUrls.OPEN_API}/open/v1/restrict-channels"
        const val TEMPORARY_RESTRICT_URL = "${ChzzkUrls.OPEN_API}/open/v1/temporary-restrict-channels"
    }
}
