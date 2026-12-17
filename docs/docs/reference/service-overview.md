---
title: 기능별 인증 요구사항
sidebar_position: 1
description: 서비스의 모든 호출과 각각 필요한 인증 수단을 한눈에 정리한 표입니다.
---

# 기능별 인증 요구사항

아래 표는 각 호출이 요구하는 인증 수단을 정리한 것입니다. 요구하는 인증이 없는 상태로 호출하면 `NotLoggedIn` 또는 `UnsupportedAuth`가 발생합니다. 정확한 시그니처와 인자 설명은 [KDoc](https://mrjimin.github.io/chzzk4k/api/)을 참고하십시오.

표에서 "필요 없음"은 익명 클라이언트로도 호출할 수 있다는 뜻이고, "OAuth"는 해당 조회나 변경 권한이 포함된 OAuth 토큰이 필요하다는 뜻입니다.

## channels

| 호출 | 인증 |
|---|---|
| `get`, `getAll` | 필요 없음 |
| `getViaOpenApi` | API 키 |
| `chatRules`, `emojiPack` | 필요 없음 |
| `followers`, `subscribers`, `managers` | OAuth |
| `followings`, `followingStatus`, `recommendations` | 네이버 쿠키 |

## lives

| 호출 | 인증 |
|---|---|
| `status`, `detail` | 필요 없음 |
| `chatChannelId` | 필요 없음 (연령 제한 방송은 쿠키 또는 OAuth) |
| `list` | API 키 |
| `setting`, `updateSetting`, `streamKey` | OAuth |

## categories

| 호출 | 인증 |
|---|---|
| `search` | API 키 |

## chats

| 호출 | 인증 |
|---|---|
| `send`, `postNotice`, `pinNotice`, `settings`, `updateSettings`, `blind` | OAuth |

## restrictions

| 호출 | 인증 |
|---|---|
| `list`, `add`, `remove`, `addTemporary`, `removeTemporary` | OAuth |

## sessions

| 호출 | 인증 |
|---|---|
| `createUrl`, `list` | `USER`는 OAuth, `CLIENT`는 API 키 |
| `subscribe`, `unsubscribe` | OAuth |

## users

| 호출 | 인증 |
|---|---|
| `me` | 로그인 필요. OAuth만 있으면 공식 API를, 쿠키가 있으면 비공식 엔드포인트를 사용합니다. |

## oauth

| 호출 | 인증 |
|---|---|
| `authorizeUrl`, `login`, `exchangeCode`, `refresh`, `revoke`, `logout` | API 키 |

## 소켓

| 기능 | 인증 |
|---|---|
| `chatSocket`으로 채팅 읽기 | 필요 없음 |
| `ChatSocket.send` | 로그인 필요 |
| `sessionSocket`의 `subscribe` | OAuth |
