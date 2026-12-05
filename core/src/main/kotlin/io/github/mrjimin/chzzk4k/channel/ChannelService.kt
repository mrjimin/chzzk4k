package io.github.mrjimin.chzzk4k.channel

import io.github.mrjimin.chzzk4k.ChzzkException
import io.github.mrjimin.chzzk4k.Page
import io.github.mrjimin.chzzk4k.internal.ChzzkHttp
import io.github.mrjimin.chzzk4k.internal.ChzzkUrls
import io.github.mrjimin.chzzk4k.internal.RawList
import io.github.mrjimin.chzzk4k.internal.RawPage
import io.github.mrjimin.chzzk4k.internal.decode
import io.github.mrjimin.chzzk4k.internal.orNotFound
import io.github.mrjimin.chzzk4k.internal.requireSize
import io.github.mrjimin.chzzk4k.internal.stringField
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/** 채널 조회 (`chzzk.channels`) */
class ChannelService internal constructor(private val http: ChzzkHttp) {

    /** 채널 하나 조회. 없으면 [ChzzkException.NotFound] */
    suspend fun get(channelId: String): Channel {
        val content = http.get("${ChzzkUrls.API}/service/v1/channels/$channelId")
        if (content.stringField("channelId") == null) {
            throw ChzzkException.NotFound("The channel does not exist: $channelId")
        }
        return content.decode()
    }

    /** 여러 채널 동시 조회. 하나라도 없으면 [ChzzkException.NotFound] */
    suspend fun getAll(channelIds: Collection<String>): List<Channel> = coroutineScope {
        channelIds.map { channelId -> async { get(channelId) } }.awaitAll()
    }

    /** 공식 OpenAPI로 채널 최대 20개 한 번에 조회. 없는 채널은 빠짐 */
    suspend fun getViaOpenApi(channelIds: Collection<String>): List<Channel> {
        require(channelIds.size <= MAX_OPEN_API_CHANNELS) { "At most $MAX_OPEN_API_CHANNELS channels: ${channelIds.size}" }
        http.requireApiKey("fetch channels via OpenAPI")
        val url = ChzzkUrls.withQuery("${ChzzkUrls.OPEN_API}/open/v1/channels", "channelIds" to channelIds.joinToString(","))
        return http.get(url, withAccessToken = false).decode<RawList<Channel>>().data
    }

    /** 채팅 규칙. 채널이 없거나 규칙이 없으면 [ChzzkException.NotFound] */
    suspend fun chatRules(channelId: String): ChatRules {
        val notFoundMessage = "The channel or rules of the channel does not exist: $channelId"
        val rules = http.get("${ChzzkUrls.API}/service/v1/channels/$channelId/chat-rules")
            .orNotFound(notFoundMessage)
            .decode<ChatRules>()
        if (rules.updatedDate == null) throw ChzzkException.NotFound(notFoundMessage)
        return rules
    }

    /** 구독 이모티콘 팩. 팩 ID가 채널 ID와 같은 것만, 없으면 null */
    suspend fun emojiPack(channelId: String): EmojiPack? {
        val content = http.get("${ChzzkUrls.API}/service/v1/channels/$channelId/emoji-packs")
        val packs = (content as? JsonObject)?.get("subscriptionEmojiPacks") as? JsonArray ?: return null
        val ownPack = packs.firstOrNull { it.stringField("emojiPackId") == channelId } ?: return null
        return ownPack.decode()
    }

    /** 내 채널 팔로워 (OAuth, `채널 팔로워 조회` 권한) */
    suspend fun followers(page: Int = 0, size: Int = DEFAULT_PAGE_SIZE): Page<Follower> {
        requireSize(size, PAGE_SIZE_RANGE)
        http.requireOAuth("fetch followers")
        val url = ChzzkUrls.withQuery("${ChzzkUrls.OPEN_API}/open/v1/channels/followers", "page" to page, "size" to size)
        return http.get(url).decode<RawPage<Follower>>().toPage()
    }

    /** 내 채널 구독자 (OAuth, `채널 구독자 조회` 권한) */
    suspend fun subscribers(
        page: Int = 0,
        size: Int = DEFAULT_PAGE_SIZE,
        sort: SubscriberSort? = null,
    ): Page<Subscriber> {
        requireSize(size, PAGE_SIZE_RANGE)
        http.requireOAuth("fetch subscribers")
        val url = ChzzkUrls.withQuery(
            "${ChzzkUrls.OPEN_API}/open/v1/channels/subscribers",
            "page" to page,
            "size" to size,
            "sort" to sort?.name,
        )
        return http.get(url).decode<RawPage<Subscriber>>().toPage()
    }

    /** 내 채널 관리자 (OAuth, `채널 관리자 조회` 권한) */
    suspend fun managers(): List<ChannelManager> {
        http.requireOAuth("fetch channel managers")
        return http.get("${ChzzkUrls.OPEN_API}/open/v1/channels/streaming-roles").decode<RawList<ChannelManager>>().data
    }

    /** 내가 팔로우한 채널 (쿠키 로그인) */
    suspend fun followings(): List<ChannelSummary> {
        http.requireCookies("fetch following channels")
        return http.get("${ChzzkUrls.API}/service/v1/channels/followings")
            .orNotFound("Failed to fetch following channels")
            .decode<RawFollowings>()
            .followingList
            .map { it.channel }
    }

    /** 이 채널 팔로우 정보 (쿠키 로그인) */
    suspend fun followingStatus(channelId: String): FollowingInfo? {
        http.requireCookies("fetch the following status")
        return http.get("${ChzzkUrls.API}/service/v1/channels/$channelId/follow")
            .orNotFound("The channel does not exist: $channelId")
            .decode<RawChannelWrapper>()
            .channel
            .personalData
            ?.following
    }

    /** 추천 채널 (쿠키 로그인) */
    suspend fun recommendations(): List<ChannelSummary> {
        http.requireCookies("fetch recommendation channels")
        return http.get("${ChzzkUrls.API}/service/v1/home/recommendation-channels")
            .orNotFound("Failed to fetch recommendation channels")
            .decode<RawRecommendations>()
            .recommendationChannels
            .map { it.channel }
    }

    private companion object {
        const val MAX_OPEN_API_CHANNELS = 20
        const val DEFAULT_PAGE_SIZE = 30
        val PAGE_SIZE_RANGE = 1..50
    }
}

/** 팔로잉 목록 응답 원본 */
@Serializable
internal data class RawFollowings(val followingList: List<RawChannelWrapper> = emptyList())

/** 추천 채널 응답 원본 */
@Serializable
internal data class RawRecommendations(val recommendationChannels: List<RawChannelWrapper> = emptyList())

/** `{ channel }` 응답 원본 */
@Serializable
internal data class RawChannelWrapper(val channel: ChannelSummary)
