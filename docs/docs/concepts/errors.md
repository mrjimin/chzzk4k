---
title: 오류 처리
sidebar_position: 3
description: ChzzkException의 종류와 발생 조건, 처리 방법을 설명합니다.
---

# 오류 처리

chzzk4k의 실패는 `ChzzkException`으로 전달됩니다. 이 클래스는 `RuntimeException`을 상속하는 sealed 클래스이므로, 하위 타입의 종류가 정해져 있고 `when`으로 나누어 처리하기 좋습니다.

## 예외의 종류

| 예외 | 발생하는 경우 |
|---|---|
| `NotLoggedIn` | 로그인이 필요한 기능을 익명 상태에서 호출했을 때 |
| `UnsupportedAuth` | 기능에 필요한 인증 수단(OAuth 토큰, 쿠키, API 키)이 지정되지 않았을 때 |
| `OAuth` | OAuth 로그인이 거부되었거나 제한 시간 안에 끝나지 않았을 때 |
| `Unauthorized` | 인증 문제로 요청이 거절되었을 때입니다. `status`에 401 또는 403이 담깁니다. |
| `NotFound` | 조회하려는 대상이 존재하지 않을 때 |
| `Api` | 그 밖의 API 오류입니다. HTTP 상태 `status`, 응답의 `code`, 원문 `body`를 담고 있습니다. |
| `ChatUnavailable` | 채팅에 연결하는 데 필요한 채팅 채널 ID나 토큰을 얻지 못했을 때 |
| `ChatRejected` | 채팅 서버가 연결을 거부했을 때입니다. `returnCode`와 `returnMessage`를 담고 있습니다. |
| `SessionUnavailable` | 세션 소켓 연결에 실패했을 때 |

`Api`의 기본 메시지에는 상태 코드와 응답 코드, 그리고 응답 본문의 앞 300자가 포함되므로, 예상하지 못한 오류가 났을 때 원인을 찾는 데 도움이 됩니다.

## 처리하는 방법

```kotlin
try {
    val channel = chzzk.channels.get(channelId)
    println(channel.channelName)
} catch (e: ChzzkException) {
    when (e) {
        is ChzzkException.NotFound -> println("채널이 없습니다.")
        is ChzzkException.Unauthorized -> println("인증이 거절되었습니다. (${e.status})")
        is ChzzkException.Api -> println("API 오류: ${e.status} / ${e.code}")
        else -> println("실패했습니다: ${e.message}")
    }
}
```

## 알아 두실 점

채팅 서버가 연결을 거부한 경우, 같은 요청을 다시 보내도 같은 결과가 나오므로 `ChatSocket`은 재연결을 시도하지 않습니다. 이 경우 소켓은 `willReconnect`가 `false`인 `Closed` 이벤트를 내보냅니다. 자세한 동작은 [채팅 소켓](../guides/chat.md) 문서를 참고하십시오.

필수 인자를 잘못 넘긴 경우, 예를 들어 `size`가 허용 범위를 벗어났거나 빈 메시지를 보낸 경우에는 `ChzzkException`이 아니라 일반적인 인자 검증 예외가 발생할 수 있습니다. 각 함수의 허용 범위는 가이드와 KDoc에 적어 두었습니다.
