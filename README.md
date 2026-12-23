<p align="center">
  <img src="docs/static/img/logo-icon.svg" width="128" alt="chzzk4k">
</p>

<h1 align="center">chzzk4k</h1>

<p align="center">
  치지직(CHZZK)을 위한 비공식 Kotlin 라이브러리
</p>

<p align="center">
  <a href="https://central.sonatype.com/artifact/io.github.mrjimin/chzzk4k-core"><img src="https://img.shields.io/maven-central/v/io.github.mrjimin/chzzk4k-core?label=Maven%20Central&color=00E08E" alt="Maven Central"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-00E08E" alt="License"></a>
  <img src="https://img.shields.io/badge/Kotlin-2.5.0-1A1C1F?logo=kotlin&logoColor=white&color=00E08E" alt="Kotlin">
  <img src="https://img.shields.io/badge/JDK-25-1A1C1F?logo=openjdk&logoColor=white&color=00E08E" alt="JDK">
</p>

<br>

## 소개

chzzk4k는 치지직 API를 Kotlin에서 간편하게 사용할 수 있도록 만든 라이브러리입니다.

- **코루틴 기반** — 모든 API가 `suspend` 함수입니다.
- **실시간 이벤트** — 채팅과 세션 이벤트를 `Flow`로 받습니다.
- **공식 OpenAPI 지원** — OAuth 로그인과 토큰 자동 갱신을 지원합니다.
- **Java 지원** — `CompletableFuture` 기반 API를 함께 제공합니다.

> [!NOTE]
> 개발 초기 단계입니다. 0.x 버전에서는 API가 변경될 수 있습니다.

## 설치

```kotlin
dependencies {
    implementation("io.github.mrjimin:chzzk4k-core:{version}")
}
```

필요한 기능에 맞는 모듈을 추가합니다. `chat`, `session`, `async` 모듈은 `core`를 포함합니다.

| 모듈 | 설명 |
| --- | --- |
| `chzzk4k-core` | 채널·방송 조회, 공식 OpenAPI, OAuth |
| `chzzk4k-chat` | 실시간 채팅 수신과 전송 |
| `chzzk4k-session` | 공식 세션 이벤트 (채팅·후원·구독) |
| `chzzk4k-async` | Java용 `CompletableFuture` API |

## 사용법

### 시작하기

```kotlin
val chzzk = Chzzk {
    apiKey("clientId", "clientSecret") // 공식 OpenAPI 키
    oauth("accessToken", "refreshToken") // 로그인 토큰
}

val channel = chzzk.channels.get(channelId)
val live = chzzk.lives.status(channelId)

println("${channel.channelName}: ${if (live.isOnline) "방송 중" else "오프라인"}")
```

인증 정보는 모두 선택입니다. 아무것도 설정하지 않으면 익명으로 동작합니다.

### 실시간 채팅

```kotlin
val chat = chzzk.chatSocket(channelId)

launch {
    chat.events.collect { event ->
        when (event) {
            is ChatEvent.Message -> println("${event.message.profile?.nickname}: ${event.message.content}")
            is ChatEvent.Donation -> println("${event.amount}치즈 후원")
            else -> Unit
        }
    }
}

chat.connect()
```

연결이 끊기면 자동으로 다시 연결합니다.

### 공식 세션

```kotlin
val session = chzzk.sessionSocket()

launch {
    session.events.collect { event -> println(event) }
}

session.subscribe(SessionEventType.CHAT)
session.subscribe(SessionEventType.DONATION)
session.connect()
```

다시 연결되면 구독했던 이벤트도 자동으로 다시 구독합니다.

### 로그인

[치지직 개발자 센터](https://developers.chzzk.naver.com)에서 애플리케이션을 등록하고 Redirect URL을 `http://localhost:8080/oauth_callback`
으로 설정합니다.

```kotlin
val chzzk = Chzzk { apiKey("clientId", "clientSecret") }

val tokens = chzzk.oauth.login() // 브라우저에서 승인하면 토큰이 발급됩니다
val me = chzzk.users.me()
```

- 액세스 토큰이 만료되면 리프레시 토큰으로 자동 갱신합니다.
- 갱신된 토큰은 `chzzk.oauthTokens`에서 확인할 수 있습니다.
- 서버에서 콜백을 직접 처리할 때는 `oauth.authorizeUrl()` 과`oauth.exchangeCode()`를 사용합니다.

### Java

```java
try (ChzzkAsync chzzk = ChzzkAsync.builder().apiKey(id, secret).build()) {
    Channel channel = chzzk.getChannels().get(channelId).join();
}
```

## 기능

### 서비스

| 서비스 | 설명 |
| --- | --- |
| `chzzk.channels` | 채널 정보, 채팅 규칙, 이모티콘, 팔로워·구독자·관리자 |
| `chzzk.lives` | 방송 상태와 상세 정보, 라이브 목록, 방송 설정, 스트림 키 |
| `chzzk.categories` | 카테고리 검색 |
| `chzzk.chats` | 채팅 전송, 공지, 채팅 설정, 메시지 숨기기 |
| `chzzk.restrictions` | 활동 제한 조회·추가·해제 |
| `chzzk.sessions` | 세션 생성과 이벤트 구독 |
| `chzzk.users` | 로그인한 사용자 정보 |
| `chzzk.oauth` | OAuth 로그인, 토큰 갱신과 폐기 |

### 인증

| 방식 | 설정 | 사용 범위 |
| --- | --- | --- |
| 없음 | — | 채널·방송 조회, 채팅 읽기 |
| API 키 | `apiKey(clientId, clientSecret)` | 라이브 목록, 카테고리 검색, 토큰 발급 |
| OAuth | `oauth(accessToken, refreshToken)` | 내 채널 관리, 채팅 전송, 세션 이벤트 |
| 네이버 쿠키 | `cookies(nidAut, nidSes)` | 팔로잉 목록, 추천 채널 |

OAuth 기능을 사용하려면 개발자 센터에서 해당 API Scope를 활성화해야 합니다.

## 예제

`example` 모듈에서 바로 실행해 볼 수 있습니다.

```bash
./gradlew :example:runChannel --args="<채널 ID>"
./gradlew :example:runChat --args="<채널 ID>"
./gradlew :example:runLogin
```

인증이 필요한 예제는 환경 변수 `CHZZK_CLIENT_ID`, `CHZZK_CLIENT_SECRET`, `CHZZK_ACCESS_TOKEN`, `CHZZK_REFRESH_TOKEN`을 사용합니다.

## 라이선스

chzzk4k는 [MIT License](LICENSE)로 배포됩니다.

이 프로젝트는 [R2turnTrue/chzzk4j](https://github.com/R2turnTrue/chzzk4j)를 바탕으로 새로 설계되었으며, 원본의 저작권 고지는 [LICENSE-chzzk4j](LICENSE-chzzk4j)에 포함되어 있습니다.
