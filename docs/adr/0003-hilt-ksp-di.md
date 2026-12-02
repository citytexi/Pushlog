---
id: ADR-0003
title: Hilt + KSP 의존성 주입
status: accepted
date: 2026-11-13
deciders: Pushlog
supersedes:
superseded_by:
related_adr: [ADR-0002, ADR-0004]
related_spec:
related_architecture: [dependency-injection, module-structure]
platforms: android
tags: [adr, di, hilt]
---

# ADR-0003: Hilt + KSP 의존성 주입

## 맥락
`data`의 `RepositoryImpl`이 `core:*`의 DAO, DataStore, `SecureStore`를 조합하고, ViewModel은 UseCase를 받는다(ADR-0004). 모듈이 서로의 구현을 모르는 채로 이어 붙일 방법이 필요하다. 앞으로 `NotificationListenerService`와 WorkManager 작업에도 같은 객체를 넣어야 한다.

## 결정
DI는 Hilt를 쓰고, 어노테이션 처리는 kapt 대신 KSP로 한다.

- Android 모듈은 `starter.hilt` plugin으로 Hilt, KSP, Hilt 테스트 의존을 한 번에 받는다(ADR-0002).
- 인터페이스와 구현의 연결은 그 구현이 있는 모듈의 Hilt 모듈이 맡는다(`DataModule`, `DatabaseModule`, `DataStoreModule`, `NetworkModule`). 소비하는 쪽은 생성자 주입만 한다.
- JVM 모듈(`core:common`)은 `hilt-core`로 바인딩을 제공한다. dispatcher qualifier와 `DispatcherModule`이 여기 있어 domain·data·ViewModel이 같은 dispatcher를 주입받는다.
- 같은 타입이 둘 이상이면 qualifier로 나눈다(`@SecurePreferences`, `@SettingsPreferences`).

현재 Hilt 모듈 위치와 qualifier 목록은 [dependency-injection](../architecture/dependency-injection.md)이 단일 출처다.

## 대안
- **수동 DI(컨테이너 객체)** — 의존이 없고 빌드가 빠르다. 그러나 ViewModel, Service, Worker의 생명주기마다 범위를 직접 관리해야 하고 모듈이 늘면 조립 코드가 커진다.
  **→ 기각:** Android 컴포넌트 연동을 직접 만드는 비용이 크다.
- **Koin** — 설정이 가볍다. 그러나 그래프 오류가 런타임에 드러나고, Android 공식 가이드·라이브러리(`hilt-work`, `hilt-navigation`)와의 연동이 Hilt만 못하다.
  **→ 기각:** 컴파일 타임 검증을 우선한다.
- **Hilt + kapt** — 같은 Hilt다. 그러나 kapt는 유지보수 모드이고 Kotlin 2.x에서 느리다.
  **→ 기각:** KSP가 지원되므로 kapt를 쓸 이유가 없다.

## 영향

**긍정**

- 그래프 오류가 컴파일에서 잡힌다.
- Service·Worker·ViewModel 주입이 표준 어노테이션으로 된다.
- 테스트에서 `hilt-android-testing`으로 바인딩을 교체한다.

**트레이드오프**

- KSP 처리 시간만큼 빌드가 느려진다.
- Hilt 모듈 위치가 모듈 경계를 따르므로, 구현을 옮기면 바인딩도 옮겨야 한다.

**위험·방어**

- Hilt·KSP·Kotlin 버전 호환: catalog에서 함께 올리고 `verifyStarter`로 확인한다.
