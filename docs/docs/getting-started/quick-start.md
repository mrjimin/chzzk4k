---
title: 빠르게 시작하기
sidebar_position: 2
description: 클라이언트를 만들고 채널과 방송 정보를 조회하는 가장 기본적인 흐름입니다.
---

# 빠르게 시작하기

이 문서에서는 클라이언트를 만들고, 채널과 방송 상태를 조회한 다음, 정리하는 데까지의 기본 흐름을 따라갑니다.

## 1. 클라이언트 만들기

모든 기능의 시작점은 `Chzzk` 클래스입니다. 생성자는 공개되어 있지 않고, 설정 블록을 받는 `Chzzk { }` 형태로 만듭니다.

```kotlin
// 익명 클라이언트: 공개 정보만 조회합니다.
val anonymous = Chzzk()

// 공식 OpenAPI 키를 지정한 클라이언트
val withKey = Chzzk {
    apiKey(clientId = "클라이언트 ID", clientSecret = "클라이언트 시크릿")
}
```

`Chzzk`는 `AutoCloseable`이므로 사용이 끝나면 닫아야 합니다. Kotlin에서는 `use`를 쓰시는 것이 가장 간단합니다.

## 2. 채널과 방송 조회하기

```kotlin
suspend fun main() {
    Chzzk().use { chzzk ->
        val channelId = "채널 ID"

        val channel = chzzk.channels.get(channelId)
        println("${channel.channelName} (팔로워 ${channel.followerCount}명)")

        val status = chzzk.lives.status(channelId)
        println("방송 제목: ${status.liveTitle}")
        println("시청자: ${status.concurrentUserCount}명")
    }
}
```

`lives.status`는 방송 여부를 주기적으로 확인하는 용도에 맞춘 가벼운 호출이고, 더 많은 정보가 필요하시면 `lives.detail`을 사용하시면 됩니다. 두 호출의 차이는 [방송 조회](../guides/lives.md) 문서에서 설명합니다.

## 3. 오류 처리하기

대상이 없거나 인증이 부족한 경우에는 `ChzzkException`의 하위 타입이 던져집니다.

```kotlin
try {
    chzzk.channels.get("존재하지 않는 ID")
} catch (e: ChzzkException.NotFound) {
    println("채널을 찾을 수 없습니다.")
}
```

예외의 전체 목록은 [오류 처리](../concepts/errors.md)에 있습니다.

## 4. 인증이 필요한 기능으로 넘어가기

방송 목록, 카테고리 검색, 내 채널 관리처럼 인증이 필요한 기능은 API 키나 OAuth 토큰을 지정해야 합니다. 어떤 기능에 무엇이 필요한지는 [인증](../concepts/authentication.md)과 [기능별 인증 요구사항](../reference/service-overview.md)에, 브라우저로 로그인하는 방법은 [OAuth 로그인](../guides/oauth-login.md)에 정리되어 있습니다.

:::tip 예제 프로젝트
저장소의 `example` 모듈에는 채널 조회, 방송 감시, 채팅, 세션, 로그인 예제가 Gradle 태스크로 준비되어 있습니다. 예제는 `CHZZK_CLIENT_ID`, `CHZZK_CLIENT_SECRET`, `CHZZK_ACCESS_TOKEN`, `CHZZK_REFRESH_TOKEN` 환경 변수에서 인증 정보를 읽습니다.
:::
