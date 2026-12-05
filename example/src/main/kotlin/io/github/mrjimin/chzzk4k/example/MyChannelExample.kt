package io.github.mrjimin.chzzk4k.example

import io.github.mrjimin.chzzk4k.ChzzkException
import kotlinx.coroutines.runBlocking

/** 내 채널 현황 조회 (팔로워, 구독자, 관리자, 방송·채팅 설정). 토큰 환경 변수 필요. `./gradlew :example:runMyChannel` */
fun main(): Unit = runBlocking {
    requireEnv(ACCESS_TOKEN_ENV)

    chzzkFromEnvironment().use { chzzk ->
        val me = chzzk.users.me()
        println("${me.nickname}님의 채널")

        section("팔로워") {
            val followers = chzzk.channels.followers(size = PREVIEW_SIZE)
            println("전체 ${followers.totalCount.withCommas()}명, 최근: ${followers.items.joinToString { it.channelName }}")
        }
        section("구독자") {
            val subscribers = chzzk.channels.subscribers(size = PREVIEW_SIZE)
            println("전체 ${subscribers.totalCount.withCommas()}명")
            subscribers.items.forEach { println("  ${it.channelName} · ${it.month}개월 · 티어${it.tierNo}") }
        }
        section("관리자") {
            chzzk.channels.managers().forEach { println("  ${it.managerChannelName} · ${it.userRole}") }
        }
        section("방송 설정") {
            val setting = chzzk.lives.setting()
            println("제목: ${setting.defaultLiveTitle}")
            println("카테고리: ${setting.category?.categoryValue ?: "없음"}")
            println("태그: ${setting.tags.joinToString(", ")}")
        }
        section("채팅 설정") {
            val settings = chzzk.chats.settings()
            println("채팅 가능: ${settings.chatAvailableGroup}, 저속 모드: ${settings.chatSlowModeSec}초")
        }
    }
}

private const val PREVIEW_SIZE = 5

/** 제목 출력 후 [block] 실행. 권한이 없으면 건너뜀 */
private suspend fun section(title: String, block: suspend () -> Unit) {
    println()
    println("[$title]")
    try {
        block()
    } catch (e: ChzzkException.Unauthorized) {
        println("  권한이 없어요. 개발자 센터에서 API Scope를 확인하세요.")
    }
}
