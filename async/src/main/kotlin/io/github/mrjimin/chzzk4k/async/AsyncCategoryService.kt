package io.github.mrjimin.chzzk4k.async

import io.github.mrjimin.chzzk4k.category.Category
import io.github.mrjimin.chzzk4k.category.CategoryService
import kotlinx.coroutines.CoroutineScope
import java.util.concurrent.CompletableFuture

/** [CategoryService]의 [CompletableFuture] 버전 */
class AsyncCategoryService internal constructor(private val service: CategoryService, private val scope: CoroutineScope) {

    /** [CategoryService.search] */
    @JvmOverloads
    fun search(query: String, size: Int = 20): CompletableFuture<List<Category>> = scope.call { service.search(query, size) }
}
