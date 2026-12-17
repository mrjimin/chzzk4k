---
title: chzzk4j에서 옮기기
sidebar_position: 1
description: chzzk4j에서 chzzk4k로 옮길 때 달라지는 점을 정리합니다.
---

# chzzk4j에서 옮기기

chzzk4k는 chzzk4j의 API를 그대로 옮긴 것이 아니라, 같은 서비스를 대상으로 구조부터 다시 설계한 라이브러리입니다. 그래서 클래스와 메서드를 일대일로 바꿔 주는 대응표는 제공하지 않으며, 대신 접근 방식이 어떻게 달라졌는지를 설명합니다.

## 한눈에 보는 차이

| 항목 | chzzk4j | chzzk4k |
|---|---|---|
| 언어 | Java | Kotlin |
| 비동기 처리 | 동기 호출 중심 | `suspend` 함수와 `Flow` |
| 클라이언트 설정 | 빌더 | `Chzzk { }` 설정 블록 |
| 기능의 배치 | 클라이언트 중심 | 기능별 서비스(`channels`, `lives`, ...) |
| 인증 | 쿠키 중심 | API 키, OAuth, 쿠키를 함께 사용 가능 |
| 로그인 | 별도 구현이 필요 | `oauth.login()`으로 공식 OAuth 처리 |
| 오류 | 여러 종류의 예외 | sealed 클래스 `ChzzkException` |
| 채팅 | 리스너 콜백 | `SharedFlow`로 이벤트 수집 |
| 구성 | 단일 라이브러리 | `core`, `chat`, `session`, `async` 모듈 |

## 달라진 개념

**기능이 서비스로 나뉘었습니다.** 하나의 클라이언트에 메서드가 모여 있던 방식 대신, `chzzk.channels.get(...)`, `chzzk.lives.status(...)`처럼 주제별 서비스를 거쳐 호출합니다. 찾는 기능이 어느 서비스에 있는지는 [구조](../concepts/architecture.md)에 정리되어 있습니다.

**비동기가 기본입니다.** 네트워크를 쓰는 호출은 모두 `suspend` 함수입니다. 코루틴 안에서 호출하시거나, Java라면 `async` 모듈의 `CompletableFuture` 브릿지를 사용하십시오. 자세한 방법은 [Java에서 사용하기](../guides/java.md)에 있습니다.

**채팅은 콜백이 아니라 흐름입니다.** 리스너를 등록하는 대신 `ChatSocket.events`를 수집하고 `when`으로 이벤트를 나눕니다. 연결이 끊어졌을 때의 재연결도 라이브러리가 맡습니다. 사용법은 [채팅 소켓](../guides/chat.md)을 참고하십시오.

**로그인을 라이브러리가 처리합니다.** 쿠키를 직접 구해 넣지 않아도, 공식 OAuth로 로그인하고 토큰을 자동으로 갱신할 수 있습니다. 쿠키 인증도 그대로 지원하므로, 비공식 기능이 필요한 부분에서는 계속 쓰실 수 있습니다. 자세한 내용은 [인증](../concepts/authentication.md)과 [OAuth 로그인](../guides/oauth-login.md)에 있습니다.

## 옮기는 순서

처음에는 인증 방식을 정하시는 것을 권장합니다. 공개 정보만 조회하셨다면 익명 클라이언트로 충분하고, 내 채널을 다루셨다면 OAuth로 바꾸는 편이 안정적입니다. 그다음 조회 코드를 서비스 호출로 옮기고, 마지막으로 채팅 코드를 `ChatSocket`의 이벤트 수집으로 바꾸시면 됩니다. 옮기는 도중에 필요한 기능이 아직 없다면 [이슈](https://github.com/mrjimin/chzzk4k/issues)로 알려 주십시오.

:::note 현재 지원하지 않는 기능이 있을 수 있습니다
chzzk4k는 아직 개발 초기 단계이므로 chzzk4j가 제공하던 기능 중 일부는 아직 옮겨지지 않았을 수 있습니다. 필요한 기능이 있는지는 [API 레퍼런스](https://mrjimin.github.io/chzzk4k/api/)에서 먼저 확인해 보시기 바랍니다.
:::
