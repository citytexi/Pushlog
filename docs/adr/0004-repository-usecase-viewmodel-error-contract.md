---
id: ADR-0004
title: Repository → UseCase → ViewModel 흐름과 오류 규약
status: accepted
date: 2026-11-13
deciders: Pushlog
supersedes:
superseded_by:
related_adr: [ADR-0001, ADR-0005]
related_spec:
related_architecture: [data-flow, module-structure, state-management, data-layer]
platforms: android
tags: [adr, domain, error-handling]
---

# ADR-0004: Repository → UseCase → ViewModel 흐름과 오류 규약

## 맥락
실패를 어디서 무엇으로 표현할지 정하지 않으면 같은 실패가 어떤 곳에선 예외로, 어떤 곳에선 `Result`로, 어떤 곳에선 `null`로 나온다. 호출부는 셋을 모두 대비해야 한다. 특히 stdlib `runCatching`은 코루틴 취소(`CancellationException`)까지 실패로 바꿔, 화면을 떠난 뒤에도 에러 스낵바가 뜨거나 취소가 전파되지 않는 버그를 만든다.

## 결정
데이터는 항상 Repository → UseCase → ViewModel로 흐르고, 실패 표현은 계층마다 하나로 고정한다.

- **Repository**(`domain` 인터페이스, `data` 구현)는 실패하면 예외를 던진다. `Result`를 반환하지 않는다.
- **UseCase**의 `suspend operator fun invoke`는 반환 타입을 `Result<T>`로 명시하고 본문을 `runSuspendCatching { }`(`core:common`)으로 감싼다. Repository를 그대로 부르기만 해도 UseCase를 만든다.
- `runSuspendCatching`은 `CancellationException`을 다시 던진다. 블록에 suspend 호출이 없으면 stdlib `runCatching`을 쓴다.
- **ViewModel**은 UseCase만 주입받고 Repository를 주입하지 않는다. 결과는 `onSuccess`/`onFailure`로 처리하고, 화면에 보일 오류는 feature의 `<Name>Error`로 바꾼다.
- 관찰(`Flow`)을 돌려주는 UseCase는 `Result`로 감싸지 않는다.
- 위치와 이름 규칙(`*Repository`는 domain, `*RepositoryImpl`은 data, `*UseCase`는 `operator fun invoke` 보유, ViewModel은 Repository 주입 금지)은 Konsist가 검사한다.

계층별 규칙과 오류 경로의 현재 내용은 [data-flow](../architecture/data-flow.md)가 단일 출처다.

## 대안
- **Repository가 `Result`를 반환** — 실패가 타입에 드러난다. 그러나 Repository끼리 조합할 때마다 `Result`를 풀고 다시 싸야 하고, 내부 구현(DAO, DataStore)은 어차피 예외를 던진다.
  **→ 기각:** 조합은 예외로 하고 경계(UseCase) 한 곳에서만 값으로 바꾼다.
- **ViewModel이 Repository를 직접 호출** — 얇은 경우 코드가 준다. 그러나 오류 처리 위치가 화면마다 달라지고, 나중에 로직이 붙으면 ViewModel에 쌓인다.
  **→ 기각:** "그대로 부르는 UseCase"의 비용보다 규칙 하나로 고정하는 이득이 크다.
- **도메인 전용 sealed 결과 타입** — 오류 종류를 강하게 표현한다. 그러나 지금은 화면별 `<Name>Error` 매핑으로 충분하고, 전 계층에 새 타입을 퍼뜨리는 비용이 크다.
  **→ 기각:** 오류 종류가 늘어 공통 분류가 필요해지면 다시 검토한다.

## 영향

**긍정**

- 호출부는 계층만 보고 실패 형태를 안다.
- 취소가 실패로 바뀌지 않는다.
- ViewModel 테스트는 UseCase만 가짜로 바꾸면 된다.

**트레이드오프**

- Repository 한 줄 호출에도 UseCase 클래스가 생긴다.

**위험·방어**

- `runCatching`을 suspend 블록에 쓰는 실수: 리뷰 항목과 `runSuspendCatching` KDoc으로 안내한다.
- 예외 메시지에 알림 원문이 실리는 문제: ADR-0009의 금지 규칙을 따른다.
