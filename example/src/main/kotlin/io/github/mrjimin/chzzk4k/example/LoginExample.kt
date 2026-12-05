package io.github.mrjimin.chzzk4k.example

import io.github.mrjimin.chzzk4k.Chzzk
import io.github.mrjimin.chzzk4k.ChzzkException
import kotlinx.coroutines.runBlocking

/** 공식 OAuth 로그인 후 토큰 출력. Redirect URL `http://localhost:8080/oauth_callback` 등록 필요 */
fun main(): Unit = runBlocking {
    val clientId = requireEnv(CLIENT_ID_ENV)
    val clientSecret = requireEnv(CLIENT_SECRET_ENV)

    Chzzk { apiKey(clientId, clientSecret) }.use { chzzk ->
        val tokens = try {
            chzzk.oauth.login()
        } catch (e: ChzzkException.OAuth) {
            exitWithMessage("로그인하지 못했어요: ${e.message}")
        }

        val me = chzzk.users.me()
        println()
        println("${me.nickname ?: "(닉네임 없음)"}님으로 로그인했어요. 채널 ID: ${me.userId}")
        println()
        println("다른 예제에서 로그인 상태로 쓰려면 아래 환경 변수를 설정하세요:")
        println("  export $ACCESS_TOKEN_ENV=${tokens.accessToken}")
        tokens.refreshToken?.let { println("  export $REFRESH_TOKEN_ENV=$it") }
    }
}
