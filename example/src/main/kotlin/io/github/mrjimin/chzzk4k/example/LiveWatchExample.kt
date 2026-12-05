package io.github.mrjimin.chzzk4k.example

import io.github.mrjimin.chzzk4k.live.LiveStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.time.Duration.Companion.seconds

private const val DEFAULT_INTERVAL_SECONDS = 30L
private const val MIN_INTERVAL_SECONDS = 5L
private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

/** 방송 시작·종료 감시. 오류가 나도 계속. `./gradlew :example:runLiveWatch --args="<채널 ID> [간격(초)]"` */
fun main(args: Array<String>): Unit = runBlocking {
    val channelId = channelIdFrom(args, "./gradlew :example:runLiveWatch --args=\"<채널 ID> [확인 간격(초)]\"")
    val intervalSeconds = (args.getOrNull(1)?.toLongOrNull() ?: DEFAULT_INTERVAL_SECONDS)
        .coerceAtLeast(MIN_INTERVAL_SECONDS)

    chzzkFromEnvironment().use { chzzk ->
        val channelName = chzzk.channels.get(channelId).channelName
        log("'$channelName' 채널을 ${intervalSeconds}초마다 확인해요. 끝내려면 Ctrl+C를 누르세요.")

        var wasOnline: Boolean? = null
        while (true) {
            try {
                val status = chzzk.lives.status(channelId)
                if (status.isOnline != wasOnline) {
                    log(describeChange(status, isFirstCheck = wasOnline == null))
                    wasOnline = status.isOnline
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log("확인하지 못했어요: ${e.message}")
            }
            delay(intervalSeconds.seconds)
        }
    }
}

/** 상태 변화 한 줄. [isFirstCheck]면 지금 상태 */
private fun describeChange(status: LiveStatus, isFirstCheck: Boolean): String = when {
    status.isOnline && isFirstCheck -> "지금 방송 중이에요: ${status.liveTitle.orEmpty()}"
    status.isOnline -> "방송이 시작됐어요! ${status.liveTitle.orEmpty()}"
    isFirstCheck -> "지금은 방송하지 않아요."
    else -> "방송이 끝났어요."
}

private fun log(message: String) {
    println("[${LocalTime.now().format(TIME_FORMAT)}] $message")
}
