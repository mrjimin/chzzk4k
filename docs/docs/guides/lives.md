---
title: 방송 조회
sidebar_position: 2
description: 방송 상태, 상세 정보, 방송 목록과 내 방송 설정을 다루는 방법입니다.
---

# 방송 조회

방송과 관련된 기능은 `chzzk.lives`에 있습니다.

## 상태와 상세 정보

같은 채널의 방송 정보를 두 가지 수준으로 가져올 수 있습니다. `status`는 방송 여부를 반복해서 확인하는 용도에 맞춘 가벼운 호출이고, `detail`은 방송 번호와 시작·종료 시각, 썸네일, 채널 정보까지 포함한 상세 호출입니다. 둘 다 인증이 필요하지 않습니다.

```kotlin
val status = chzzk.lives.status("채널 ID")
println(status.status)                // 방송 상태
println(status.liveTitle)
println(status.concurrentUserCount)

val detail = chzzk.lives.detail("채널 ID")
println(detail.openDate)
println(detail.liveImageUrl("720"))   // {type} 자리에 해상도를 채워 줍니다.
```

방송 여부를 계속 확인하셔야 한다면 `status`를 일정한 간격으로 호출하시는 방식이 알맞습니다. 호출 간격은 서비스에 부담을 주지 않도록 넉넉하게 두시기 바랍니다.

```kotlin
while (true) {
    val live = chzzk.lives.status(channelId)
    println("${live.liveTitle}: ${live.concurrentUserCount}명")
    delay(30_000)
}
```

## 채팅 채널 ID

실시간 채팅에 연결하려면 채널 ID가 아니라 채팅 채널 ID가 필요합니다. 보통은 `chatSocket`이 알아서 조회하므로 직접 부르실 일이 많지 않습니다.

```kotlin
val chatChannelId = chzzk.lives.chatChannelId("채널 ID")
```

연령 제한이 걸린 방송은 쿠키나 OAuth로 로그인하지 않으면 `ChatUnavailable`이 발생합니다.

## 방송 목록

현재 방송 중인 채널을 시청자 수 순서로 가져옵니다. API 키가 필요하고, 한 번에 최대 20개까지 받을 수 있으며, `CursorPage`로 이어서 조회합니다.

```kotlin
val page = chzzk.lives.list(size = 20)
page.items.forEach { println("${it.channelName}: ${it.liveTitle}") }

val nextPage = chzzk.lives.list(size = 20, next = page.next)
```

각 항목은 `LiveSummary`이며 방송 번호, 제목, 썸네일, 시청자 수, 태그, 카테고리, 채널의 ID와 이름을 담고 있습니다.

## 내 방송 설정과 스트림 키

다음 호출은 로그인한 사용자 본인의 방송을 대상으로 하며 OAuth와 해당 권한이 필요합니다.

```kotlin
val setting = chzzk.lives.setting()
println(setting.defaultLiveTitle)

chzzk.lives.updateSetting(
    defaultLiveTitle = "새 방송 제목",
    tags = listOf("게임", "수다"),
)

val key = chzzk.lives.streamKey()
```

`updateSetting`은 일부 항목만 바꾸는 호출입니다. `null`로 둔 항목은 그대로 유지되고, `categoryId`나 `tags`에 빈 값을 넘기면 해당 항목이 지워집니다.

:::warning 스트림 키는 비밀입니다
스트림 키가 노출되면 다른 사람이 내 채널로 방송을 송출할 수 있습니다. 로그에 출력하거나 저장소에 올리지 않도록 주의하십시오.
:::
