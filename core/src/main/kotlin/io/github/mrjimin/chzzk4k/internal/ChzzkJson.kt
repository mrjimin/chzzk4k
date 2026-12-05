package io.github.mrjimin.chzzk4k.internal

import io.github.mrjimin.chzzk4k.ChzzkException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull

/** 모르는 필드는 무시하고 잘못된 값은 기본값으로 읽는 공용 [Json] */
@InternalChzzkApi
val ChzzkJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    explicitNulls = false
}

/** [ChzzkJson]으로 [T] 디코드 */
@InternalChzzkApi
inline fun <reified T> JsonElement.decode(): T = ChzzkJson.decodeFromJsonElement<T>(this)

/** [JsonNull]이면 [ChzzkException.NotFound], 아니면 그대로 반환 */
@InternalChzzkApi
fun JsonElement.orNotFound(message: String): JsonElement =
    if (this is JsonNull) throw ChzzkException.NotFound(message) else this

/** 객체의 [key] 필드를 문자열로, 없으면 null */
@InternalChzzkApi
fun JsonElement.stringField(key: String): String? =
    ((this as? JsonObject)?.get(key) as? JsonPrimitive)?.contentOrNull

/** 객체의 [key] 필드를 정수로, 없으면 null */
@InternalChzzkApi
fun JsonElement.intField(key: String): Int? =
    ((this as? JsonObject)?.get(key) as? JsonPrimitive)?.intOrNull
