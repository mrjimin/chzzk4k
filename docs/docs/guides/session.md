---
title: 세션 소켓
sidebar_position: 5
description: 공식 세션으로 채팅, 후원, 구독 이벤트를 구독하는 방법을 설명합니다.
---

# 세션 소켓

세션은 치지직 공식 OpenAPI가 제공하는 이벤트 수신 방식입니다. 소켓에 연결한 뒤 받고 싶은 이벤트를 구독하면, 내 채널에서 일어나는 채팅, 후원, 구독 소식이 `Flow`로 전달됩니다. 공식 API이므로 OAuth 로그인이 필요합니다.

```kotlin
dependencies {
    implementation("io.github.mrjimin:chzzk4k-session:{version}")
}
```

## 연결하고 구독하기

```kotlin
import io.github.mrjimin.chzzk4k.session.SessionEventType
import io.github.mrjimin.chzzk4k.session.socket.SessionEvent
import io.github.mrjimin.chzzk4k.session.socket.sessionSocket

suspend fun watch(chzzk: Chzzk) = coroutineScope {
    chzzk.sessionSocket().use { session ->
        val collector = launch(start = CoroutineStart.UNDISPATCHED) {
            session.events.collect { event ->
                when (event) {
                    is SessionEvent.Connected -> println("연결되었습니다.")
                    is SessionEvent.Chat -> println(event.chat)
                    is SessionEvent.Donation -> println(event.donation)
                    is SessionEvent.Subscription -> println(event.subscription)
                    is SessionEvent.Failure -> System.err.println(event.cause.message)
                    else -> Unit
                }
            }
        }

        session.subscribe(SessionEventType.CHAT)
        session.subscribe(SessionEventType.DONATION)
        session.connect()

        awaitCancellation()
    }
}
```

채팅 소켓과 마찬가지로 `events`를 먼저 수집한 다음 `connect()`를 호출하십시오. `subscribe`는 연결 전에 불러 두면 연결되는 순간 적용되고, 연결된 뒤에 부르면 곧바로 적용됩니다. 한 번 한 구독은 재연결되어도 유지됩니다.

## 세션의 종류

`sessionSocket`의 `type`은 `SessionType`이며 기본값은 `USER`입니다.

| 종류 | 필요한 인증 |
|---|---|
| `USER` | 사용자의 OAuth 토큰 |
| `CLIENT` | API 키 |

구독할 수 있는 이벤트는 `SessionEventType`의 `CHAT`, `DONATION`, `SUBSCRIPTION` 세 가지입니다. 구독을 취소하려면 `unsubscribe`를 호출하십시오.

## 이벤트의 종류

| 이벤트 | 담고 있는 값 |
|---|---|
| `Connected` | `sessionKey`, `reconnecting` |
| `Subscribed` | `eventType`, `channelId`: 구독이 시작되었습니다. |
| `Unsubscribed` | `eventType`, `channelId`: 구독이 취소되었습니다. |
| `Revoked` | `eventType`, `channelId`: 권한이 회수되어 구독이 해제되었습니다. |
| `Chat` | `chat`: 채팅 |
| `Donation` | `donation`: 후원 |
| `Subscription` | `subscription`: 구독 |
| `Failure` | `cause`: 오류입니다. 연결이 끊어지지 않는 오류도 포함합니다. |
| `Closed` | `reason`, `willReconnect` |

## 재연결

`autoReconnect`가 켜져 있으면(기본값) 세션이 끊어졌을 때 새 세션 주소를 받아 다시 연결합니다. 재시도 간격은 1초에서 시작해 최대 30초까지 두 배씩 늘어납니다. 다시 연결되면 구독이 자동으로 복원되고, 이때의 `Connected` 이벤트는 `reconnecting`이 `true`입니다. 연결을 유지하기 위한 ping은 서버가 알려 준 간격에 맞춰 보내며, 응답이 제때 오지 않으면 연결을 닫고 재연결 절차로 넘어갑니다.

## 세션 관리 API

소켓 없이 세션 자체를 다루는 호출은 `chzzk.sessions`에 있습니다.

```kotlin
val url = chzzk.sessions.createUrl(SessionType.USER)
val page = chzzk.sessions.list(SessionType.USER, page = 0, size = 20)

chzzk.sessions.subscribe(sessionKey, SessionEventType.CHAT)
chzzk.sessions.unsubscribe(sessionKey, SessionEventType.CHAT)
```

`list`는 최근 90일 동안의 세션을 돌려주며 `size`는 1에서 50 사이입니다. 소켓을 직접 만들지 않고 이 호출만 쓰실 일은 많지 않지만, 다른 환경에서 세션을 관리하는 경우에 유용합니다.

## 세션으로 받은 채팅 숨기기

`session` 모듈은 `ChatService`에 `blind` 확장 함수를 더해 줍니다. 세션으로 받은 채팅을 그대로 넘기면 해당 메시지를 숨길 수 있습니다.

```kotlin
chzzk.chats.blind(chat) // chat: SessionEvent.Chat에서 꺼낸 값
```
