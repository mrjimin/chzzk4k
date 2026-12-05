package io.github.mrjimin.chzzk4k.restriction

import kotlinx.serialization.Serializable

/**
 * 활동 제한된 채널
 *
 * @property restrictedChannelId 제한된 채널 ID
 * @property restrictedChannelName 제한된 채널 이름
 * @property createdDate 제한한 시각
 * @property releaseDate 제한이 풀리는 시각
 */
@Serializable
data class RestrictedChannel(
    val restrictedChannelId: String,
    val restrictedChannelName: String = "",
    val createdDate: String? = null,
    val releaseDate: String? = null,
)
