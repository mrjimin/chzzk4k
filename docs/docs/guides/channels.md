---
title: 채널 조회
sidebar_position: 1
description: 채널 정보, 채팅 규칙, 이모지, 팔로워와 구독자를 조회하는 방법입니다.
---

# 채널 조회

채널과 관련된 기능은 `chzzk.channels`에 모여 있습니다. 공개 정보는 인증 없이 조회할 수 있고, 내 채널에 대한 정보는 OAuth가 필요합니다.

## 채널 정보 가져오기

`get`은 채널 하나를, `getAll`은 여러 채널을 동시에 가져옵니다. 존재하지 않는 채널이 있으면 `NotFound`가 발생합니다.

```kotlin
val channel = chzzk.channels.get("채널 ID")
println(channel.channelName)
println(channel.followerCount)
println(channel.isLive)

val channels = chzzk.channels.getAll(listOf("채널 ID 1", "채널 ID 2"))
```

`Channel`에는 `channelId`, `channelName`, `channelImageUrl`, `verifiedMark`, `channelDescription`, `followerCount`, `isLive`가 담겨 있습니다.

공식 OpenAPI로 한 번에 최대 20개까지 조회하는 `getViaOpenApi`도 있습니다. API 키가 필요하고, 존재하지 않는 채널은 오류 없이 결과에서 빠집니다.

```kotlin
val found = chzzk.channels.getViaOpenApi(listOf("채널 ID 1", "채널 ID 2"))
```

## 채팅 규칙과 이모지

```kotlin
val rules = chzzk.channels.chatRules("채널 ID")
println(rules.rule)

val emojis = chzzk.channels.emojiPack("채널 ID") // 구독 이모지가 없으면 null
```

`chatRules`는 채널이나 규칙이 없으면 `NotFound`를 던지고, `emojiPack`은 구독 이모지 팩이 없을 때 오류 대신 `null`을 돌려줍니다.

## 내 채널의 팔로워, 구독자, 매니저

다음 세 호출은 로그인한 사용자 본인의 채널을 대상으로 하며, OAuth 토큰과 해당 조회 권한이 필요합니다. 팔로워와 구독자는 `Page`로 돌려주므로 [페이지 조회](../concepts/pagination.md) 방식으로 끝까지 가져오실 수 있습니다.

```kotlin
val followers = chzzk.channels.followers(page = 0, size = 50)
val subscribers = chzzk.channels.subscribers(page = 0, size = 50)
val managers = chzzk.channels.managers()
```

## 네이버 쿠키가 필요한 조회

내가 팔로우한 채널과 추천 채널은 공식 API에 없어서 쿠키 로그인으로 제공됩니다.

```kotlin
val followings = chzzk.channels.followings()
val info = chzzk.channels.followingStatus("채널 ID") // 팔로우 정보가 없으면 null
val recommended = chzzk.channels.recommendations()
```

`ChannelSummary`에는 채널의 기본 정보와 함께, 내가 팔로우 중인지와 알림 설정 여부를 담은 `personalData`가 들어 있습니다.
