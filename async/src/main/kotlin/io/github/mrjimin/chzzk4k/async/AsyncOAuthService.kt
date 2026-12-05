package io.github.mrjimin.chzzk4k.async

import io.github.mrjimin.chzzk4k.auth.OAuthService
import io.github.mrjimin.chzzk4k.auth.OAuthTokens
import io.github.mrjimin.chzzk4k.auth.TokenType
import kotlinx.coroutines.CoroutineScope
import java.util.concurrent.CompletableFuture
import java.util.function.Consumer

/** [OAuthService]의 [CompletableFuture] 버전 */
class AsyncOAuthService internal constructor(private val service: OAuthService, private val scope: CoroutineScope) {

    /** [OAuthService.authorizeUrl] */
    fun authorizeUrl(redirectUri: String, state: String): String = service.authorizeUrl(redirectUri, state)

    /** [OAuthService.login]. [onAuthorizeUrl]이 null이면 표준 출력 */
    @JvmOverloads
    fun login(
        redirectUri: String = OAuthService.DEFAULT_REDIRECT_URI,
        onAuthorizeUrl: Consumer<String>? = null,
    ): CompletableFuture<OAuthTokens> = scope.call {
        if (onAuthorizeUrl == null) {
            service.login(redirectUri = redirectUri)
        } else {
            service.login(redirectUri = redirectUri, onAuthorizeUrl = onAuthorizeUrl::accept)
        }
    }

    /** [OAuthService.exchangeCode] */
    fun exchangeCode(code: String, state: String): CompletableFuture<OAuthTokens> =
        scope.call { service.exchangeCode(code, state) }

    /** [OAuthService.refresh] */
    fun refresh(): CompletableFuture<OAuthTokens> = scope.call { service.refresh() }

    /** [OAuthService.revoke] */
    fun revoke(token: String, type: TokenType): CompletableFuture<Void?> =
        scope.callVoid { service.revoke(token, type) }

    /** [OAuthService.logout] */
    fun logout(): CompletableFuture<Void?> = scope.callVoid { service.logout() }
}
