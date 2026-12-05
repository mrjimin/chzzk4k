package io.github.mrjimin.chzzk4k

/**
 * 페이지 번호로 나뉜 목록
 *
 * @property items 이번 페이지 항목
 * @property page 페이지 번호 (0부터)
 * @property totalCount 전체 항목 수
 * @property totalPages 전체 페이지 수
 */
data class Page<T>(
    val items: List<T>,
    val page: Int,
    val totalCount: Int,
    val totalPages: Int,
) {
    /** 다음 페이지가 있으면 true */
    val hasNext: Boolean get() = page + 1 < totalPages
}

/**
 * 커서로 나뉜 목록
 *
 * @property items 이번 페이지 항목
 * @property next 다음 페이지 커서. 없으면 null
 */
data class CursorPage<T>(
    val items: List<T>,
    val next: String?,
) {
    /** 다음 페이지가 있으면 true */
    val hasNext: Boolean get() = !next.isNullOrEmpty()
}
