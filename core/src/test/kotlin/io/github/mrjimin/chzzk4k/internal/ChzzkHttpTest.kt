package io.github.mrjimin.chzzk4k.internal

import io.github.mrjimin.chzzk4k.ChzzkException
import io.github.mrjimin.chzzk4k.auth.ApiKey
import io.github.mrjimin.chzzk4k.auth.Credentials
import io.github.mrjimin.chzzk4k.auth.NaverCookies
import io.github.mrjimin.chzzk4k.auth.OAuthTokens
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

private val JSON = headersOf(HttpHeaders.ContentType, "application/json")
private const val URL = "https://api.chzzk.naver.com/service/v1/test"

class ChzzkHttpTest {

    @Test
    fun `봉투의 content를 꺼내고 인증 헤더를 붙인다`() = runTest {
        var seenHeaders: io.ktor.http.Headers? = null
        val engine = MockEngine { request ->
            seenHeaders = request.headers
            respond("""{"code":200,"message":null,"content":{"hello":"world"}}""", HttpStatusCode.OK, JSON)
        }
        val http = ChzzkHttp(
            client = HttpClient(engine),
            apiKey = ApiKey("id", "secret"),
            credentials = Credentials(NaverCookies("aut", "ses"), OAuthTokens("access")),
        )

        val content = http.get(URL)

        assertEquals("world", content.jsonObject["hello"]!!.jsonPrimitive.content)
        val headers = seenHeaders!!
        assertEquals("id", headers["Client-Id"])
        assertEquals("secret", headers["Client-Secret"])
        assertEquals("NID_AUT=aut; NID_SES=ses", headers[HttpHeaders.Cookie])
        assertEquals("Bearer access", headers[HttpHeaders.Authorization])
        assertTrue(headers[HttpHeaders.UserAgent]!!.startsWith("Mozilla/5.0"))
    }

    @Test
    fun `withAccessToken이 false면 Bearer를 붙이지 않는다`() = runTest {
        var auth: String? = "unset"
        val engine = MockEngine { request ->
            auth = request.headers[HttpHeaders.Authorization]
            respond("""{"code":200,"content":null}""", HttpStatusCode.OK, JSON)
        }
        val http = ChzzkHttp(HttpClient(engine), credentials = Credentials(oauth = OAuthTokens("access")))

        http.get(URL, withAccessToken = false)

        assertEquals(null, auth)
    }

    @Test
    fun `HTTP 오류를 예외로 매핑한다`() = runTest {
        fun http(status: HttpStatusCode, body: String) =
            ChzzkHttp(HttpClient(MockEngine { respond(body, status, JSON) }))

        assertFailsWith<ChzzkException.NotFound> { http(HttpStatusCode.NotFound, """{"message":"nope"}""").get(URL) }
        assertFailsWith<ChzzkException.Unauthorized> { http(HttpStatusCode.Forbidden, "{}").get(URL) }
        val api = assertFailsWith<ChzzkException.Api> { http(HttpStatusCode.BadGateway, "oops").get(URL) }
        assertEquals(502, api.status)
    }

    @Test
    fun `오류 응답의 message가 null이면 기본 메시지를 쓴다`() = runTest {
        val http = ChzzkHttp(
            HttpClient(MockEngine { respond("""{"message":null}""", HttpStatusCode.NotFound, JSON) }),
        )
        val e = assertFailsWith<ChzzkException.NotFound> { http.get(URL) }
        assertEquals("Not found", e.message)
    }

    @Test
    fun `봉투의 code가 200이 아니면 Api 예외`() = runTest {
        val http = ChzzkHttp(
            HttpClient(MockEngine { respond("""{"code":4001,"message":"bad"}""", HttpStatusCode.OK, JSON) }),
        )
        val e = assertFailsWith<ChzzkException.Api> { http.get(URL) }
        assertEquals(4001, e.code)
    }

    @Test
    fun `401이면 토큰을 한 번 갱신하고 재시도한다`() = runTest {
        var tokenCalls = 0
        var requests = 0
        val engine = MockEngine { request ->
            requests++
            when {
                request.url.encodedPath == "/auth/v1/token" -> {
                    tokenCalls++
                    respond(
                        """{"code":200,"content":{"accessToken":"new","refreshToken":"r2","expiresIn":"86400"}}""",
                        HttpStatusCode.OK, JSON,
                    )
                }
                request.headers[HttpHeaders.Authorization] == "Bearer old" ->
                    respond("""{"code":401}""", HttpStatusCode.Unauthorized, JSON)
                else -> respond("""{"code":200,"content":{"ok":true}}""", HttpStatusCode.OK, JSON)
            }
        }
        val http = ChzzkHttp(
            client = HttpClient(engine),
            apiKey = ApiKey("id", "secret"),
            credentials = Credentials(oauth = OAuthTokens("old", "r1")),
        )

        val content = http.get("https://openapi.chzzk.naver.com/open/v1/users/me")

        assertEquals("true", content.jsonObject["ok"]!!.jsonPrimitive.content)
        assertEquals(1, tokenCalls)
        assertEquals(3, requests)
        assertEquals("new", http.oauthTokens!!.accessToken)
        assertEquals("r2", http.oauthTokens!!.refreshToken)
        assertEquals(86400L, http.oauthTokens!!.expiresIn)
    }

    @Test
    fun `익명이면 로그인 필요 API에서 NotLoggedIn`() {
        val http = ChzzkHttp(HttpClient(MockEngine { respond("{}") }))
        assertFailsWith<ChzzkException.NotLoggedIn> { http.requireLogin("do something") }
        assertFailsWith<ChzzkException.UnsupportedAuth> {
            ChzzkHttp(HttpClient(MockEngine { respond("{}") }), credentials = Credentials(cookies = NaverCookies("a", "b")))
                .requireOAuth("do something")
        }
    }
}
