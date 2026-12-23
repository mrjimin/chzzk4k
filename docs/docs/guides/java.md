---
title: Java에서 사용하기
sidebar_position: 7
description: async 모듈의 CompletableFuture 브릿지를 Java에서 사용하는 방법입니다.
---

# Java에서 사용하기

Kotlin의 `suspend` 함수는 Java에서 다루기 불편합니다. `async` 모듈은 `core`의 서비스를 `CompletableFuture`를 돌려주는 형태로 감싸, Java 프로젝트에서도 같은 기능을 쓸 수 있게 해 줍니다.

```kotlin
dependencies {
    implementation("io.github.mrjimin:chzzk4k-async:{version}")
}
```

## 클라이언트 만들기

`ChzzkAsync.builder()`로 설정한 뒤 `build()`를 호출합니다. 빌더에서 지정할 수 있는 항목은 Kotlin 쪽 설정과 같습니다.

```java
try (ChzzkAsync client = ChzzkAsync.builder()
        .apiKey("클라이언트 ID", "클라이언트 시크릿")
        .debug(false)
        .build()) {

    client.getChannels().get("채널 ID")
            .thenAccept(channel -> System.out.println(channel.getChannelName()))
            .join();
}
```

| 빌더 메서드 | 설명 |
|---|---|
| `apiKey(clientId, clientSecret)` | 공식 OpenAPI 키 |
| `cookies(nidAut, nidSes)` | 네이버 로그인 쿠키 |
| `oauth(accessToken)` / `oauth(accessToken, refreshToken)` | 이미 발급받은 OAuth 토큰 |
| `debug(enabled)` | 모든 응답을 출력합니다. 개발 중에만 사용하십시오. |
| `httpClient(client)` | 직접 만든 Ktor `HttpClient`를 사용합니다. |

이미 만들어 둔 `Chzzk` 인스턴스가 있다면 `new ChzzkAsync(chzzk)`로 감쌀 수도 있습니다.

## 서비스

`ChzzkAsync`는 `core`의 서비스와 같은 이름으로 비동기 서비스를 제공하며, 모든 호출이 `CompletableFuture`를 돌려줍니다. Java에서는 Kotlin 속성이 `getChannels()`처럼 getter로 보입니다.

| Java에서의 접근 | 대응하는 서비스 |
|---|---|
| `getChannels()` | `channels` |
| `getLives()` | `lives` |
| `getCategories()` | `categories` |
| `getChats()` | `chats` |
| `getRestrictions()` | `restrictions` |
| `getSessions()` | `sessions` |
| `getUsers()` | `users` |
| `getOauth()` | `oauth` |

함수 이름과 인자는 Kotlin 서비스와 같습니다. 기본값이 있는 인자는 `followers`, `subscribers`처럼 오버로드가 제공되는 경우에만 생략할 수 있으므로, 나머지는 모든 인자를 넘기셔야 할 수 있습니다. 정확한 시그니처는 [KDoc](https://mrjimin.github.io/chzzk4k/api/)에서 확인하십시오.

## 결과를 기다리는 방법

일반적인 `CompletableFuture`와 똑같이 `thenApply`, `thenAccept`로 이어 붙이시거나, 동기 코드에서는 `join()`으로 기다리시면 됩니다. 호출이 실패하면 퓨처가 예외로 완료되며, `join()`에서는 `CompletionException`으로 한 번 감싸여 나옵니다.

```java
client.getLives().status("채널 ID")
        .thenApply(status -> status.getConcurrentUserCount())
        .exceptionally(error -> -1)
        .thenAccept(count -> System.out.println("시청자 수: " + count));
```

## 알아 두실 점

비동기 서비스는 내부의 코루틴 스코프에서 `Dispatchers.IO`로 실행됩니다. 이 스코프나 실행기는 바깥에서 지정할 수 없습니다. `close()`를 호출하면 진행 중인 호출이 취소된 뒤 클라이언트가 닫히므로, try-with-resources를 쓰시는 경우 블록을 벗어나기 전에 필요한 결과를 받아 두셔야 합니다.

현재 `async` 모듈에는 REST 서비스용 래퍼가 들어 있으며, 실시간 소켓인 `ChatSocket`과 `SessionSocket`을 위한 래퍼는 포함되어 있지 않습니다.
