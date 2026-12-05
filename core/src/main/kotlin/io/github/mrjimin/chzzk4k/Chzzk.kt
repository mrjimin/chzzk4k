package io.github.mrjimin.chzzk4k

import io.github.mrjimin.chzzk4k.auth.ApiKey
import io.github.mrjimin.chzzk4k.auth.Credentials
import io.github.mrjimin.chzzk4k.auth.NaverCookies
import io.github.mrjimin.chzzk4k.auth.OAuthService
import io.github.mrjimin.chzzk4k.auth.OAuthTokens
import io.github.mrjimin.chzzk4k.category.CategoryService
import io.github.mrjimin.chzzk4k.channel.ChannelService
import io.github.mrjimin.chzzk4k.chat.ChatService
import io.github.mrjimin.chzzk4k.internal.ChzzkHttp
import io.github.mrjimin.chzzk4k.internal.InternalChzzkApi
import io.github.mrjimin.chzzk4k.live.LiveService
import io.github.mrjimin.chzzk4k.restriction.RestrictionService
import io.github.mrjimin.chzzk4k.session.SessionService
import io.github.mrjimin.chzzk4k.user.UserService
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout

/**
 * chzzk4k 진입점. `Chzzk { apiKey(...); oauth(...) }`로 만들고 다 쓰면 [close]
 *
 * @property http 모든 서비스가 함께 쓰는 HTTP 계층. 채팅·세션 모듈용 내부 API
 */
class Chzzk internal constructor(
    @property:InternalChzzkApi val http: ChzzkHttp,
    private val ownsHttpClient: Boolean,
) : AutoCloseable {

    /** 채널, 팔로워, 구독자, 관리자 */
    val channels = ChannelService(http)

    /** 방송 상태, 라이브 목록, 방송 설정, 스트림 키 */
    val lives = LiveService(http)

    /** 카테고리 검색 */
    val categories = CategoryService(http)

    /** 공식 채팅 전송, 공지, 설정, 메시지 숨기기 */
    val chats = ChatService(http)

    /** 활동 제한 */
    val restrictions = RestrictionService(http)

    /** 세션 주소 발급, 목록, 이벤트 구독 */
    val sessions = SessionService(http)

    /** 로그인한 사용자 */
    val users = UserService(http)

    /** 공식 OAuth 로그인과 토큰 */
    val oauth = OAuthService(http)

    /** 쿠키도 토큰도 없으면 true */
    val isAnonymous: Boolean get() = http.isAnonymous

    /** 지금 쓰는 OAuth 토큰. 자동 갱신되면 바뀌니 저장할 때는 이 값을 쓰기 */
    val oauthTokens: OAuthTokens? get() = http.oauthTokens

    /** HTTP 클라이언트 닫기. [ChzzkConfig.httpClient]로 넘긴 건 안 닫음 */
    override fun close() {
        if (ownsHttpClient) http.client.close()
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 10_000L
        private const val REQUEST_TIMEOUT_MS = 15_000L

        /** [configure]로 설정한 [Chzzk]. 비워 두면 익명 */
        operator fun invoke(configure: ChzzkConfig.() -> Unit = {}): Chzzk {
            val config = ChzzkConfig().apply(configure)
            val httpClient = config.httpClient ?: HttpClient(CIO) {
                install(HttpTimeout) {
                    connectTimeoutMillis = CONNECT_TIMEOUT_MS
                    requestTimeoutMillis = REQUEST_TIMEOUT_MS
                }
            }
            val http = ChzzkHttp(
                client = httpClient,
                apiKey = config.configuredApiKey,
                credentials = Credentials(config.configuredCookies, config.oauthTokens),
                debug = config.debug,
            )
            return Chzzk(http, ownsHttpClient = config.httpClient == null)
        }
    }
}

/** `Chzzk { }` 설정 블록 */
class ChzzkConfig internal constructor() {
    internal var configuredApiKey: ApiKey? = null
        private set
    internal var configuredCookies: NaverCookies? = null
        private set
    internal var oauthTokens: OAuthTokens? = null
        private set

    /** true면 모든 응답을 표준 출력에 기록. 토큰이 찍힐 수 있으니 개발용 */
    var debug: Boolean = false

    /** 직접 만든 Ktor 클라이언트. 닫는 건 넘긴 쪽 몫 */
    var httpClient: HttpClient? = null

    /** 공식 OpenAPI 클라이언트 키 */
    fun apiKey(clientId: String, clientSecret: String) {
        configuredApiKey = ApiKey(clientId, clientSecret)
    }

    /** 네이버 로그인 쿠키 (`NID_AUT`, `NID_SES`) */
    fun cookies(nidAut: String, nidSes: String) {
        configuredCookies = NaverCookies(nidAut, nidSes)
    }

    /** 이미 발급받은 OAuth 토큰. [refreshToken]과 [apiKey]가 있으면 자동 갱신 */
    fun oauth(accessToken: String, refreshToken: String? = null) {
        oauthTokens = OAuthTokens(accessToken, refreshToken)
    }
}
