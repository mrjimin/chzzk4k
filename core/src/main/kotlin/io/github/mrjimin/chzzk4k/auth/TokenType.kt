package io.github.mrjimin.chzzk4k.auth

/** [OAuthService.revoke]로 폐기할 토큰 종류 */
enum class TokenType(internal val hint: String) {
    /** 액세스 토큰 */
    ACCESS_TOKEN("access_token"),

    /** 리프레시 토큰 */
    REFRESH_TOKEN("refresh_token"),
}
