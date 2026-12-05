package io.github.mrjimin.chzzk4k.auth

/**
 * 공식 OpenAPI 클라이언트 키. [toString]은 시크릿을 가림
 *
 * @property clientId 클라이언트 ID
 * @property clientSecret 클라이언트 시크릿
 */
data class ApiKey(val clientId: String, val clientSecret: String) {
    override fun toString() = "ApiKey(clientId=$clientId, clientSecret=***)"
}

/**
 * 네이버 로그인 쿠키. 비공식 기능에 필요. [toString]은 값을 가림
 *
 * @property nidAut `NID_AUT` 쿠키
 * @property nidSes `NID_SES` 쿠키
 */
data class NaverCookies(val nidAut: String, val nidSes: String) {
    override fun toString() = "NaverCookies(***)"
}

/**
 * OAuth 토큰. [toString]은 값을 가림
 *
 * @property accessToken 액세스 토큰
 * @property refreshToken 리프레시 토큰. [ApiKey]와 함께 있으면 자동 갱신
 * @property expiresIn 액세스 토큰 유효 시간(초)
 */
data class OAuthTokens(
    val accessToken: String,
    val refreshToken: String? = null,
    val expiresIn: Long? = null,
) {
    override fun toString() = "OAuthTokens(***)"
}

/**
 * 사용자 인증 정보. 둘 다 없으면 익명
 *
 * @property cookies 네이버 로그인 쿠키
 * @property oauth OAuth 토큰
 */
data class Credentials(
    val cookies: NaverCookies? = null,
    val oauth: OAuthTokens? = null,
) {
    /** 쿠키도 토큰도 없으면 true */
    val isAnonymous: Boolean get() = cookies == null && oauth == null

    companion object {
        /** 익명 */
        val Anonymous = Credentials()
    }
}
