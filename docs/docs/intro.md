---
slug: /
title: 소개
sidebar_position: 1
description: 치지직(CHZZK)을 위한 비공식 Kotlin 라이브러리, chzzk4k를 소개합니다.
---

# chzzk4k

chzzk4k는 치지직(CHZZK)을 위한 비공식 Kotlin 라이브러리입니다. [chzzk4j](https://github.com/R2turnTrue/chzzk4j)를 바탕으로 하되, 코루틴을 중심에 두고 구조를 처음부터 다시 설계했습니다. 현재는 0.x 단계이므로 버전이 올라가는 동안 API가 바뀔 수 있습니다.

모든 네트워크 호출은 `suspend` 함수로 제공되고, 채팅과 세션처럼 이벤트가 계속 흘러오는 기능은 `Flow`로 제공됩니다. 로그인은 치지직 공식 OpenAPI의 OAuth를 사용하며, 발급받은 토큰은 만료되면 라이브러리가 알아서 갱신합니다. Java 프로젝트에서는 `async` 모듈을 통해 같은 기능을 `CompletableFuture`로 사용할 수 있습니다.

## 가장 짧은 예제

```kotlin
import io.github.mrjimin.chzzk4k.Chzzk

suspend fun main() {
    Chzzk().use { chzzk ->
        val channel = chzzk.channels.get("채널 ID")
        println("${channel.channelName}: 팔로워 ${channel.followerCount}명")
    }
}
```

인증 정보를 주지 않으면 익명 클라이언트가 만들어지며, 공개된 채널과 방송 정보는 이것만으로 조회할 수 있습니다.

## 문서 구성

처음 사용하신다면 [설치](getting-started/installation.md)와 [빠르게 시작하기](getting-started/quick-start.md)를 차례로 읽으시면 됩니다. 라이브러리의 구조와 인증 방식, 오류 처리 방식은 [개념](concepts/architecture.md) 장에 정리되어 있으며, 채널 조회부터 채팅, 세션, 로그인까지 실제 작업별 사용법은 [가이드](guides/channels.md) 장에서 다룹니다. 어떤 기능에 어떤 인증이 필요한지 한눈에 보시려면 [기능별 인증 요구사항](reference/service-overview.md)을 참고하십시오.

클래스와 함수의 전체 목록은 [API 레퍼런스(KDoc)](https://mrjimin.github.io/chzzk4k/api/)에서 확인하실 수 있습니다.

:::note 비공식 라이브러리입니다
chzzk4k는 네이버 및 치지직과 관계없는 개인 프로젝트입니다. 공식 OpenAPI와 함께 일부 비공식 엔드포인트를 사용하므로, 서비스 측의 변경으로 동작이 달라질 수 있습니다.
:::
