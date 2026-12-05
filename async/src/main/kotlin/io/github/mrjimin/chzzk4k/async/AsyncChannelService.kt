package io.github.mrjimin.chzzk4k.async

import io.github.mrjimin.chzzk4k.Page
import io.github.mrjimin.chzzk4k.channel.Channel
import io.github.mrjimin.chzzk4k.channel.ChannelManager
import io.github.mrjimin.chzzk4k.channel.ChannelService
import io.github.mrjimin.chzzk4k.channel.ChannelSummary
import io.github.mrjimin.chzzk4k.channel.ChatRules
import io.github.mrjimin.chzzk4k.channel.EmojiPack
import io.github.mrjimin.chzzk4k.channel.Follower
import io.github.mrjimin.chzzk4k.channel.FollowingInfo
import io.github.mrjimin.chzzk4k.channel.Subscriber
import io.github.mrjimin.chzzk4k.channel.SubscriberSort
import kotlinx.coroutines.CoroutineScope
import java.util.concurrent.CompletableFuture

/** [ChannelService]의 [CompletableFuture] 버전 */
class AsyncChannelService internal constructor(private val service: ChannelService, private val scope: CoroutineScope) {

    /** [ChannelService.get] */
    fun get(channelId: String): CompletableFuture<Channel> = scope.call { service.get(channelId) }

    /** [ChannelService.getAll] */
    fun getAll(channelIds: Collection<String>): CompletableFuture<List<Channel>> = scope.call { service.getAll(channelIds) }

    /** [ChannelService.getViaOpenApi] */
    fun getViaOpenApi(channelIds: Collection<String>): CompletableFuture<List<Channel>> =
        scope.call { service.getViaOpenApi(channelIds) }

    /** [ChannelService.chatRules] */
    fun chatRules(channelId: String): CompletableFuture<ChatRules> = scope.call { service.chatRules(channelId) }

    /** [ChannelService.emojiPack] */
    fun emojiPack(channelId: String): CompletableFuture<EmojiPack?> = scope.call { service.emojiPack(channelId) }

    /** [ChannelService.followers] */
    @JvmOverloads
    fun followers(page: Int = 0, size: Int = 30): CompletableFuture<Page<Follower>> =
        scope.call { service.followers(page, size) }

    /** [ChannelService.subscribers] */
    @JvmOverloads
    fun subscribers(page: Int = 0, size: Int = 30, sort: SubscriberSort? = null): CompletableFuture<Page<Subscriber>> =
        scope.call { service.subscribers(page, size, sort) }

    /** [ChannelService.managers] */
    fun managers(): CompletableFuture<List<ChannelManager>> = scope.call { service.managers() }

    /** [ChannelService.followings] */
    fun followings(): CompletableFuture<List<ChannelSummary>> = scope.call { service.followings() }

    /** [ChannelService.followingStatus] */
    fun followingStatus(channelId: String): CompletableFuture<FollowingInfo?> =
        scope.call { service.followingStatus(channelId) }

    /** [ChannelService.recommendations] */
    fun recommendations(): CompletableFuture<List<ChannelSummary>> = scope.call { service.recommendations() }
}
