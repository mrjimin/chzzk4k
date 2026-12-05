package io.github.mrjimin.chzzk4k.auth

import io.github.mrjimin.chzzk4k.Chzzk
import io.github.mrjimin.chzzk4k.ChzzkException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import java.net.ServerSocket
import java.net.URI
import java.net.http.HttpClient as JdkHttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

private val JSON = headersOf(HttpHeaders.ContentType, "application/json")

private fun freePort(): Int = ServerSocket(0).use { it.localPort }

private fun callback(port: Int, query: String): Int =
    JdkHttpClient.newHttpClient()
        .send(
            HttpRequest.newBuilder(URI("http://127.0.0.1:$port/oauth_callback?$query")).build(),
            HttpResponse.BodyHandlers.discarding(),
        ).statusCode()

/** 로컬 콜백 서버에 실제 요청. 가상 시간이 실제 I/O와 안 맞아 `runBlocking<Unit>` 사용 (타입 생략 시 JUnit이 테스트를 건너뜀) */
class OAuthServiceTest {

    @Test
    fun `login은 콜백으로 code를 받아 토큰으로 교환한다`() = runBlocking<Unit> {
        var exchangeBody = ""
        val chzzk = Chzzk {
            apiKey("cid", "secret")
            httpClient = HttpClient(MockEngine { request ->
                exchangeBody = (request.body as TextContent).text
                respond(
                    """{"code":200,"content":{"accessToken":"acc","refreshToken":"ref","expiresIn":86400}}""",
                    HttpStatusCode.OK, JSON,
                )
            })
        }
        val port = freePort()
        var authorizeUrl = ""
        var wrongStateStatus = 0
        var okStatus = 0
        var worker: Thread? = null

        val tokens = chzzk.oauth.login(
            redirectUri = "http://localhost:$port/oauth_callback",
            state = "s1",
        ) { url ->
            authorizeUrl = url
            worker = thread {
                wrongStateStatus = callback(port, "code=evil&state=other")
                okStatus = callback(port, "code=abc&state=s1")
            }
        }
        worker!!.join()

        assertEquals("acc", tokens.accessToken)
        assertEquals("ref", tokens.refreshToken)
        assertEquals("acc", chzzk.oauthTokens?.accessToken)
        assertEquals(403, wrongStateStatus)
        assertEquals(200, okStatus)
        assertTrue(authorizeUrl.startsWith("https://chzzk.naver.com/account-interlock?clientId=cid"))
        assertTrue(authorizeUrl.contains("state=s1"))
        assertTrue("\"code\":\"abc\"" in exchangeBody, exchangeBody)
        assertTrue("\"grantType\":\"authorization_code\"" in exchangeBody, exchangeBody)
    }

    @Test
    fun `사용자가 거부하면 OAuth 예외`() = runBlocking<Unit> {
        val chzzk = Chzzk {
            apiKey("cid", "secret")
            httpClient = HttpClient(MockEngine { respond("{}", HttpStatusCode.OK, JSON) })
        }
        val port = freePort()

        assertFailsWith<ChzzkException.OAuth> {
            chzzk.oauth.login(redirectUri = "http://localhost:$port/oauth_callback", state = "s1") {
                thread { callback(port, "error=access_denied&state=s1") }
            }
        }
    }

    @Test
    fun `state가 다른 error 콜백은 로그인을 망치지 못한다`() = runBlocking<Unit> {
        val chzzk = Chzzk {
            apiKey("cid", "secret")
            httpClient = HttpClient(MockEngine {
                respond("""{"code":200,"content":{"accessToken":"acc"}}""", HttpStatusCode.OK, JSON)
            })
        }
        val port = freePort()
        var forgedStatus = 0
        var worker: Thread? = null

        val tokens = chzzk.oauth.login(redirectUri = "http://localhost:$port/oauth_callback", state = "s1") {
            worker = thread {
                forgedStatus = callback(port, "error=access_denied&state=other")
                callback(port, "code=abc&state=s1")
            }
        }
        worker!!.join()

        assertEquals(403, forgedStatus)
        assertEquals("acc", tokens.accessToken)
    }

    @Test
    fun `아무도 승인하지 않으면 시간 초과`() = runBlocking<Unit> {
        val chzzk = Chzzk {
            apiKey("cid", "secret")
            httpClient = HttpClient(MockEngine { respond("{}", HttpStatusCode.OK, JSON) })
        }
        assertFailsWith<ChzzkException.OAuth> {
            chzzk.oauth.login(
                redirectUri = "http://localhost:${freePort()}/oauth_callback",
                timeout = 300.milliseconds,
            ) { }
        }
    }

    @Test
    fun `API 키가 없으면 login은 바로 실패한다`() = runBlocking<Unit> {
        val chzzk = Chzzk { httpClient = HttpClient(MockEngine { respond("{}") }) }
        assertFailsWith<ChzzkException.UnsupportedAuth> { chzzk.oauth.login { } }
    }

    @Test
    fun `logout은 토큰을 폐기하고 로그아웃 상태로 만든다`() = runBlocking<Unit> {
        var revokePath = ""
        var revokeBody = ""
        val chzzk = Chzzk {
            apiKey("cid", "secret")
            oauth("acc", "ref")
            httpClient = HttpClient(MockEngine { request ->
                revokePath = request.url.encodedPath
                revokeBody = (request.body as TextContent).text
                respond("""{"code":200,"content":null}""", HttpStatusCode.OK, JSON)
            })
        }

        chzzk.oauth.logout()

        assertEquals("/auth/v1/token/revoke", revokePath)
        assertTrue("\"token\":\"acc\"" in revokeBody, revokeBody)
        assertTrue("\"tokenTypeHint\":\"access_token\"" in revokeBody, revokeBody)
        assertNull(chzzk.oauthTokens)
    }
}
