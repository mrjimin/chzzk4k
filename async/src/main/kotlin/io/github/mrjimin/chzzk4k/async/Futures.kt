package io.github.mrjimin.chzzk4k.async

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.future.future
import java.util.concurrent.CompletableFuture

/** [block]을 이 [CoroutineScope]에서 실행하는 [CompletableFuture] */
internal fun <T> CoroutineScope.call(block: suspend () -> T): CompletableFuture<T> = future { block() }

/** 반환값 없는 [block]을 실행하는 `CompletableFuture<Void>` */
internal fun CoroutineScope.callVoid(block: suspend () -> Unit): CompletableFuture<Void?> = future {
    block()
    null
}
