package io.github.mrjimin.chzzk4k.category

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 방송 카테고리
 *
 * @property categoryType 카테고리 종류
 * @property categoryId 카테고리 ID
 * @property categoryValue 카테고리 이름
 * @property posterImageUrl 포스터 이미지 주소
 */
@Serializable
data class Category(
    val categoryType: CategoryType? = null,
    val categoryId: String = "",
    val categoryValue: String = "",
    val posterImageUrl: String? = null,
)

/** 카테고리 종류 */
@Serializable
enum class CategoryType {
    /** 게임 */
    @SerialName("GAME") GAME,

    /** 스포츠 */
    @SerialName("SPORTS") SPORTS,

    /** 기타 */
    @SerialName("ETC") ETC,
}
