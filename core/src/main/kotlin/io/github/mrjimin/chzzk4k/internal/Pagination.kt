package io.github.mrjimin.chzzk4k.internal

import io.github.mrjimin.chzzk4k.CursorPage
import io.github.mrjimin.chzzk4k.Page
import kotlinx.serialization.Serializable

/** `{ page, totalCount, totalPages, data }` 응답 원본 */
@Serializable
internal data class RawPage<T>(
    val page: Int = 0,
    val totalCount: Int = 0,
    val totalPages: Int = 0,
    val data: List<T> = emptyList(),
) {
    fun toPage() = Page(data, page, totalCount, totalPages)
}

/** `{ data, page: { next } }` 응답 원본 */
@Serializable
internal data class RawCursorPage<T>(
    val data: List<T> = emptyList(),
    val page: RawCursor? = null,
) {
    fun toCursorPage() = CursorPage(data, page?.next)
}

/** 커서 원본 */
@Serializable
internal data class RawCursor(val next: String? = null)

/** `{ data: [...] }` 응답 원본 */
@Serializable
internal data class RawList<T>(val data: List<T> = emptyList())

/** [range] 밖이면 [IllegalArgumentException] */
internal fun requireSize(size: Int, range: IntRange) {
    require(size in range) { "size must be in $range: $size" }
}
