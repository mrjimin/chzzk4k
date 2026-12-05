package io.github.mrjimin.chzzk4k.internal

/**
 * chzzk4k 모듈끼리만 쓰는 내부 API. 예고 없이 바뀔 수 있음
 *
 * 꼭 써야 하면 `@OptIn(InternalChzzkApi::class)`
 */
@RequiresOptIn(
    message = "chzzk4k 내부 API예요. 예고 없이 바뀔 수 있어요.",
    level = RequiresOptIn.Level.ERROR,
)
@Retention(AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY,
)
annotation class InternalChzzkApi
