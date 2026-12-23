---
title: 채팅 소켓
sidebar_position: 4
description: ChatSocket으로 실시간 채팅을 받고 보내는 방법을 설명합니다.
---

# 채팅 소켓

방송의 실시간 채팅은 `chat` 모듈의 `ChatSocket`으로 다룹니다. 채팅을 읽는 데는 로그인이 필요하지 않습니다.

```kotlin
dependencies {
    implementation("io.github.mrjimin:chzzk4k-chat:{version}")
}
```

## 연결하고 받기

`Chzzk`의 확장 함수 `chatSocket`으로 소켓을 만들고, `events`를 수집한 다음 `connect()`를 호출합니다.

```kotlin
import io.github.mrjimin.chzzk4k.chat.socket.ChatEvent
import io.github.mrjimin.chzzk4k.chat.socket.chatSocket

suspend fun main() = coroutineScope {
    Chzzk().use { chzzk ->
        chzzk.chatSocket("채널 ID").use { chat ->
            val printer = launch(start = CoroutineStart.UNDISPATCHED) {
                chat.events.collect { event ->
                    if (event is ChatEvent.Message) {
                        val name = event.message.profile?.nickname ?: "(익명)"
                        println("$name: ${event.message.content}")
                    }
                }
            }

            chat.connect()
            awaitCancellation() // 실제로는 종료 조건에 맞게 바꾸십시오.
        }
    }
}
```

:::tip 먼저 수집하고, 그다음에 연결하십시오
`events`는 연결된 직후부터 이벤트가 흘러나오는 `SharedFlow`입니다. `connect()`보다 먼저 수집을 시작해야 처음 들어오는 이벤트를 놓치지 않으며, 위 예제의 `UNDISPATCHED`가 그 순서를 보장합니다.
:::

`connect()`는 서버와의 핸드셰이크가 끝날 때까지 기다리다가 돌아옵니다. 첫 연결이 실패하면 그 오류가 `connect()`에서 던져지고, 이후에 끊어지는 경우는 이벤트로 알려 줍니다.

## 이벤트의 종류

| 이벤트 | 담고 있는 값 |
|---|---|
| `Connected` | `reconnecting`: 자동 재연결로 연결된 것인지 |
| `Closed` | `code`, `reason`, `willReconnect`: 연결이 끊어졌고 다시 연결할 예정인지 |
| `Failure` | `cause`: 오류입니다. 연결이 끊어지지 않는 오류도 포함합니다. |
| `Message` | `message`: 일반 채팅 |
| `Donation` | `message`, `amount`(치즈 수), `donationType`, `isMission` |
| `Subscription` | `message`, `months`(누적 구독 개월 수), `tierName` |
| `RecentChats` | `events`(오래된 순서), `userCount`(현재 채팅 참여자 수) |

이벤트는 sealed 인터페이스이므로 `when`으로 빠짐없이 분기하실 수 있습니다. 채팅 한 건은 `ChatMessage`이며, 보낸 사람의 `profile`(닉네임 등)과 `content`를 읽을 수 있습니다. 익명 후원처럼 프로필이 없는 경우가 있으므로 `profile`은 `null`일 수 있다는 점에 유의하십시오.

## 최근 채팅 불러오기

연결한 뒤 `requestRecentChats`를 호출하면 직전 채팅이 `RecentChats` 이벤트로 도착합니다. 개수는 1에서 50 사이여야 합니다.

```kotlin
chat.connect()
chat.requestRecentChats(count = 10)
```

## 채팅 보내기

`send`는 채팅 메시지를 보냅니다. 로그인한 상태로 연결되어 있어야 하며, 익명으로 연결한 소켓은 읽기만 가능합니다.

```kotlin
if (!chzzk.isAnonymous) {
    chat.send("안녕하세요!")
}
```

공식 OpenAPI로 내 채널에 채팅을 보내는 방법은 [채널 관리](manage.md)에서 따로 다룹니다.

## 끊어지면 어떻게 되나요

`autoReconnect`가 켜져 있으면(기본값) 서버가 연결을 끊었을 때 라이브러리가 다시 연결합니다. 재시도 간격은 1초에서 시작해 실패할 때마다 두 배로 늘어나 최대 30초까지 늘어나며, 연결이 성공하면 처음 값으로 돌아갑니다. 서버가 연결 자체를 거부한 경우(`ChatRejected`)에는 재시도해도 결과가 같으므로 다시 연결하지 않고, `willReconnect`가 `false`인 `Closed` 이벤트를 내보냅니다.

## 종료하기

| 호출 | 동작 |
|---|---|
| `disconnect()` | 연결을 끊고 자동 재연결도 멈춥니다. 나중에 `connect()`를 다시 호출할 수 있습니다. |
| `close()` | 소켓을 영구히 닫습니다. 다시 연결할 수 없습니다. |

`chatSocket`에 `httpClient`를 넘기지 않으면 라이브러리가 WebSocket을 지원하는 CIO 클라이언트를 만들고 `close()` 때 함께 닫습니다. 직접 만든 클라이언트를 넘기실 때는 WebSockets 플러그인을 설치해 두셔야 하며, 이 경우 `close()`는 클라이언트를 닫지 않습니다.
