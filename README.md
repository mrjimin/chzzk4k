# chzzk4k

[치지직(CHZZK)](https://chzzk.naver.com) 비공식 Kotlin 라이브러리예요.
[R2turnTrue/chzzk4j](https://github.com/R2turnTrue/chzzk4j)(Java, MIT)를 코루틴 기반 구조로 새로 설계

> 개발 초기 단계입니다.아직 실제 치지직 서버로 검증하지 않았어요.

```kotlin
val chzzk = Chzzk {
    apiKey("clientId", "clientSecret") // 공식 OpenAPI 키 (선택)
    oauth("accessToken", "refreshToken") // 또는 cookies("NID_AUT", "NID_SES")
}

val channel = chzzk.channels.get(channelId) // suspend
val live = chzzk.lives.status(channelId)

val chat = chzzk.chatSocket(channelId)
launch {
    chat.events.collect { event -> // hot SharedFlow
        when (event) {
            is ChatEvent.Message -> println("${event.message.profile?.nickname}: ${event.message.content}")
            is ChatEvent.Donation -> println("후원 ${event.amount}원")
            is ChatEvent.Closed -> println("끊김 (재연결=${event.willReconnect})")
            else -> Unit
        }
    }
}
chat.connect()
```

## 설치

```kotlin
dependencies {
    implementation("io.github.mrjimin:chzzk4k-core:0.1.0-SNAPSHOT")
    implementation("io.github.mrjimin:chzzk4k-chat:0.1.0-SNAPSHOT")    // 채팅 WebSocket
    implementation("io.github.mrjimin:chzzk4k-session:0.1.0-SNAPSHOT") // 공식 세션 소켓
    implementation("io.github.mrjimin:chzzk4k-async:0.1.0-SNAPSHOT")   // Java용
}
```

## 로그인 (치지직 공식 OAuth)

개발자 센터에서 클라이언트를 만들고 **Redirect URL을 `http://localhost:8080/oauth_callback`** 으로 등록해 두세요.

```kotlin
val chzzk = Chzzk { apiKey("clientId", "clientSecret") }

val tokens = chzzk.oauth.login() // 출력되는 주소를 브라우저로 열어 승인하면 끝
// tokens를 저장해 두면 다음부터는 로그인 없이:
// Chzzk { apiKey(id, secret); oauth(tokens.accessToken, tokens.refreshToken) }

val me = chzzk.users.me()
chzzk.oauth.logout() // 토큰 폐기
```

- `login()`은 loopback(127.0.0.1)에만 임시 서버를 열고, `state`를 검증한 뒤 `code`를 토큰으로 교환해요.
- 토큰이 만료되면(401) 리프레시 토큰으로 자동 갱신하고 재시도해요.
- 서버 앱처럼 콜백을 직접 받는다면 `oauth.authorizeUrl(redirectUri, state)`로 주소를 만들고, 받은 `code`/`state`를 `oauth.exchangeCode(code, state)`에 넘기세요.
- 포트나 주소가 다르면 `login(redirectUri = "http://localhost:9000/callback")`처럼 넘기고, 개발자 센터에도 같은 주소를 등록하세요.
- 안내를 직접 처리하려면 `login { url -> openBrowser(url) }`처럼 콜백을 넘기세요.

## 모듈

| 모듈 | 내용 |
| --- | --- |
| `core` | `Chzzk` 진입점, 서비스(`channels` / `lives` / `categories` / `chats` / `restrictions` / `sessions` / `users` / `oauth`)와 모델, sealed `ChzzkException` |
| `chat` | 비공식 채팅 WebSocket `ChatSocket`, `Flow` 기반 `ChatEvent`, 최근 채팅 요청 |
| `session` | 공식 세션 소켓 `SessionSocket`(Socket.IO v2), `Flow` 기반 `SessionEvent` |
| `async` | Java용 `CompletableFuture` 브릿지 (`ChzzkAsync`) |
| `example` | 바로 실행해 볼 수 있는 사용 예제 |

## 패키지

기능마다 서비스와 모델을 한 패키지에 모았어요. 모두 `io.github.mrjimin.chzzk4k` 아래예요.

| 패키지 | 내용 |
| --- | --- |
| (루트) | `Chzzk`, `ChzzkConfig`, `ChzzkException`, `Page`, `CursorPage` |
| `auth` | `OAuthService`, `TokenType`, `ApiKey`, `OAuthTokens`, `NaverCookies`, `Credentials` |
| `channel` | `ChannelService`, `Channel`, `ChannelSummary`, `ChatRules`, `EmojiPack`, `Follower`, `Subscriber`, `ChannelManager` |
| `live` | `LiveService`, `LiveStatus`, `LiveDetail`, `LiveSummary`, `LiveSetting` |
| `category` | `CategoryService`, `Category`, `CategoryType` |
| `chat` | `ChatService`(공식 채팅 API), `ChatSettings` |
| `chat.socket` | `ChatSocket`, `ChatEvent`, `ChatMessage` (`chat` 모듈) |
| `restriction` | `RestrictionService`, `RestrictedChannel` |
| `session` | `SessionService`(공식 세션 HTTP API), `SessionType`, `SessionEventType`, `SessionInfo` |
| `session.socket` | `SessionSocket`, `SessionEvent`, `SessionChat`, `SessionDonation` (`session` 모듈) |
| `user` | `UserService`, `User` |
| `async` | `ChzzkAsync`, `AsyncChannelService` 등 (`async` 모듈) |
| `internal` | `ChzzkHttp`, JSON 헬퍼 등. `@InternalChzzkApi`라서 opt-in 없이는 못 써요 |

## 기능

| 서비스 | 기능 | 인증 |
| --- | --- | --- |
| `channels` | `get`, `getAll`, `chatRules`, `emojiPack` | 없음 |
| | `getViaOpenApi` | API 키 |
| | `followers`, `subscribers`, `managers` | OAuth |
| | `followings`, `followingStatus`, `recommendations` | 쿠키 |
| `lives` | `status`, `detail`, `chatChannelId` | 없음 |
| | `list` | API 키 |
| | `setting`, `updateSetting`, `streamKey` | OAuth |
| `categories` | `search` | API 키 |
| `chats` | `send`, `postNotice`, `pinNotice`, `settings`, `updateSettings`, `blind` | OAuth |
| `restrictions` | `list`, `add`, `remove`, `addTemporary`, `removeTemporary` | OAuth |
| `sessions` | `createUrl`, `list`, `subscribe`, `unsubscribe` | OAuth 또는 API 키 |

OAuth 기능은 개발자 센터에서 해당 API Scope를 켜야 해요.

## 세션 (공식 이벤트 수신)

```kotlin
val session = chzzk.sessionSocket() // SessionType.USER
launch { session.events.collect { println(it) } }
session.subscribe(SessionEventType.CHAT) // 재연결해도 다시 구독돼요
session.subscribe(SessionEventType.DONATION)
session.connect()
```

연결이 끊기면 세션 주소를 새로 받아 다시 연결하고, 구독도 다시 적용해요.

## Java

```java
try (ChzzkAsync chzzk = ChzzkAsync.builder().apiKey(id, secret).oauth(token).build()) {
    Channel channel = chzzk.getChannels().get(channelId).join();
}
```

예제는 환경 변수에서 인증 정보를 읽어요.

| 환경 변수 | 용도 |
| --- | --- |
| `CHZZK_CLIENT_ID`, `CHZZK_CLIENT_SECRET` | 공식 OpenAPI 키. 로그인과 토큰 자동 갱신에 필요해요. |
| `CHZZK_ACCESS_TOKEN`, `CHZZK_REFRESH_TOKEN` | `runLogin`으로 받은 토큰. 설정하면 다른 예제도 로그인한 상태로 동작해요. |

로그인한 상태로 `runChat`을 실행하면 입력한 줄이 실제 방송 채팅으로 전송돼요.

## chzzk4j와 달라진 점

- `ChzzkClient` 하나에 몰려 있던 40여 개 API를 도메인별 서비스로 나눴어요.
- `CompletableFuture` + checked 예외 감싸기 대신 `suspend` 함수와 sealed `ChzzkException`을 써요.
- 인증 상태 불리언 3개(`isLoggedIn`/`isOauthOnly`/`isLegacyOnly`)를 `Credentials`와 `require*` 검사로 바꿨어요. 지금 상태는 `chzzk.isAnonymous`, `chzzk.oauthTokens`로 볼 수 있어요.
- 채팅/세션이 따로 갖던 이벤트 버스를 `Flow`로 통일했어요.
- `selenium-java`를 뺐어요. 로그인은 공식 OAuth로 통일했어요.
- 세션은 `socket.io-client` 없이 Ktor WebSocket으로 직접 구현했어요.

## 빌드

```
./gradlew build
```

배포는 `com.vanniktech.maven.publish`로 해요.

```
./gradlew publishToMavenLocal              # ~/.m2에 설치
./gradlew publishAndReleaseToMavenCentral  # Maven Central에 올리고 바로 공개
```

Maven Central에 올리려면 `~/.gradle/gradle.properties`에 `mavenCentralUsername`, `mavenCentralPassword`(Central Portal 토큰)와
`signingInMemoryKey`, `signingInMemoryKeyId`, `signingInMemoryKeyPassword`(GPG 서명 키)가 있어야 해요.

JDK 25 이상이 필요해요.

## 라이선스

chzzk4k는 MIT 라이선스예요([LICENSE](LICENSE)). 원본 chzzk4j(R2turnTrue, MIT)의 저작권 고지는 [LICENSE-chzzk4j](LICENSE-chzzk4j)에 그대로 유지했어요.
