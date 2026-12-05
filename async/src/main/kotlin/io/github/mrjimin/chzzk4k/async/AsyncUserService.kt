package io.github.mrjimin.chzzk4k.async

import io.github.mrjimin.chzzk4k.user.User
import io.github.mrjimin.chzzk4k.user.UserService
import kotlinx.coroutines.CoroutineScope
import java.util.concurrent.CompletableFuture

/** [UserService]의 [CompletableFuture] 버전 */
class AsyncUserService internal constructor(private val service: UserService, private val scope: CoroutineScope) {

    /** [UserService.me] */
    fun me(): CompletableFuture<User> = scope.call { service.me() }
}
