package io.github.mrjimin.chzzk4k.example

import io.github.mrjimin.chzzk4k.session.SessionEventType
import io.github.mrjimin.chzzk4k.session.socket.SessionEvent
import io.github.mrjimin.chzzk4k.session.socket.sessionSocket
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/** 공식 세션으로 내 방송 채팅·후원·구독 수신. API 키와 토큰 환경 변수 필요. `./gradlew :example:runSession` */
fun main(): Unit = runBlocking {
    requireEnv(CLIENT_ID_ENV)
    requireEnv(ACCESS_TOKEN_ENV)

    chzzkFromEnvironment().use { chzzk ->
        chzzk.sessionSocket().use { session ->
            val printer = launch(start = CoroutineStart.UNDISPATCHED) {
                session.events.collect(::printEvent)
            }

            SessionEventType.entries.forEach { session.subscribe(it) }
            session.connect()
            println("내 방송 이벤트를 기다려요. Enter를 누르면 끝나요.")

            withContext(Dispatchers.IO) { readlnOrNull() }
            session.disconnect()
            printer.cancel()
        }
    }
}

/** 이벤트 한 줄 출력 */
private fun printEvent(event: SessionEvent) {
    when (event) {
        is SessionEvent.Connected -> println("[세션 연결됨${if (event.reconnecting) " (재연결)" else ""}]")
        is SessionEvent.Subscribed -> println("[구독 시작: ${event.eventType}]")
        is SessionEvent.Unsubscribed -> println("[구독 취소: ${event.eventType}]")
        is SessionEvent.Revoked -> println("[권한 회수로 구독 해지: ${event.eventType}]")
        is SessionEvent.Chat -> println("${event.chat.profile?.nickname ?: "(익명)"}: ${event.chat.content}")
        is SessionEvent.Donation -> with(event.donation) {
            println("[후원 ${payAmount.withCommas()}원] $donatorNickname: $donationText")
        }
        is SessionEvent.Subscription -> with(event.subscription) {
            println("[구독 ${month}개월 · $tierName] $subscriberNickname")
        }
        is SessionEvent.Failure -> System.err.println("[오류] ${event.cause.message}")
        is SessionEvent.Closed -> println(if (event.willReconnect) "[끊겼어요. 다시 연결할게요]" else "[세션 종료]")
    }
}
