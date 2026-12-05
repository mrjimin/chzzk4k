package io.github.mrjimin.chzzk4k.example

import io.github.mrjimin.chzzk4k.ChzzkException
import kotlinx.coroutines.runBlocking

/** 채널 정보와 방송 상태 조회. `./gradlew :example:runChannel --args="<채널 ID>"` */
fun main(args: Array<String>): Unit = runBlocking {
    val channelId = channelIdFrom(args, "./gradlew :example:runChannel --args=\"<채널 ID>\"")

    chzzkFromEnvironment().use { chzzk ->
        val channel = try {
            chzzk.channels.get(channelId)
        } catch (e: ChzzkException.NotFound) {
            exitWithMessage("채널을 찾지 못했어요: $channelId")
        }

        println("채널: ${channel.channelName}${if (channel.verifiedMark) " ✔" else ""}")
        println("팔로워: ${channel.followerCount.withCommas()}명")
        if (channel.channelDescription.isNotBlank()) println("소개: ${channel.channelDescription}")

        val status = chzzk.lives.status(channelId)
        println()
        if (status.isOnline) {
            println("지금 방송 중이에요!")
            println("제목: ${status.liveTitle.orEmpty()}")
            println("카테고리: ${status.liveCategoryValue ?: "없음"}")
            println("시청자: ${status.concurrentUserCount.withCommas()}명")
            if (status.tags.isNotEmpty()) println("태그: ${status.tags.joinToString(", ")}")
        } else {
            println("지금은 방송하지 않아요.")
        }

        chzzk.channels.emojiPack(channelId)?.let { pack ->
            println()
            println("구독 이모티콘 '${pack.emojiPackName}': ${pack.emojis.size}개")
        }
    }
}
