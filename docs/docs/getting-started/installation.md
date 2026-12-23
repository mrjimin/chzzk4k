---
title: 설치
sidebar_position: 1
description: Gradle과 Maven으로 chzzk4k를 추가하는 방법과 모듈 구성을 설명합니다.
---

# 설치

chzzk4k는 JVM 전용 라이브러리이며 Maven Central에서 받을 수 있습니다. 최신 버전은 아래 배지에서 확인하실 수 있습니다.

![Maven Central](https://img.shields.io/maven-central/v/io.github.mrjimin/chzzk4k-core)

## 의존성 추가

필요한 기능에 맞는 모듈만 골라 추가하시면 됩니다. 조회와 인증만 사용하신다면 `core` 하나로 충분합니다.

```kotlin title="build.gradle.kts"
dependencies {
    implementation("io.github.mrjimin:chzzk4k-core:{version}")

    // 필요한 경우에만 추가합니다.
    implementation("io.github.mrjimin:chzzk4k-chat:{version}")
    implementation("io.github.mrjimin:chzzk4k-session:{version}")
    implementation("io.github.mrjimin:chzzk4k-async:{version}")
}
```

## 모듈 구성

| 모듈 | 역할 |
|---|---|
| `core` | 채널, 방송, 카테고리, 채팅 관리, 제한, 세션 관리, 사용자 조회와 OAuth 인증을 담당하는 기본 모듈입니다. |
| `chat` | 방송의 실시간 채팅에 연결하는 `ChatSocket`을 제공합니다. |
| `session` | 공식 세션 소켓에 연결해 채팅, 후원, 구독 이벤트를 받는 `SessionSocket`을 제공합니다. |
| `async` | `core`의 서비스를 `CompletableFuture`로 감싼 Java용 모듈입니다. |

`chat`, `session`, `async`는 모두 `core`를 기반으로 하므로, 어느 모듈을 추가하든 `core`는 함께 사용됩니다.

## 내부적으로 사용하는 라이브러리

HTTP 통신은 Ktor 클라이언트(CIO 엔진)를, JSON 처리는 kotlinx.serialization을 사용합니다. 이미 프로젝트에서 같은 라이브러리의 다른 버전을 쓰고 계신다면, 의존성 충돌이 없는지 한 번 확인해 주시기 바랍니다.
