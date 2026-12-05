package io.github.mrjimin.chzzk4k.example

import io.github.mrjimin.chzzk4k.chat.socket.ChatEvent
import io.github.mrjimin.chzzk4k.chat.socket.ChatMessage
import io.github.mrjimin.chzzk4k.chat.socket.chatSocket
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/** 실시간 채팅 출력. 로그인하면 입력한 줄을 채팅으로 전송. `./gradlew :example:runChat --args="<채널 ID>"` */
fun main(args: Array<String>): Unit = runBlocking {
    val channelId = channelIdFrom(args, "./gradlew :example:runChat --args=\"<채널 ID>\"")

    chzzkFromEnvironment().use { chzzk ->
        chzzk.chatSocket(channelId).use { chat ->
            val printer = launch(start = CoroutineStart.UNDISPATCHED) {
                chat.events.collect(::printEvent)
            }

            chat.connect()
            chat.requestRecentChats(RECENT_CHAT_COUNT)

            val canSend = !chzzk.isAnonymous
            println(
                if (canSend) "입력한 줄을 채팅으로 보내요. 빈 줄을 입력하면 끝나요."
                else "읽기 전용으로 연결했어요. Enter를 누르면 끝나요.",
            )

            while (true) {
                val line = withContext(Dispatchers.IO) { readlnOrNull() }
                if (line.isNullOrBlank()) break
                if (canSend) chat.send(line)
            }

            chat.disconnect()
            printer.cancel()
        }
    }
}

private const val RECENT_CHAT_COUNT = 10

/** 이벤트 한 줄 출력 */
private fun printEvent(event: ChatEvent) {
    when (event) {
        is ChatEvent.Connected -> println(if (event.reconnecting) "[다시 연결됐어요]" else "[연결됐어요]")
        is ChatEvent.Message -> println("${event.message.sender}: ${event.message.content}")
        is ChatEvent.Donation -> {
            val kind = if (event.isMission) "미션 후원" else "후원"
            println("[$kind ${event.amount.withCommas()}치즈] ${event.message.sender}: ${event.message.content}")
        }
        is ChatEvent.Subscription ->
            println("[구독 ${event.months}개월 · ${event.tierName}] ${event.message.sender}: ${event.message.content}")
        is ChatEvent.RecentChats -> {
            println("[최근 채팅 ${event.events.size}개 · 참여자 ${event.userCount.withCommas()}명]")
            event.events.forEach(::printEvent)
            println("[여기부터 실시간]")
        }
        is ChatEvent.Failure -> System.err.println("[오류] ${event.cause.message}")
        is ChatEvent.Closed -> println(if (event.willReconnect) "[끊겼어요. 다시 연결할게요]" else "[연결을 끊었어요]")
    }
}

/** 보낸 사람 닉네임. 없으면 익명 */
private val ChatMessage.sender: String
    get() = profile?.nickname?.takeIf { it.isNotBlank() } ?: "(익명)"
