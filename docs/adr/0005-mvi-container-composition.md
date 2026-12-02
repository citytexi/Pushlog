---
id: ADR-0005
title: MVI 컨테이너 조합 (BaseViewModel 없음)
status: accepted
date: 2026-11-13
deciders: Pushlog
supersedes:
superseded_by:
related_adr: [ADR-0004]
related_spec:
related_architecture: [state-management]
platforms: android
tags: [adr, mvi, viewmodel]
---

# ADR-0005: MVI 컨테이너 조합 (BaseViewModel 없음)

## 맥락
화면마다 상태 관리 방식이 다르면 리뷰와 테스트가 어렵다. 단방향 흐름(state, intent, side effect) 규약은 필요하지만, 흔한 방식인 `BaseViewModel<S, I, E>` 상속은 ViewModel이 다른 부모를 가질 수 없게 하고 베이스 클래스가 커질수록 모든 화면이 그 변경을 떠안는다.

## 결정
`core:ui`의 `MutableMviContainer`를 ViewModel이 **가지고**(조합), 화면에는 읽기 전용 `MviContainer`만 연다.

- 화면 타입은 `UiState`, `UiIntent`, `UiSideEffect`(`core.ui.mvi`)를 구현한다.
- ViewModel은 `private val _container = MutableMviContainer(...)`를 두고 `val container: MviContainer`로 노출한다. `MutableStateFlow`/`StateFlow` 노출과 같은 방식이다. `_container`가 `private`인지 Konsist가 검사한다.
- 상태 변경은 `updateState { copy(...) }`, 1회성 효과는 `postSideEffect`(버퍼 있는 `Channel`), 작업은 `launch(key = ...)`로 한다. 같은 key가 실행 중이면 무시해 연타를 막는다.
- 데이터 관찰은 `launchWhileSubscribed`로 한다. Route가 state를 수집하는 동안만 수집해 back stack에 있는 화면이 계속 일하지 않는다.
- 사용자 동작은 `onIntent(<Name>Intent)` 하나로 받고, `*Screen`은 `state`와 `onIntent`만 받는 stateless composable이다.
- 외부 MVI 라이브러리 없이 coroutines만 쓴다. 컨테이너는 순수 Kotlin이라 JVM 테스트로 검증한다.

## 대안
- **`BaseViewModel` 상속** — 선언이 짧다. 그러나 상속 한 자리를 차지하고, 공통 기능이 베이스에 계속 쌓이며, 베이스 변경이 모든 화면에 퍼진다.
  **→ 기각:** 같은 규약을 조합으로 얻을 수 있다.
- **외부 MVI 라이브러리(Orbit 등)** — 기능이 많다. 그러나 필요한 것은 state/effect/launch 정도이고, 의존과 학습 비용이 늘어난다.
  **→ 기각:** 요구가 작아 자체 컨테이너로 충분하다.
- **규약 없이 `StateFlow`만** — 자유롭다. 그러나 effect 처리, 연타 방지, 관찰 범위가 화면마다 달라진다.
  **→ 기각:** 일관성을 잃는다.

## 영향

**긍정**

- 모든 화면이 같은 모양이라 리뷰와 복사가 쉽다.
- 연타 방지와 화면 가시 범위 관찰을 화면마다 다시 구현하지 않는다.
- 테스트는 `container.state.value`와 `container.sideEffect.test { }`(Turbine)로 한다.

**트레이드오프**

- 간단한 화면도 State, Intent, SideEffect, Error 타입 파일을 따로 만든다(파일당 최상위 타입 하나 규칙, ADR-0001).
- side effect는 채널이라 한 곳(Route)에서만 수집해야 한다.

**위험·방어**

- 계속 보여야 할 값을 effect로 보내는 실수: [state-management](../architecture/state-management.md)에 "계속 보여야 하는 것은 state"로 적는다.
- 변경 가능한 입력 상태(`TextFieldState`)를 불변 `UiState`에 둘 곳은 아직 미결이다([open-questions](../synthesis/open-questions.md)).
