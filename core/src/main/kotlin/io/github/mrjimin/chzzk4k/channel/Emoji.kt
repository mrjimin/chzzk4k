package io.github.mrjimin.chzzk4k.channel

import kotlinx.serialization.Serializable

/**
 * 채널의 구독 이모티콘 팩
 *
 * @property emojiPackId 팩 ID. `채널 전용 팩이면 채널 ID와 동일`
 * @property emojiPackName 팩 이름
 * @property emojiPackImageUrl 팩 대표 이미지 주소
 * @property emojiPackLocked 구독하지 않아서 쓸 수 없으면 true
 * @property emojis 팩에 들어 있는 이모티콘 목록
 */
@Serializable
data class EmojiPack(
    val emojiPackId: String,
    val emojiPackName: String = "",
    val emojiPackImageUrl: String? = null,
    val emojiPackLocked: Boolean = false,
    val emojis: List<Emoji> = emptyList(),
)

/**
 * 이모티콘
 *
 * @property emojiId 이모티콘 ID. `{:emojiId:}`
 * @property imageUrl 이미지 주소
 */
@Serializable
data class Emoji(
    val emojiId: String,
    val imageUrl: String? = null,
)
