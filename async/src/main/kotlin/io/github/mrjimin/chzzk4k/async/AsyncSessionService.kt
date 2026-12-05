package io.github.mrjimin.chzzk4k.async

import io.github.mrjimin.chzzk4k.Page
import io.github.mrjimin.chzzk4k.session.SessionEventType
import io.github.mrjimin.chzzk4k.session.SessionInfo
import io.github.mrjimin.chzzk4k.session.SessionService
import io.github.mrjimin.chzzk4k.session.SessionType
import kotlinx.coroutines.CoroutineScope
import java.util.concurrent.CompletableFuture

/** [SessionService]의 [CompletableFuture] 버전 */
class AsyncSessionService internal constructor(private val service: SessionService, private val scope: CoroutineScope) {

    /** [SessionService.createUrl] */
    fun createUrl(type: SessionType): CompletableFuture<String> = scope.call { service.createUrl(type) }

    /** [SessionService.list] */
    @JvmOverloads
    fun list(type: SessionType, page: Int = 0, size: Int = 20): CompletableFuture<Page<SessionInfo>> =
        scope.call { service.list(type, page, size) }

    /** [SessionService.subscribe] */
    fun subscribe(sessionKey: String, eventType: SessionEventType): CompletableFuture<Void?> =
        scope.callVoid { service.subscribe(sessionKey, eventType) }

    /** [SessionService.unsubscribe] */
    fun unsubscribe(sessionKey: String, eventType: SessionEventType): CompletableFuture<Void?> =
        scope.callVoid { service.unsubscribe(sessionKey, eventType) }
}
