package io.github.mrjimin.chzzk4k.async

import io.github.mrjimin.chzzk4k.CursorPage
import io.github.mrjimin.chzzk4k.restriction.RestrictedChannel
import io.github.mrjimin.chzzk4k.restriction.RestrictionService
import kotlinx.coroutines.CoroutineScope
import java.util.concurrent.CompletableFuture

/** [RestrictionService]의 [CompletableFuture] 버전 */
class AsyncRestrictionService internal constructor(private val service: RestrictionService, private val scope: CoroutineScope) {

    /** [RestrictionService.list] */
    @JvmOverloads
    fun list(size: Int = 30, next: String? = null): CompletableFuture<CursorPage<RestrictedChannel>> =
        scope.call { service.list(size, next) }

    /** [RestrictionService.add] */
    fun add(targetChannelId: String): CompletableFuture<Void?> = scope.callVoid { service.add(targetChannelId) }

    /** [RestrictionService.remove] */
    fun remove(targetChannelId: String): CompletableFuture<Void?> = scope.callVoid { service.remove(targetChannelId) }

    /** [RestrictionService.addTemporary] */
    fun addTemporary(targetChannelId: String, chatChannelId: String): CompletableFuture<Void?> =
        scope.callVoid { service.addTemporary(targetChannelId, chatChannelId) }

    /** [RestrictionService.removeTemporary] */
    fun removeTemporary(targetChannelId: String, chatChannelId: String): CompletableFuture<Void?> =
        scope.callVoid { service.removeTemporary(targetChannelId, chatChannelId) }
}
