package io.github.mrjimin.chzzk4k.internal

import io.github.mrjimin.chzzk4k.ChzzkException
import io.github.mrjimin.chzzk4k.auth.ApiKey
import io.github.mrjimin.chzzk4k.auth.Credentials
import io.github.mrjimin.chzzk4k.auth.NaverCookies
import io.github.mrjimin.chzzk4k.auth.OAuthTokens
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * 인증 헤더 부착, 응답 봉투 해제, 401 시 토큰 갱신을 맡는 HTTP 계층
 *
 * @property client 요청을 보낼 Ktor 클라이언트
 * @property apiKey 공식 OpenAPI 클라이언트 키
 * @property debug true면 모든 응답을 [logger]로 기록
 * @param credentials 처음 쓸 인증 정보
 * @param logger [debug]용 로그 함수
 */
@InternalChzzkApi
class ChzzkHttp(
    val client: HttpClient,
    val apiKey: ApiKey? = null,
    credentials: Credentials = Credentials.Anonymous,
    val debug: Boolean = false,
    private val logger: (String) -> Unit = { println("[chzzk4k] $it") },
) {
    /** 네이버 로그인 쿠키 */
    val cookies: NaverCookies? = credentials.cookies

    /** 지금 쓰는 OAuth 토큰. 자동 갱신되면 바뀜 */
    @Volatile
    var oauthTokens: OAuthTokens? = credentials.oauth

    private val refreshLock = Mutex()

    /** 쿠키도 토큰도 없으면 true */
    val isAnonymous: Boolean get() = cookies == null && oauthTokens == null

    /** OAuth 토큰만 있으면 true */
    val isOAuthOnly: Boolean get() = oauthTokens != null && cookies == null

    /** 익명이면 [ChzzkException.NotLoggedIn] */
    fun requireLogin(action: String) {
        if (isAnonymous) throw ChzzkException.NotLoggedIn("Can't $action without logging in!")
    }

    /** OAuth 토큰이 없으면 [ChzzkException.UnsupportedAuth] */
    fun requireOAuth(action: String) {
        requireLogin(action)
        if (oauthTokens == null) throw ChzzkException.UnsupportedAuth("Can't $action without an OAuth access token!")
    }

    /** 쿠키가 없으면 [ChzzkException.UnsupportedAuth] */
    fun requireCookies(action: String) {
        requireLogin(action)
        if (cookies == null) throw ChzzkException.UnsupportedAuth("Can't $action without NID cookies!")
    }

    /** API 키 반환, 없으면 [ChzzkException.UnsupportedAuth] */
    fun requireApiKey(action: String): ApiKey =
        apiKey ?: throw ChzzkException.UnsupportedAuth("Can't $action without the OpenAPI key!")

    /** 요청을 보내고 응답 봉투의 `content` 반환. [withAccessToken]이 false면 Bearer 생략 */
    suspend fun request(
        method: HttpMethod,
        url: String,
        body: JsonElement? = null,
        withAccessToken: Boolean = true,
    ): JsonElement {
        val accessToken = if (withAccessToken) oauthTokens?.accessToken else null
        val response = execute(method, url, body, accessToken)
        if (response.status == HttpStatusCode.Unauthorized && accessToken != null && canRefresh()) {
            refresh(staleAccessToken = accessToken)
            return unwrap(execute(method, url, body, oauthTokens?.accessToken))
        }
        return unwrap(response)
    }

    /** GET [request] */
    suspend fun get(url: String, withAccessToken: Boolean = true): JsonElement =
        request(HttpMethod.Get, url, null, withAccessToken)

    /** POST [request] */
    suspend fun post(url: String, body: JsonElement? = null, withAccessToken: Boolean = true): JsonElement =
        request(HttpMethod.Post, url, body, withAccessToken)

    /** PUT [request] */
    suspend fun put(url: String, body: JsonElement? = null, withAccessToken: Boolean = true): JsonElement =
        request(HttpMethod.Put, url, body, withAccessToken)

    /** PATCH [request] */
    suspend fun patch(url: String, body: JsonElement? = null, withAccessToken: Boolean = true): JsonElement =
        request(HttpMethod.Patch, url, body, withAccessToken)

    /** DELETE [request] */
    suspend fun delete(url: String, body: JsonElement? = null, withAccessToken: Boolean = true): JsonElement =
        request(HttpMethod.Delete, url, body, withAccessToken)

    private suspend fun execute(
        method: HttpMethod,
        url: String,
        body: JsonElement?,
        accessToken: String?,
    ): HttpResponse = client.request(url) {
        this.method = method
        header(HttpHeaders.UserAgent, USER_AGENT)
        apiKey?.let {
            header(CLIENT_ID_HEADER, it.clientId)
            header(CLIENT_SECRET_HEADER, it.clientSecret)
        }
        cookies?.let { header(HttpHeaders.Cookie, "NID_AUT=${it.nidAut}; NID_SES=${it.nidSes}") }
        if (accessToken != null) header(HttpHeaders.Authorization, "Bearer $accessToken")
        if (body != null) {
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }
    }

    private suspend fun unwrap(response: HttpResponse): JsonElement {
        val bodyText = response.bodyAsText()
        val status = response.status.value
        if (debug) logger("${response.request.method.value} ${response.request.url} -> $status\n$bodyText")

        if (!response.status.isSuccess()) throw httpError(status, bodyText)

        val envelope = runCatching { ChzzkJson.parseToJsonElement(bodyText) }.getOrNull() as? JsonObject
            ?: throw ChzzkException.Api(status, null, bodyText, "Unexpected response body")
        val code = envelope.intField("code")
        if (code != null && code != SUCCESS_CODE) {
            val message = envelope.stringField("message")
            throw ChzzkException.Api(status, code, bodyText, message?.let { "Request failed (code=$code): $it" })
        }
        return envelope["content"] ?: JsonNull
    }

    private fun httpError(status: Int, bodyText: String): ChzzkException {
        val message = runCatching { ChzzkJson.parseToJsonElement(bodyText).stringField("message") }.getOrNull()
        return when (status) {
            401, 403 -> ChzzkException.Unauthorized(
                "Unauthorized! Check the credentials or the authentication scopes!",
                status,
            )
            404 -> ChzzkException.NotFound(message ?: "Not found")
            else -> ChzzkException.Api(status, null, bodyText, message?.let { "Request failed ($status): $it" })
        }
    }

    /** `/auth/v1/token`으로 토큰 발급. 클라이언트 키는 자동으로 붙음 */
    suspend fun issueToken(grantType: String, action: String, parameters: Map<String, String>): OAuthTokens {
        val key = requireApiKey(action)
        val body = buildJsonObject {
            put("grantType", grantType)
            put("clientId", key.clientId)
            put("clientSecret", key.clientSecret)
            parameters.forEach { (name, value) -> put(name, value) }
        }
        val token = post(TOKEN_URL, body, withAccessToken = false)
            .orNotFound("The token response was empty")
            .decode<TokenResponse>()
        return OAuthTokens(token.accessToken, token.refreshToken, token.expiresIn)
    }

    /** 지금 바로 토큰 갱신 후 반환 */
    suspend fun forceRefresh(): OAuthTokens {
        val current = oauthTokens ?: throw ChzzkException.NotLoggedIn("Can't refresh the token without logging in!")
        if (current.refreshToken == null) {
            throw ChzzkException.UnsupportedAuth("Can't refresh the token without a refresh token!")
        }
        requireApiKey("refresh the token")
        refresh(staleAccessToken = current.accessToken)
        return oauthTokens ?: throw ChzzkException.NotLoggedIn("Logged out while refreshing the token!")
    }

    private fun canRefresh(): Boolean = oauthTokens?.refreshToken != null && apiKey != null

    /** 동시에 401이 나도 한 번만 갱신. 새 리프레시 토큰이 없으면 기존 것 유지 */
    private suspend fun refresh(staleAccessToken: String) = refreshLock.withLock {
        val current = oauthTokens ?: return@withLock
        if (current.accessToken != staleAccessToken) return@withLock
        val refreshToken = current.refreshToken ?: return@withLock

        val renewed = issueToken("refresh_token", "refresh the token", mapOf("refreshToken" to refreshToken))
        oauthTokens = renewed.copy(refreshToken = renewed.refreshToken ?: refreshToken)
    }

    companion object {
        /** 모든 요청에 붙는 브라우저 User-Agent */
        const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/122.0.0.0 Safari/537.36 Edg/122.0.0.0"

        private const val TOKEN_URL = "${ChzzkUrls.OPEN_API}/auth/v1/token"
        private const val CLIENT_ID_HEADER = "Client-Id"
        private const val CLIENT_SECRET_HEADER = "Client-Secret"
        private const val SUCCESS_CODE = 200
    }
}

/** 토큰 발급 응답 원본 */
@Serializable
private data class TokenResponse(
    val accessToken: String,
    val refreshToken: String? = null,
    val tokenType: String? = null,
    val expiresIn: Long? = null,
)
