---
title: 채널 관리
sidebar_position: 6
description: 공식 채팅 전송, 공지, 채팅 설정, 활동 제한, 카테고리 검색을 다룹니다.
---

# 채널 관리

내 채널을 운영하는 데 쓰는 기능입니다. 대부분 OAuth 로그인이 필요하며, 각 호출이 요구하는 권한은 개발자 센터에서 애플리케이션에 설정해 두어야 합니다.

## 공식 채팅 API

`chzzk.chats`는 소켓을 열지 않고 공식 API로 내 채널의 채팅을 다룹니다.

```kotlin
val messageId = chzzk.chats.send("안녕하세요!")

chzzk.chats.postNotice("오늘의 공지입니다.")
chzzk.chats.pinNotice(messageId)
```

`send`는 내가 보낸 메시지의 ID를 돌려줍니다. 메시지는 비어 있으면 안 되고 100자를 넘을 수 없으며, `postNotice`도 같은 규칙을 따릅니다. 이미 보낸 메시지를 공지로 고정하려면 `pinNotice`에 그 ID를 넘기십시오.

### 채팅 설정

```kotlin
val settings = chzzk.chats.settings()
chzzk.chats.updateSettings(settings)
```

`updateSettings`는 일부가 아니라 전체 설정을 교체합니다. 그래서 `settings()`로 현재 값을 먼저 가져온 뒤, 바꿀 항목만 고쳐서 넘기시는 것이 안전합니다. 팔로우 기간과 슬로우 모드 시간은 허용된 값 중에서만 고를 수 있고, 그렇지 않으면 요청을 보내기 전에 오류가 납니다.

### 메시지 숨기기

```kotlin
chzzk.chats.blind(
    chatChannelId = "채팅 채널 ID",
    messageTime = 1700000000000L,
    senderChannelId = "보낸 사람의 채널 ID",
)
```

채팅 채널, 메시지 시각, 보낸 사람으로 숨길 메시지를 지정합니다. 세션으로 받은 채팅이라면 [세션 소켓](session.md)의 확장 함수를 쓰시는 편이 더 간단합니다.

## 활동 제한

`chzzk.restrictions`는 내 채널에서 특정 채널의 활동을 제한하거나 풀어 줍니다.

```kotlin
val page = chzzk.restrictions.list(size = 30)

chzzk.restrictions.add("대상 채널 ID")
chzzk.restrictions.remove("대상 채널 ID")
```

특정 방송의 채팅에서만 일시적으로 제한할 수도 있습니다. 이때는 제한이 적용될 방송의 채팅 채널 ID가 함께 필요합니다.

```kotlin
chzzk.restrictions.addTemporary("대상 채널 ID", chatChannelId = "채팅 채널 ID")
chzzk.restrictions.removeTemporary("대상 채널 ID", chatChannelId = "채팅 채널 ID")
```

목록은 `CursorPage`이므로 `next`를 이어서 넘기면 다음 페이지를 받을 수 있습니다. 한 번에 1에서 30개까지 가져올 수 있습니다.

## 카테고리 검색

방송 설정에서 카테고리를 지정하려면 카테고리 ID가 필요하며, `categories.search`로 이름에서 찾을 수 있습니다. API 키가 필요합니다.

```kotlin
val results = chzzk.categories.search(query = "리그", size = 10)
```

검색어는 비어 있으면 안 되고, `size`는 1에서 50 사이입니다. 찾은 카테고리의 값을 `lives.updateSetting`에 넘겨 방송 카테고리를 바꾸실 수 있습니다.
