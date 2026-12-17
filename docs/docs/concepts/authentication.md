---
title: 인증
sidebar_position: 2
description: API 키, OAuth 토큰, 네이버 쿠키의 차이와 사용 방법을 설명합니다.
---

# 인증

chzzk4k에서 인증 정보는 `Chzzk { }` 설정 블록에서 지정합니다. 지정할 수 있는 수단은 세 가지이며, 서로 겹쳐서 함께 사용할 수도 있습니다.

```kotlin
val chzzk = Chzzk {
    apiKey(clientId = "클라이언트 ID", clientSecret = "클라이언트 시크릿")
    oauth(accessToken = "액세스 토큰", refreshToken = "리프레시 토큰")
    cookies(nidAut = "NID_AUT 값", nidSes = "NID_SES 값")
}
```

## 세 가지 수단

**API 키**는 치지직 개발자 센터에서 발급받는 클라이언트 ID와 시크릿입니다. 방송 목록, 카테고리 검색, 채널 일괄 조회처럼 공식 OpenAPI를 사용하는 기능에 필요하며, OAuth 로그인을 진행하거나 토큰을 갱신할 때도 필요합니다.

**OAuth 토큰**은 사용자가 로그인에 동의한 뒤 발급되는 액세스 토큰과 리프레시 토큰입니다. 내 채널의 팔로워 조회, 방송 설정 변경, 공식 채팅 전송, 세션 구독처럼 사용자 본인의 권한이 필요한 기능에 사용합니다. 리프레시 토큰은 생략할 수 있지만, 그러면 자동 갱신이 되지 않습니다.

**네이버 쿠키**는 로그인한 브라우저의 `NID_AUT`, `NID_SES` 값입니다. 공식 API가 제공하지 않는 기능, 예를 들어 내가 팔로우한 채널 목록이나 추천 채널을 조회할 때 사용합니다. 비공식 방식이므로 서비스 쪽 변경에 영향을 받기 쉽습니다.

## 토큰은 자동으로 갱신됩니다

리프레시 토큰과 API 키가 모두 지정되어 있으면, 액세스 토큰이 만료되었을 때 라이브러리가 새 토큰을 받아 요청을 이어서 처리합니다. 다만 토큰이 바뀐다는 점은 기억해 두셔야 합니다. 앱을 종료했다가 다시 실행할 때 쓸 토큰은 `chzzk.oauthTokens`에서 읽어 저장하십시오.

```kotlin
val tokens = chzzk.oauthTokens
if (tokens != null) {
    save(tokens.accessToken, tokens.refreshToken) // 저장 방식은 직접 정하십시오.
}
```

라이브러리는 토큰을 파일이나 저장소에 쓰지 않습니다. 어디에 어떻게 보관할지는 사용하는 애플리케이션이 정합니다.

## 인증 정보를 다루는 데이터 클래스

설정 메서드는 내부적으로 다음 데이터 클래스에 값을 담습니다. 세 클래스 모두 `toString()`이 비밀 값을 가려서 출력하므로, 실수로 로그에 찍더라도 값이 그대로 노출되지는 않습니다.

| 클래스 | 필드 |
|---|---|
| `ApiKey` | `clientId`, `clientSecret` |
| `NaverCookies` | `nidAut`, `nidSes` |
| `OAuthTokens` | `accessToken`, `refreshToken`(생략 가능), `expiresIn`(초 단위, 생략 가능) |

## 어떤 기능에 무엇이 필요한가

기능마다 요구하는 인증 수단이 다릅니다. 필요한 인증이 없는 상태로 호출하면 `NotLoggedIn` 또는 `UnsupportedAuth` 예외가 발생합니다. 전체 목록은 [기능별 인증 요구사항](../reference/service-overview.md)에 있습니다.

:::warning 비밀 값을 코드에 넣지 마십시오
클라이언트 시크릿과 토큰은 소스 코드나 저장소에 직접 적지 마시고 환경 변수나 별도의 비밀 저장소에서 읽어 오시기를 권장합니다. 저장소의 예제도 환경 변수를 사용합니다.
:::
