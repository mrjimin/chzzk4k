---
title: 페이지 조회
sidebar_position: 4
description: Page와 CursorPage로 목록을 끝까지 조회하는 방법을 설명합니다.
---

# 페이지 조회

목록을 돌려주는 API는 두 가지 형태의 결과를 사용합니다. 페이지 번호로 이동하는 `Page`와, 다음 위치를 가리키는 값을 넘겨 가며 조회하는 `CursorPage`입니다.

## Page

`Page`에는 현재 페이지의 항목 `items`, 0부터 시작하는 `page`, 전체 개수 `totalCount`, 전체 페이지 수 `totalPages`가 담겨 있습니다. `hasNext`는 다음 페이지가 있을 때 `true`입니다. 팔로워, 구독자, 세션 목록이 이 형태입니다.

```kotlin
var page = 0
do {
    val result = chzzk.channels.followers(page = page, size = 50)
    println("${result.page + 1}/${result.totalPages} 페이지: ${result.items.size}명")
    page++
} while (result.hasNext)
```

## CursorPage

`CursorPage`에는 항목 `items`와 다음 조회에 쓰는 `next`가 담겨 있습니다. 더 이상 가져올 것이 없으면 `next`가 `null`이고, `hasNext`도 `false`가 됩니다. 방송 목록과 제한 목록이 이 형태입니다.

```kotlin
var next: String? = null
do {
    val page = chzzk.lives.list(size = 20, next = next)
    page.items.forEach { live ->
        println("${live.channelName}: ${live.liveTitle} (${live.concurrentUserCount}명)")
    }
    next = page.next
} while (page.hasNext)
```

## 크기 제한

한 번에 가져올 수 있는 개수는 API마다 정해져 있습니다. 범위를 벗어나면 요청을 보내기 전에 오류가 납니다.

| 호출 | `size` 범위 | 기본값 |
|---|---|---|
| `channels.followers`, `channels.subscribers` | 1에서 50 | 30 |
| `lives.list` | 1에서 20 | 20 |
| `restrictions.list` | 1에서 30 | 30 |
| `sessions.list` | 1에서 50 | 20 |
| `categories.search` | 1에서 50 | 20 |
