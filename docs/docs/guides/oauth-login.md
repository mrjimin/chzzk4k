---
title: OAuth 로그인
sidebar_position: 3
description: 치지직 공식 OAuth로 로그인하고 토큰을 저장하고 재사용하는 방법입니다.
---

# OAuth 로그인

내 채널을 다루는 기능을 쓰려면 사용자가 로그인에 동의해야 합니다. chzzk4k는 이 과정을 `chzzk.oauth.login()` 한 번으로 처리합니다.

## 준비

치지직 개발자 센터에서 애플리케이션을 등록하고 클라이언트 ID와 시크릿을 발급받으십시오. 이때 리다이렉트 URI도 함께 등록해야 합니다. 기본값은 `http://localhost:8080/oauth_callback`이며, 등록한 값과 코드에서 쓰는 값은 정확히 일치해야 합니다.

## 로그인하기

```kotlin
suspend fun main() {
    Chzzk {
        apiKey(clientId = "클라이언트 ID", clientSecret = "클라이언트 시크릿")
    }.use { chzzk ->
        val tokens = chzzk.oauth.login(
            onAuthorizeUrl = { url -> println("브라우저에서 다음 주소를 열어 주십시오:\n$url") },
        )

        println("로그인되었습니다.")
        println(chzzk.users.me())
    }
}
```

`login`이 호출되면 라이브러리는 내 컴퓨터에서만 접근할 수 있는 임시 HTTP 서버를 열고, 로그인 주소를 `onAuthorizeUrl`로 전달한 뒤 사용자가 동의하기를 기다립니다. 동의가 끝나면 받은 인증 코드를 토큰으로 교환하고 서버를 닫습니다. 얻은 토큰은 반환되는 동시에 클라이언트에도 저장되므로, 이후 같은 `chzzk`로 바로 인증이 필요한 기능을 호출하실 수 있습니다.

:::info 브라우저는 자동으로 열리지 않습니다
기본 동작은 로그인 주소를 출력하는 것뿐입니다. 브라우저를 직접 열고 싶으시다면 `onAuthorizeUrl`에서 열어 주시면 됩니다.

```kotlin
onAuthorizeUrl = { url -> java.awt.Desktop.getDesktop().browse(java.net.URI(url)) }
```
:::

## 옵션

| 매개변수 | 기본값 | 설명 |
|---|---|---|
| `redirectUri` | `http://localhost:8080/oauth_callback` | 개발자 센터에 등록한 값과 같아야 하며, 포트 번호가 반드시 포함되어야 합니다. |
| `state` | 무작위 값 | 요청과 응답을 연결하는 값입니다. 보통은 바꾸실 필요가 없습니다. |
| `timeout` | 5분 | 이 시간 안에 로그인이 끝나지 않으면 `ChzzkException.OAuth`가 발생합니다. |
| `successPage` | 기본 안내 페이지 | 로그인에 성공했을 때 브라우저에 보여 줄 HTML입니다. |
| `failurePage` | 기본 안내 페이지 | 로그인에 실패했을 때 브라우저에 보여 줄 HTML입니다. |
| `onAuthorizeUrl` | 주소를 출력 | 로그인 주소를 받아 처리하는 함수입니다. |

임시 서버는 루프백 주소에만 열리며, 돌아온 요청의 `state`가 처음 보낸 값과 다르면 403으로 응답하고 그 요청을 무시한 채 계속 기다립니다. 인증 서버가 오류를 알려 오면 로그인은 실패 처리됩니다.

## 토큰 저장하고 다시 쓰기

로그인할 때마다 브라우저를 여는 것은 번거로우므로, 한 번 받은 토큰을 저장해 두었다가 다음 실행에서 `oauth(...)`로 넘기시는 방식을 권장합니다.

```kotlin
// 로그인 직후, 또는 작업을 마친 뒤에 저장합니다.
val tokens = chzzk.oauthTokens
saveSomewhere(tokens?.accessToken, tokens?.refreshToken)

// 다음 실행에서는 저장해 둔 토큰으로 시작합니다.
val chzzk = Chzzk {
    apiKey(clientId, clientSecret)
    oauth(accessToken = savedAccessToken, refreshToken = savedRefreshToken)
}
```

API 키와 리프레시 토큰이 함께 있으면 액세스 토큰이 만료되었을 때 자동으로 갱신됩니다. 갱신 후에는 토큰이 바뀌므로 작업이 끝난 뒤의 `oauthTokens`를 다시 저장하십시오.

## 직접 제어하기

로컬 서버를 쓰지 않고 웹 서버나 다른 환경에서 직접 콜백을 받으신다면 단계를 나누어 사용하실 수 있습니다.

```kotlin
// 1. 로그인 주소를 만들어 사용자에게 보여 줍니다.
val url = chzzk.oauth.authorizeUrl(redirectUri = "https://example.com/callback", state = state)

// 2. 콜백으로 돌아온 code와 state로 토큰을 교환합니다.
val tokens = chzzk.oauth.exchangeCode(code = code, state = state)

// 3. 필요하면 즉시 갱신합니다.
chzzk.oauth.refresh()
```

`state`는 직접 만들어 보관해 두었다가, 콜백에서 돌아온 값과 같은지 반드시 확인하십시오.

## 로그아웃

`logout()`은 현재 액세스 토큰을 서버에서 폐기하고 클라이언트에 저장된 토큰을 지웁니다. 저장된 토큰이 없으면 아무 일도 하지 않습니다. 특정 토큰만 폐기하려면 `revoke(token, type)`을 사용하십시오.

```kotlin
chzzk.oauth.logout()
```

:::note 권한 범위
로그인 주소에는 권한 범위를 따로 담지 않습니다. 사용할 수 있는 기능은 개발자 센터에서 애플리케이션에 설정한 권한에 따라 정해집니다.
:::
