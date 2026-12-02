---
id: navigation-flow
title: 화면 이동: Navigation 3 키·entry·back stack
category: architecture
status: living
platforms: android
verified: 2026-12-02
related_spec: [docs/superpowers/specs/2026-11-13-pushlog-design.md]
related_adr: [ADR-0006]
related_architecture: [module-structure, adding-feature, design-system-preview]
related_code: [PushlogNavHost, SampleKey, sampleEntry, MainActivity, previewEntryProvider, PreviewHomeKey]
tags: [architecture, navigation]
---

# 화면 이동: Navigation 3 키·entry·back stack

> 왜 Navigation 3인지는 [ADR-0006](../adr/0006-navigation3.md)이 다룬다. 이 문서는 지금 코드가 화면을 어떻게 잇는지 적는다.

## 조각과 위치

| 조각 | 위치 | 하는 일 |
|---|---|---|
| 화면 키 | `core:navigation`(`SampleKey`) | `@Serializable` `NavKey`. feature끼리 서로를 모르므로 이동 대상은 키로만 가리킨다 |
| entry 등록 함수 | `feature:<name>`의 `navigation/<Name>Navigation.kt`(`sampleEntry`) | `EntryProviderScope<NavKey>` 확장 함수. 키에 Route를 붙인다 |
| 호스트 | `app`의 `navigation/PushlogNavHost.kt`(`PushlogNavHost`) | back stack을 갖고 `NavDisplay`와 `entryProvider { }`로 entry를 조립한다 |
| 진입점 | `app`의 `MainActivity` | `PushlogTheme { PushlogNavHost() }`. 호스트가 인자 없는 함수라 Activity는 화면 구성을 모른다 |

`core:navigation`은 `navigation3-runtime`, `navigation3-ui`, `lifecycle-viewmodel-navigation3`을 `api`로 노출한다(`core/navigation/build.gradle.kts`). feature와 app은 이 모듈 하나만 의존하면 같은 버전을 받는다.

## 키 규칙

- 키는 `@Serializable`이어야 한다. `rememberNavBackStack`이 프로세스 종료 뒤 back stack을 복원할 때 키를 직렬화한다.
- 인자가 없는 화면은 `data object`로 둔다(`SampleKey`). 키마다 파일 하나, 파일 이름은 키 이름이다.
- 인자가 있는 화면은 `data class`로 두고 인자도 직렬화 가능한 값만 넣는다. **Assumption**: 아직 인자 있는 키가 없어 코드로 확인한 규칙은 아니다.
- R8이 키 클래스 이름이나 serializer를 지우면 복원이 깨진다. `core:navigation`의 `consumer-rules.pro`가 `NavKey` 구현체의 이름, `INSTANCE`·`Companion`, `serializer(...)`를 keep한다. 키를 다른 모듈에 두면 그 모듈에도 같은 규칙이 필요하다.

## 호스트

`PushlogNavHost`가 하는 일은 셋이다.

- `rememberNavBackStack(<시작 키>)`로 back stack을 만든다. 시작 화면은 여기서 정한다.
- `onBack`에서 `backStack.removeLastOrNull()`로 맨 위 entry를 뺀다.
- entry decorator 두 개를 단다.
  - `rememberSaveableStateHolderNavEntryDecorator()`: entry마다 `rememberSaveable` 상태를 따로 저장한다.
  - `rememberViewModelStoreNavEntryDecorator()`: entry마다 `ViewModelStore`를 둔다. Route의 `hiltViewModel()`이 그 entry 범위로 만들어지고, entry가 back stack에서 빠지면 ViewModel도 정리된다.

back stack은 앱이 가진 리스트라 이동은 리스트 조작이다. 앞으로 가기는 `add(key)`, 뒤로 가기는 `removeLastOrNull()`이다.

## 화면 사이 이동

지금 앱(`app`)에는 화면이 하나뿐이라 feature에서 다른 화면으로 가는 코드가 없다. `app-preview`가 쓰는 방식이 이 저장소의 기준이다.

- back stack은 호스트만 만진다. entry 함수는 이동을 람다로 받는다(`previewHomeEntry(onOpen)`, `colorPreviewEntry(onBack)`).
- feature는 back stack 객체를 받지 않는다. 받으면 feature가 이동 구현에 묶이고 테스트에서 가짜로 바꾸기 어렵다.

feature가 다음 화면의 키를 직접 넘길지, 의미 있는 이름의 람다(`onItemClick(id)`)만 열고 호스트가 키로 바꿀지는 아직 정하지 않았다([open-questions](../synthesis/open-questions.md)).

## app-preview의 이동

`app-preview`는 앱과 따로 자기 키와 호스트를 갖는다. 미리보기 앱은 `core:designsystem`, `core:ui`, `core:navigation`, `core:common`만 의존하므로 키도 `app-preview` 안(`navigation/PreviewHomeKey.kt`, `*PreviewKey.kt`)에 둔다.

- `PreviewApp`이 back stack을 갖는다. `onBack`은 entry가 둘 이상일 때만 뺀다. 빠지는 상세 화면이 전환 중에도 그려져 있어, 뒤로 버튼을 두 번 누르면 `finish()`까지 가는 것을 막는다.
- entry가 하나뿐이면 `NavDisplay`가 뒤로 처리를 끄므로 `BackHandler`로 Activity를 닫는다. 없으면 Android 12 이상에서 홈의 뒤로 가기가 앱을 백그라운드로만 보낸다.
- `previewEntryProvider(onOpen, onBack)`는 composable이 아니다. `PreviewEntryProviderTest`가 JVM에서 만들어 보고, 카탈로그에 있는데 등록하지 않은 키를 잡는다.
- 미리보기 화면을 추가하는 절차는 [design-system/preview.md](design-system/preview.md#미리보기-앱)에 있다.

## 새 화면 등록

절차는 [adding-feature.md](adding-feature.md)의 nav 등록 단계를 따른다. 요약하면 `core:navigation`에 키 → feature에 `<name>Entry()` → `PushlogNavHost`의 `entryProvider { }`에서 호출이다.
