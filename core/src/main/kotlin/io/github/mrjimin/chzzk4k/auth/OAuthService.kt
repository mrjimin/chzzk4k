package io.github.mrjimin.chzzk4k.auth

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import io.github.mrjimin.chzzk4k.ChzzkException
import io.github.mrjimin.chzzk4k.internal.ChzzkHttp
import io.github.mrjimin.chzzk4k.internal.ChzzkUrls
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.URLDecoder
import java.security.SecureRandom
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** 공식 OAuth 로그인과 토큰 관리 (`chzzk.oauth`). 개발자 센터에 Redirect URL 등록 필요 */
class OAuthService internal constructor(private val http: ChzzkHttp) {

    /** 사용자가 승인할 주소 (Account Interlock) */
    fun authorizeUrl(redirectUri: String, state: String): String {
        val key = http.requireApiKey("build the authorize url")
        return AUTHORIZE_URL +
            "?clientId=${key.clientId.encodeURLParameter()}" +
            "&redirectUri=${redirectUri.encodeURLParameter()}" +
            "&state=${state.encodeURLParameter()}"
    }

    /** 임시 로컬 서버로 승인을 받아 토큰 발급 후 이 클라이언트에 설정. 개발·CLI용 */
    suspend fun login(
        redirectUri: String = DEFAULT_REDIRECT_URI,
        state: String = randomState(),
        timeout: Duration = 5.minutes,
        successPage: String = DEFAULT_SUCCESS_PAGE,
        failurePage: String = DEFAULT_FAILURE_PAGE,
        onAuthorizeUrl: (String) -> Unit = { println("브라우저에서 아래 주소로 접속해 로그인해주세요:\n$it") },
    ): OAuthTokens {
        val loginUrl = authorizeUrl(redirectUri, state)
        val callbackUri = URI.create(redirectUri)
        require(callbackUri.port > 0) { "redirectUri must include a port. e.g. $DEFAULT_REDIRECT_URI" }

        val authorizationCode = CompletableDeferred<String>()
        val callbackServer = HttpServer.create(
            InetSocketAddress(InetAddress.getLoopbackAddress(), callbackUri.port),
            0,
        )
        callbackServer.createContext(callbackUri.path.ifEmpty { "/" }) { exchange ->
            serveCallback(exchange, state, successPage, failurePage, authorizationCode)
        }
        callbackServer.start()

        try {
            onAuthorizeUrl(loginUrl)
            val code = try {
                withTimeout(timeout) { authorizationCode.await() }
            } catch (e: TimeoutCancellationException) {
                throw ChzzkException.OAuth("Timed out waiting for the authorization ($timeout)", e)
            }
            return exchangeCode(code, state)
        } finally {
            callbackServer.stop(0)
        }
    }

    /** 콜백으로 받은 `code`를 토큰으로 바꿔 이 클라이언트에 설정 */
    suspend fun exchangeCode(code: String, state: String): OAuthTokens {
        val tokens = http.issueToken(
            grantType = "authorization_code",
            action = "exchange the authorization code",
            parameters = mapOf("code" to code, "state" to state),
        )
        http.oauthTokens = tokens
        return tokens
    }

    /** 지금 바로 토큰 갱신 */
    suspend fun refresh(): OAuthTokens = http.forceRefresh()

    /** 토큰 폐기 */
    suspend fun revoke(token: String, type: TokenType) {
        val key = http.requireApiKey("revoke the token")
        http.post(
            "${ChzzkUrls.OPEN_API}/auth/v1/token/revoke",
            buildJsonObject {
                put("clientId", key.clientId)
                put("clientSecret", key.clientSecret)
                put("token", token)
                put("tokenTypeHint", type.hint)
            },
            withAccessToken = false,
        )
    }

    /** 지금 액세스 토큰을 폐기하고 로그아웃 */
    suspend fun logout() {
        val current = http.oauthTokens ?: return
        revoke(current.accessToken, TokenType.ACCESS_TOKEN)
        http.oauthTokens = null
    }

    /** 콜백 처리 후 직접 닫기. JDK 17의 [HttpExchange]는 `AutoCloseable`이 아니라서 `use` 못 씀 */
    private fun serveCallback(
        exchange: HttpExchange,
        expectedState: String,
        successPage: String,
        failurePage: String,
        authorizationCode: CompletableDeferred<String>,
    ) {
        try {
            handleCallback(exchange, expectedState, successPage, failurePage, authorizationCode)
        } finally {
            exchange.close()
        }
    }

    /** `state`가 다르면 무시하고 계속 대기, `error`면 실패, `code`면 성공 */
    private fun handleCallback(
        exchange: HttpExchange,
        expectedState: String,
        successPage: String,
        failurePage: String,
        authorizationCode: CompletableDeferred<String>,
    ) {
        val params = parseQuery(exchange.requestURI.rawQuery)
        if (params["state"] != expectedState) {
            respond(exchange, 403, failurePage)
            return
        }
        val error = params["error"]
        val code = params["code"]
        when {
            error != null -> {
                respond(exchange, 400, failurePage)
                authorizationCode.completeExceptionally(ChzzkException.OAuth("Authorization failed: $error"))
            }
            code != null -> {
                respond(exchange, 200, successPage)
                authorizationCode.complete(code)
            }
            else -> respond(exchange, 400, failurePage)
        }
    }

    private fun respond(exchange: HttpExchange, status: Int, html: String) {
        val bytes = html.toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
        exchange.sendResponseHeaders(status, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    private fun parseQuery(rawQuery: String?): Map<String, String> =
        rawQuery.orEmpty().split('&')
            .filter { it.isNotEmpty() }
            .associate { pair ->
                val name = pair.substringBefore('=')
                val value = pair.substringAfter('=', missingDelimiterValue = "")
                URLDecoder.decode(name, Charsets.UTF_8) to URLDecoder.decode(value, Charsets.UTF_8)
            }

    companion object {
        /** [login] 기본 Redirect URL */
        const val DEFAULT_REDIRECT_URI = "http://localhost:8080/oauth_callback"

        /** 승인 성공 시 보여줄 기본 HTML */
        const val DEFAULT_SUCCESS_PAGE = "<html><body><h3>로그인 완료! 앱으로 돌아가세요.</h3></body></html>"

        /** 승인 실패 시 보여줄 기본 HTML */
        const val DEFAULT_FAILURE_PAGE = "<html><body><h3>로그인에 실패했어요. 다시 시도해주세요.</h3></body></html>"

        private const val AUTHORIZE_URL = "https://chzzk.naver.com/account-interlock"
        private const val STATE_BYTES = 16

        private fun randomState(): String {
            val bytes = ByteArray(STATE_BYTES).also { SecureRandom().nextBytes(it) }
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
