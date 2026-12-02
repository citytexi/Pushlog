---
id: dependency-injection
title: 의존성 주입: Hilt 모듈·qualifier·범위
category: architecture
status: living
platforms: android
verified: 2026-12-02
related_spec: [docs/superpowers/specs/2026-11-13-pushlog-design.md]
related_adr: [ADR-0003, ADR-0002]
related_architecture: [module-structure, data-layer, navigation-flow]
related_code: [DataModule, DatabaseModule, DataStoreModule, NetworkModule, DispatcherModule, Dispatcher, PushlogDispatcher, SecurePreferences, SettingsPreferences, SampleRepositoryImpl, PushlogApplication]
tags: [architecture, di, hilt]
---

# 의존성 주입: Hilt 모듈·qualifier·범위

> 왜 Hilt + KSP인지는 [ADR-0003](../adr/0003-hilt-ksp-di.md)이 다룬다. 이 문서는 바인딩을 어디에 두고 어떻게 받는지 적는다.

## 플러그인

- Android 모듈은 `starter.hilt` plugin(`HiltConventionPlugin`)으로 Hilt, KSP, Hilt 테스트 의존을 받는다. feature는 `starter.android.feature`에 이미 들어 있다.
- JVM 모듈은 Hilt Android를 쓸 수 없다. `core:common`은 `hilt-core`로 `@Module`을 제공하고, `domain`은 `javax.inject.Inject` 생성자만 쓴다.

## 바인딩은 구현 옆에 둔다

인터페이스와 구현의 연결은 **구현이 있는 모듈**의 Hilt 모듈이 맡는다. 쓰는 쪽은 생성자 주입만 한다.

| Hilt 모듈 | 위치 | 제공하는 것 |
|---|---|---|
| `DataModule` | `data` | `@Binds` `*RepositoryImpl` → `domain`의 `*Repository` |
| `DatabaseModule` | `core:database` | `PushlogDatabase`(`@Singleton`), DAO |
| `DataStoreModule` | `core:datastore` | `@SecurePreferences`·`@SettingsPreferences` DataStore(`@Singleton`), `StringCipher`, `SecureStore` |
| `NetworkModule` | `core:network` | Retrofit, `SampleApi`. 스타터 잔재로 제거 예정([ADR-0009](../adr/0009-on-device-privacy-boundary.md)) |
| `DispatcherModule` | `core:common` | `@Dispatcher(IO)`, `@Dispatcher(Default)` `CoroutineDispatcher` |

- 모든 모듈은 `SingletonComponent`에 설치한다. 화면 범위 객체는 ViewModel이 가진다.
- 인터페이스→구현은 `@Binds`(abstract class), 라이브러리 객체 생성은 `@Provides`(object 또는 companion)로 한다(`DataStoreModule`이 둘을 섞는 예).
- `DispatcherModule`은 `data`가 아니라 `core:common`에 있다. `core:datastore`처럼 `data` 밖에서 dispatcher를 주입받는 모듈도 `data` 없이 동작해야 하기 때문이다.

## qualifier

같은 타입이 둘 이상이면 qualifier로 나눈다.

| qualifier | 타입 | 쓰는 곳 |
|---|---|---|
| `@Dispatcher(PushlogDispatcher.IO)` | `CoroutineDispatcher` | 블로킹·IPC 작업(`SampleRepositoryImpl`, `DataStoreSecureStore`) |
| `@Dispatcher(PushlogDispatcher.Default)` | `CoroutineDispatcher` | CPU 작업 |
| `@SecurePreferences` | `DataStore<Preferences>` | `DataStoreSecureStore`만 |
| `@SettingsPreferences` | `DataStore<Preferences>` | `SettingsDataSource` |

`Dispatchers.IO`를 코드에 직접 쓰지 않고 주입받는다. 테스트가 테스트 dispatcher로 바꿀 수 있어야 한다.

## Hilt가 못 넣는 인자

함수 타입(`() -> Long`)처럼 Hilt가 만들 수 없는 인자가 있으면 생성자를 둘로 나눈다. 모든 인자를 받는 primary 생성자는 테스트가 쓰고, `@Inject` secondary 생성자가 기본값(`System::currentTimeMillis`)을 넣는다(`SampleRepositoryImpl`).

## ViewModel

- feature ViewModel은 `@HiltViewModel` + `@Inject constructor`로 UseCase만 받는다([data-flow.md](data-flow.md)).
- Route는 `hiltViewModel()`로 받는다. `PushlogNavHost`의 `rememberViewModelStoreNavEntryDecorator()` 덕분에 back stack entry마다 ViewModel이 따로 생기고 entry가 빠지면 정리된다([navigation-flow.md](navigation-flow.md)).
- `MainViewModel`(`app`)은 예외로 `SettingsDataSource`를 직접 받는다. 스플래시를 DataStore 첫 읽기까지만 붙잡는 앱 셸 용도라 feature 규칙의 대상이 아니다.
