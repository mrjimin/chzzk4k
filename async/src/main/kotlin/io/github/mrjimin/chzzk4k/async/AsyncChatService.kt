package io.github.mrjimin.chzzk4k.async

import io.github.mrjimin.chzzk4k.chat.ChatService
import io.github.mrjimin.chzzk4k.chat.ChatSettings
import kotlinx.coroutines.CoroutineScope
import java.util.concurrent.CompletableFuture

/** [ChatService]의 [CompletableFuture] 버전 */
class AsyncChatService internal constructor(private val service: ChatService, private val scope: CoroutineScope) {

    /** [ChatService.send] */
    fun send(message: String): CompletableFuture<String> = scope.call { service.send(message) }

    /** [ChatService.postNotice] */
    fun postNotice(message: String): CompletableFuture<Void?> = scope.callVoid { service.postNotice(message) }

    /** [ChatService.pinNotice] */
    fun pinNotice(messageId: String): CompletableFuture<Void?> = scope.callVoid { service.pinNotice(messageId) }

    /** [ChatService.settings] */
    fun settings(): CompletableFuture<ChatSettings> = scope.call { service.settings() }

    /** [ChatService.updateSettings] */
    fun updateSettings(settings: ChatSettings): CompletableFuture<Void?> = scope.callVoid { service.updateSettings(settings) }

    /** [ChatService.blind] */
    fun blind(chatChannelId: String, messageTime: Long, senderChannelId: String): CompletableFuture<Void?> =
        scope.callVoid { service.blind(chatChannelId, messageTime, senderChannelId) }
}
