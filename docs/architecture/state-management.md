---
id: state-management
title: 화면 상태: MVI 컨테이너
category: architecture
status: living
platforms: android
verified: 2026-12-02
related_spec: [docs/superpowers/specs/2026-11-13-pushlog-design.md]
related_adr: [ADR-0004, ADR-0005]
related_architecture: [data-flow, navigation-flow, adding-feature]
related_code: [MutableMviContainer, MviContainer, collectSideEffect, collectAsStateWithLifecycle, SampleViewModel, SampleRoute, SampleScreen, MviRulesTest]
tags: [architecture, mvi]
---

# 화면 상태: MVI 컨테이너

> BaseViewModel 대신 컨테이너를 조합하는 이유는 [ADR-0005](../adr/0005-mvi-container-composition.md)가 다룬다. 이 문서는 화면을 만들 때 지킬 규칙을 적는다.

화면 하나는 `UiState`, `UiIntent`, `UiSideEffect`(`core.ui.mvi`)로 표현한다. BaseViewModel은 없다. ViewModel이 컨테이너를 가지고(조합), 화면에는 읽기 전용 뷰만 연다(`StateFlow`/`MutableStateFlow`와 같은 방식).

## 파일 구성

```kotlin
// <Name>UiState.kt
data class <Name>UiState(...) : UiState

// <Name>Intent.kt
sealed interface <Name>Intent : UiIntent { data object Refresh : <Name>Intent }

// <Name>SideEffect.kt
sealed interface <Name>SideEffect : UiSideEffect { data class ShowError(val error: <Name>Error) : <Name>SideEffect }

// <Name>Error.kt
sealed interface <Name>Error { data object Network : <Name>Error }

// <Name>ViewModel.kt
private val _container = MutableMviContainer<<Name>UiState, <Name>SideEffect>(viewModelScope, <Name>UiState())
val container: MviContainer<<Name>UiState, <Name>SideEffect> = _container
fun onIntent(intent: <Name>Intent) { when (intent) { ... } }

// <Name>Route.kt
val state by viewModel.container.collectAsStateWithLifecycle()
viewModel.container.collectSideEffect { effect -> ... }
<Name>Screen(state = state, onIntent = viewModel::onIntent)
```

- 최상위 타입 하나에 파일 하나다. State, Intent, SideEffect, Error를 한 파일에 모으지 않는다(`FileStructureRulesTest`, [module-structure.md](module-structure.md)).
- ViewModel의 `MutableMviContainer` 프로퍼티는 `private`이다(`MviRulesTest`). 밖에는 `val container: MviContainer<...>`만 연다.

## Route와 Screen

| | Route(`*Route`) | Screen(`*Screen`) |
|---|---|---|
| 받는 것 | `hiltViewModel()` | `state`, `onIntent`(그리고 `SnackbarHostState` 같은 UI 상태 홀더) |
| 하는 일 | state 수집, side effect 수집, 문구 고르기 | 그리기만 한다. stateless |
| 테스트 | 하지 않는다(Hilt가 필요) | `@PushlogPreview`, 스크린샷 테스트 |

- 사용자 동작은 `onIntent(<Name>Intent)` 하나로 받는다. 동작마다 람다를 따로 열지 않는다.
- 화면 이동은 Route가 entry 함수에서 받은 람다로 한다. back stack을 직접 만지지 않는다([navigation-flow.md](navigation-flow.md)).

## 컨테이너 API

| 함수 | 쓰는 때 | 규칙 |
|---|---|---|
| `updateState { copy(...) }` | 상태 변경 | 상태는 이것으로만 바꾼다. 원자적이고 어느 스레드에서나 안전하다 |
| `postSideEffect(effect)` | 한 번만 처리할 일(스낵바, 화면 이동) | 버퍼가 차면 `false`를 돌려주고 버린다 |
| `launch(key, onError) { }` | 사용자 동작이 시작한 작업 | 같은 `key`가 실행 중이면 무시한다(연타 방지). back stack에 있는 동안 계속 돈다 |
| `launchWhileSubscribed(source) { }` | UseCase의 `Flow` 관찰 | 화면이 보이는 동안(state 수집자가 있는 동안)만 수집한다. 수집자가 떠나도 `stopTimeout`(기본 5초) 동안은 유지해 회전이나 짧은 전환에서 다시 시작하지 않는다 |

- 화면에 계속 보여야 하는 것은 state에 둔다. effect로 보내면 회전 뒤 사라진다.
- `sideEffect`는 `Channel`이다. 수집자가 없을 때 보낸 effect는 버퍼에서 기다리고, 처리한 effect는 다시 오지 않는다. 대신 수집자가 둘이면 effect가 나뉘므로 Route 한 곳에서만 `collectSideEffect`로 수집한다.
- `launch`의 `onError`는 블록에서 예상 못 한 예외가 날 때만 불린다. UseCase의 `Result.failure`는 값이므로 블록 안에서 `onFailure`로 처리한다([data-flow.md](data-flow.md)).
- `launchWhileSubscribed`의 `source` 안에서 `state`를 수집하지 않는다. 자기 자신이 수집자로 세어져 영영 닫히지 않는다.
- 관찰에 `stateIn(WhileSubscribed)`를 쓰지 않는다. 컨테이너의 state 하나로 화면 상태를 모은다.

## 테스트

- `viewModel.container.state.value`와 `viewModel.container.sideEffect.test { }`(Turbine)로 확인한다(`SampleViewModelTest`).
- 데이터 관찰은 state 수집자가 있어야 시작하므로 테스트에서도 state를 수집한다.
- UseCase는 mock하지 않는다. `domain/src/testFixtures`의 가짜 Repository(`FakeSampleRepository`)를 실제 UseCase에 넣는다.

## 정하지 않은 것

글자 입력 상태(`TextFieldState`)를 Route가 들지 ViewModel이 들지는 첫 입력 화면에서 정한다([open-questions](../synthesis/open-questions.md)).
