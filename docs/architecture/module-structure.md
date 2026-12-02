---
id: module-structure
title: 모듈 구성·의존 규칙·네이밍
category: architecture
status: living
platforms: android
verified: 2026-12-02
related_spec: [docs/superpowers/specs/2026-11-13-pushlog-design.md]
related_adr: [ADR-0001, ADR-0004]
related_architecture: [data-flow, dependency-injection, navigation-flow, data-layer, state-management]
related_code: [ModuleRules, ModuleRulesEnforcement, ModuleRulesTest, LayerImportRulesTest, NamingRulesTest, FileStructureRulesTest]
tags: [architecture, modules]
---

# 모듈 구성·의존 규칙·네이밍

> 왜 계층을 모듈로 나누고 빌드에서 막는지는 [ADR-0001](../adr/0001-layered-multi-module-enforced-by-build.md)이 다룬다. 모듈 표와 허용 의존 표는 이 문서가 단일 출처다.

## 모듈 구성

| 모듈 | 종류 | 역할 |
|---|---|---|
| `:app` | Android | `MainActivity`, Hilt Application, 앱 전체 nav 조립(`PushlogNavHost`) |
| `:feature:sample` | Android | 예시 화면. Route, Screen, ViewModel, UiState/Intent/SideEffect. 새 feature의 복사 원본. 제거 예정([ADR-0009](../adr/0009-on-device-privacy-boundary.md)) |
| `:domain` | JVM | 모델, `*Repository` 인터페이스, `*UseCase`. Android 의존 금지 |
| `:data` | Android | `*RepositoryImpl`, Hilt 바인딩(`DataModule`) |
| `:core:designsystem` | Android | 테마, 공용 컴포넌트(로딩 표시 포함). core:ui에 의존 |
| `:core:ui` | Android | 화면에 그려지지 않는 UI 기반: MVI 컨테이너(`core.ui.mvi`), 미리보기 어노테이션(`PushlogPreview`). designsystem·material3에 의존하지 않음 |
| `:core:navigation` | Android | 화면 키(`NavKey`) 정의. Navigation 3 라이브러리를 `api`로 노출([navigation-flow.md](navigation-flow.md)) |
| `:core:network` | Android | Retrofit, OkHttp, `SampleApi`, `BuildConfig.BASE_URL`. 스타터 잔재로 제거 예정([ADR-0009](../adr/0009-on-device-privacy-boundary.md)) |
| `:core:database` | Android | Room. 스키마 변경 절차는 [data-layer/database.md](data-layer/database.md) |
| `:core:datastore` | Android | DataStore 설정, `SecureStore`([data-layer/datastore.md](data-layer/datastore.md)) |
| `:core:common` | JVM | 공용 타입과 함수(`runSuspendCatching`, `HttpStatusException` 등), dispatcher qualifier와 Hilt 바인딩(`DispatcherModule`, JVM용 `hilt-core`) |
| `:core:testing:jvm` | JVM | JVM 테스트 도구 |
| `:core:testing:android` | Android | 계측/Robolectric 테스트 도구 |
| `:app-preview` | Android | 디버그 전용 디자인 시스템 미리보기 앱(release 변형 없음). 사용법은 [design-system/preview.md](design-system/preview.md#미리보기-앱) |
| `:konsist` | JVM | 아키텍처 규칙 테스트(소스 경로만 읽음) |

JVM 모듈은 `domain`, `core:common`, `core:testing:jvm`, `konsist`이고 나머지는 Android다.

## 의존 규칙

Gradle `build-logic`의 `ModuleRules`가 모든 모듈의 프로젝트 의존을 검사하고 어기면 빌드가 실패한다. `implementation`/`api`뿐 아니라 직접 만든 구성과 `extendsFrom`으로 이어진 구성, `afterEvaluate`에서 추가한 의존도 검사한다. test 구성(`test`, `androidTest`, `testFixtures` 등 이름에 `test`/`Test` 단어가 있는 구성)은 검사하지 않는다. 대신 test 구성이 아닌 곳에서 `testFixtures(project(...))`를 요청하면(`implementation(testFixtures(project(":domain")))` 등) 모듈 표와 관계없이 실패한다.

| 모듈 | 의존해도 되는 모듈 |
|---|---|
| `feature:*` | `domain`, `core:designsystem`, `core:ui`, `core:navigation`, `core:common` |
| `domain` | `core:common` |
| `data` | `domain`, `core:network`, `core:database`, `core:datastore`, `core:common` |
| `core:designsystem`, `core:ui`, `core:navigation` | 이 셋과 `core:common`만(UI core는 `network`, `database`, `datastore`에 의존하지 못함) |
| 그 밖의 `core:*` | 다른 `core:*`만. `core:testing:*`은 test/androidTest 구성에서만 쓰고, 자신은 아무 `core:*`에나 의존할 수 있음 |
| `app-preview` | `core:designsystem`, `core:ui`, `core:navigation`, `core:common`만 |
| `app` | 전부 |
| `konsist` | 없음 |

`feature:*` → `core:common`은 설계 문서의 목록에는 없지만 허용한다. `domain`이 `core:common`을 `api`로 노출하고, ViewModel이 dispatcher qualifier를 주입받을 수 있어야 하기 때문이다.

Konsist(`konsist/src/test`)가 import도 검사한다.

- `feature`는 `com.citytexi.pushlog.data`, `core.network`, `core.database`, `core.datastore` 패키지를 import하지 않는다(와일드카드 포함).
- `domain`은 `android`, `androidx`를 import하지 않는다.
- `core.ui` 패키지의 production 소스는 `core.designsystem`, `androidx.compose.material3`를 import하지 않는다. 의존 방향은 designsystem → ui다.
- production 소스의 kt 파일은 최상위 `class`/`interface`/`object`/`enum`/`annotation class`를 최대 1개만 선언한다. 파일 이름은 타입 이름으로 짓는다. 중첩 선언과 최상위 함수·값은 세지 않고, 예외는 없다.
- `PreviewCoverageRulesTest`: `core:designsystem`의 공개 컴포넌트마다 `app-preview`에 `<이름>PreviewScreen.kt`가 있어야 하고, `NavKey` 구현체는 `PreviewCatalog`에서 참조돼야 한다([design-system/preview.md](design-system/preview.md#미리보기-앱)).
- ViewModel의 `MutableMviContainer` 프로퍼티는 `private`이어야 한다([state-management.md](state-management.md) 참고).

데이터는 항상 **Repository → UseCase → ViewModel** 순서로 흐른다. 계층별 실패 표현과 오류 경로는 [data-flow.md](data-flow.md)에 있다.

## 네이밍 규칙

Konsist가 강제하는 규칙이다. 어기면 `testStarter`가 실패한다.

| 대상 | 위치 |
|---|---|
| `*ViewModel` | `feature` 또는 `app`(`MainViewModel`) |
| `*Repository` 인터페이스 | `domain` |
| `*RepositoryImpl` | `data`. `domain`의 Repository를 구현해야 함 |
| `*UseCase` | `domain`. `operator fun invoke`를 가져야 함 |

관례(검사하지 않음): nav 키는 `<Name>Key.kt`처럼 키 이름을 파일 이름으로 쓰고, feature의 화면 composable은 `*Route`, `*Screen`으로 짓는다.

## 검사 위치

규칙이 막으면 규칙을 약화하지 않고 구조를 고친다. 규칙을 바꿔야 하면 ADR을 먼저 고친다.

| 검사 | 위치 | 내용 | 문서 |
|---|---|---|---|
| `ModuleRules`, `ModuleRulesEnforcement` | `build-logic/convention` | 프로젝트 의존(위 표) | 이 문서 |
| `ModuleRulesTest` | `build-logic/convention` 테스트 | `ModuleRules` 자체 | 이 문서 |
| `LayerImportRulesTest` | `konsist` | 계층 간 import | 이 문서 |
| `NamingRulesTest` | `konsist` | 이름별 위치 | 이 문서 |
| `FileStructureRulesTest` | `konsist` | 파일당 최상위 타입 하나 | 이 문서 |
| `ResultRulesTest` | `konsist` | Repository 예외, UseCase `Result`, ViewModel의 Repository 주입 금지 | [data-flow.md](data-flow.md) |
| `MviRulesTest` | `konsist` | `MutableMviContainer`는 `private` | [state-management.md](state-management.md) |
| `LocalFunctionRulesTest` | `konsist` | 지역 함수 금지 | [code-conventions.md](../code-conventions.md) |
| `ComponentRulesTest`, `DesignTokenRulesTest`, `PreviewThemeRulesTest` | `konsist` | 디자인 시스템 컴포넌트·토큰·미리보기 테마 | [design-system/](design-system/README.md) |
| `PreviewCoverageRulesTest`, `ScreenshotExclusionRulesTest` | `konsist` | 미리보기 화면 누락, 스크린샷 제외 | [design-system/preview.md](design-system/preview.md) |
