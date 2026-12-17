package io.github.mrjimin.chzzk4k.example

import io.github.mrjimin.chzzk4k.Chzzk
import kotlin.system.exitProcess

/** 클라이언트 ID 환경 변수 */
const val CLIENT_ID_ENV = "CHZZK_CLIENT_ID"

/** 클라이언트 시크릿 환경 변수 */
const val CLIENT_SECRET_ENV = "CHZZK_CLIENT_SECRET"

/** 액세스 토큰 환경 변수 */
const val ACCESS_TOKEN_ENV = "CHZZK_ACCESS_TOKEN"

/** 리프레시 토큰 환경 변수 */
const val REFRESH_TOKEN_ENV = "CHZZK_REFRESH_TOKEN"

/** 환경 변수의 API 키와 토큰으로 만든 [Chzzk]. 없으면 익명 */
fun chzzkFromEnvironment(): Chzzk = Chzzk {
    val clientId = envOrNull(CLIENT_ID_ENV)
    val clientSecret = envOrNull(CLIENT_SECRET_ENV)
    if (clientId != null && clientSecret != null) apiKey(clientId, clientSecret)
    debug = true

    envOrNull(ACCESS_TOKEN_ENV)?.let { accessToken -> oauth(accessToken, envOrNull(REFRESH_TOKEN_ENV)) }
}

/** 첫 번째 인자인 채널 ID. 없으면 [usage] 출력 후 종료 */
fun channelIdFrom(args: Array<String>, usage: String): String =
    args.firstOrNull()?.takeIf { it.isNotBlank() } ?: exitWithMessage("사용법: $usage")

/** 환경 변수 값. 없으면 안내 출력 후 종료 */
fun requireEnv(name: String): String =
    envOrNull(name) ?: exitWithMessage("환경 변수 $name 이(가) 필요해요.")

/** 비어 있지 않은 환경 변수 값, 없으면 null */
fun envOrNull(name: String): String? = System.getenv(name)?.takeIf { it.isNotBlank() }

/** [message]를 표준 에러에 출력하고 종료 코드 1로 종료 */
fun exitWithMessage(message: String): Nothing {
    System.err.println(message)
    exitProcess(1)
}

/** 천 단위 쉼표 */
fun Int.withCommas(): String = "%,d".format(this)
