package io.github.mrjimin.chzzk4k.async

import io.github.mrjimin.chzzk4k.CursorPage
import io.github.mrjimin.chzzk4k.category.CategoryType
import io.github.mrjimin.chzzk4k.live.LiveDetail
import io.github.mrjimin.chzzk4k.live.LiveService
import io.github.mrjimin.chzzk4k.live.LiveSetting
import io.github.mrjimin.chzzk4k.live.LiveStatus
import io.github.mrjimin.chzzk4k.live.LiveSummary
import kotlinx.coroutines.CoroutineScope
import java.util.concurrent.CompletableFuture

/** [LiveService]의 [CompletableFuture] 버전 */
class AsyncLiveService internal constructor(private val service: LiveService, private val scope: CoroutineScope) {

    /** [LiveService.status] */
    fun status(channelId: String): CompletableFuture<LiveStatus> = scope.call { service.status(channelId) }

    /** [LiveService.detail] */
    fun detail(channelId: String): CompletableFuture<LiveDetail> = scope.call { service.detail(channelId) }

    /** [LiveService.chatChannelId] */
    fun chatChannelId(channelId: String): CompletableFuture<String> = scope.call { service.chatChannelId(channelId) }

    /** [LiveService.list] */
    @JvmOverloads
    fun list(size: Int = 20, next: String? = null): CompletableFuture<CursorPage<LiveSummary>> =
        scope.call { service.list(size, next) }

    /** [LiveService.setting] */
    fun setting(): CompletableFuture<LiveSetting> = scope.call { service.setting() }

    /** [LiveService.updateSetting]. null은 그대로 */
    fun updateSetting(
        defaultLiveTitle: String?,
        categoryType: CategoryType?,
        categoryId: String?,
        tags: List<String>?,
    ): CompletableFuture<Void?> = scope.callVoid { service.updateSetting(defaultLiveTitle, categoryType, categoryId, tags) }

    /** [LiveService.streamKey] */
    fun streamKey(): CompletableFuture<String> = scope.call { service.streamKey() }
}
