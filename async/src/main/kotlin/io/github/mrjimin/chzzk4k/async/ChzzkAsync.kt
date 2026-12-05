package io.github.mrjimin.chzzk4k.async

import io.github.mrjimin.chzzk4k.Chzzk
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.util.concurrent.CompletableFuture

/**
 * Java용 [Chzzk] 래퍼. 모든 호출이 [CompletableFuture]를 반환
 *
 * @property chzzk 감싼 클라이언트
 */
class ChzzkAsync(val chzzk: Chzzk) : AutoCloseable {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** [Chzzk.channels] */
    val channels = AsyncChannelService(chzzk.channels, scope)

    /** [Chzzk.lives] */
    val lives = AsyncLiveService(chzzk.lives, scope)

    /** [Chzzk.categories] */
    val categories = AsyncCategoryService(chzzk.categories, scope)

    /** [Chzzk.chats] */
    val chats = AsyncChatService(chzzk.chats, scope)

    /** [Chzzk.restrictions] */
    val restrictions = AsyncRestrictionService(chzzk.restrictions, scope)

    /** [Chzzk.sessions] */
    val sessions = AsyncSessionService(chzzk.sessions, scope)

    /** [Chzzk.users] */
    val users = AsyncUserService(chzzk.users, scope)

    /** [Chzzk.oauth] */
    val oauth = AsyncOAuthService(chzzk.oauth, scope)

    /** 진행 중인 호출 취소 후 [chzzk] 닫기 */
    override fun close() {
        scope.cancel()
        chzzk.close()
    }

    /** Java용 [ChzzkAsync] 빌더 */
    class Builder internal constructor() {
        private var apiKey: Pair<String, String>? = null
        private var cookies: Pair<String, String>? = null
        private var oauthTokens: Pair<String, String?>? = null
        private var debug = false
        private var httpClient: HttpClient? = null

        /** 공식 OpenAPI 클라이언트 키 */
        fun apiKey(clientId: String, clientSecret: String) = apply { apiKey = clientId to clientSecret }

        /** 네이버 로그인 쿠키 */
        fun cookies(nidAut: String, nidSes: String) = apply { cookies = nidAut to nidSes }

        /** 이미 발급받은 OAuth 토큰 */
        @JvmOverloads
        fun oauth(accessToken: String, refreshToken: String? = null) = apply { oauthTokens = accessToken to refreshToken }

        /** true면 모든 응답 기록 */
        fun debug(enabled: Boolean) = apply { debug = enabled }

        /** 직접 만든 Ktor 클라이언트 */
        fun httpClient(client: HttpClient) = apply { httpClient = client }

        /** 설정대로 만든 [ChzzkAsync] */
        fun build(): ChzzkAsync = ChzzkAsync(
            Chzzk {
                this@Builder.apiKey?.let { (id, secret) -> apiKey(id, secret) }
                this@Builder.cookies?.let { (aut, ses) -> cookies(aut, ses) }
                oauthTokens?.let { (access, refresh) -> oauth(access, refresh) }
                debug = this@Builder.debug
                httpClient = this@Builder.httpClient
            },
        )
    }

    companion object {
        /** 새 [Builder] */
        @JvmStatic
        fun builder(): Builder = Builder()
    }
}
