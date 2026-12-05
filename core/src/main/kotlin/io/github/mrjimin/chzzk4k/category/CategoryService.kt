package io.github.mrjimin.chzzk4k.category

import io.github.mrjimin.chzzk4k.internal.ChzzkHttp
import io.github.mrjimin.chzzk4k.internal.ChzzkUrls
import io.github.mrjimin.chzzk4k.internal.RawList
import io.github.mrjimin.chzzk4k.internal.decode
import io.github.mrjimin.chzzk4k.internal.requireSize

/** 카테고리 검색 (`chzzk.categories`) */
class CategoryService internal constructor(private val http: ChzzkHttp) {

    /** 이름에 [query]가 들어간 카테고리 검색 (API 키) */
    suspend fun search(query: String, size: Int = DEFAULT_SIZE): List<Category> {
        require(query.isNotBlank()) { "query must not be blank" }
        requireSize(size, 1..MAX_SIZE)
        http.requireApiKey("search categories")
        val url = ChzzkUrls.withQuery("${ChzzkUrls.OPEN_API}/open/v1/categories/search", "query" to query, "size" to size)
        return http.get(url, withAccessToken = false).decode<RawList<Category>>().data
    }

    private companion object {
        const val DEFAULT_SIZE = 20
        const val MAX_SIZE = 50
    }
}
