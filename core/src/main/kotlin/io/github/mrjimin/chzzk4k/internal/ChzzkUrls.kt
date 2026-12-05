package io.github.mrjimin.chzzk4k.internal

import io.ktor.http.encodeURLParameter

/** 치지직 API 기본 주소 */
@InternalChzzkApi
object ChzzkUrls {

    /** 비공식 서비스 API */
    const val API = "https://api.chzzk.naver.com"

    /** 네이버 게임 공통 API */
    const val GAME_API = "https://comm-api.game.naver.com/nng_main"

    /** 공식 OpenAPI */
    const val OPEN_API = "https://openapi.chzzk.naver.com"

    /** [base]에 값이 null이 아닌 쿼리만 인코딩해서 붙인 주소 */
    fun withQuery(base: String, vararg query: Pair<String, Any?>): String {
        val encoded = query
            .filter { (_, value) -> value != null }
            .joinToString("&") { (name, value) -> "${name.encodeURLParameter()}=${value.toString().encodeURLParameter()}" }
        return if (encoded.isEmpty()) base else "$base?$encoded"
    }
}
