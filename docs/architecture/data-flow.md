---
id: data-flow
title: 데이터 흐름과 오류 규약
category: architecture
status: living
platforms: android
verified: 2026-12-02
related_spec: [docs/superpowers/specs/2026-11-13-pushlog-design.md]
related_adr: [ADR-0004, ADR-0009]
related_architecture: [module-structure, state-management, data-layer]
related_code: [runSuspendCatching, HttpStatusException, mapHttpErrors, SampleRepositoryImpl, RefreshSampleItemsUseCase, SampleViewModel, SampleError, ResultRulesTest]
tags: [architecture, data, error]
---

# 데이터 흐름과 오류 규약

> 왜 계층마다 실패 표현을 하나로 고정했는지는 [ADR-0004](../adr/0004-repository-usecase-viewmodel-error-contract.md)가 다룬다. 이 문서는 지금 지켜야 할 규칙과 오류가 화면까지 가는 경로를 적는다.

## 흐름

데이터는 항상 **Repository → UseCase → ViewModel** 순서로 흐른다. `ResultRulesTest`(Konsist)와 `NamingRulesTest`가 강제한다.

| 계층 | 위치 | 실패 표현 | 규칙 |
|---|---|---|---|
| Repository | 인터페이스는 `domain`, 구현(`*RepositoryImpl`)은 `data` | 예외를 던진다 | `Result`를 반환하지 않는다 |
| UseCase | `domain`(`*UseCase`) | `Result<T>` | `suspend operator fun invoke`는 반환 타입을 `Result<T>`로 명시하고 `runSuspendCatching { }`으로 감싼다. Repository를 그대로 부르기만 해도 만든다 |
| ViewModel | `feature` | `<Name>Error` | UseCase만 주입받는다. 결과는 `onSuccess`/`onFailure`로 처리한다 |

- 관찰(`Flow`)을 돌려주는 UseCase는 `Result`로 감싸지 않는다(`ObserveSampleItemsUseCase`). 실패는 Flow의 예외로 흐른다.
- `runSuspendCatching`(`core:common`)은 `CancellationException`을 다시 던진다. stdlib `runCatching`은 취소를 실패로 바꿔, 화면을 떠나 취소된 작업이 오류로 보이게 한다. 블록에 suspend 호출이 없으면 stdlib `runCatching`을 쓴다.
- 모델 변환은 `data`에서 한다. DTO와 entity는 `domain`이나 `feature`로 새지 않는다(`SampleItemEntity.toDomain`).

## 오류가 화면까지 가는 경로

1. `data`: Retrofit `HttpException`은 `mapHttpErrors { }`(`HttpErrors.kt`)로 `HttpStatusException`(`core:common`, `IOException` 하위 타입)으로 바꿔 던진다. 연결 오류는 원래 `IOException`이라, 위에서는 "네트워크"를 한 타입으로만 검사한다.
2. `domain`: UseCase가 `runSuspendCatching`으로 예외를 `Result.failure`로 바꾼다.
3. `feature`: ViewModel이 `onFailure`의 예외를 `<Name>Error`(`SampleError`)로만 바꾼다. `HttpStatusException`이면 서버, 그 밖의 `IOException`이면 네트워크, 나머지는 알 수 없음이다. `HttpStatusException`이 `IOException`의 하위 타입이므로 먼저 검사한다.
4. ViewModel은 문구를 들고 있지 않는다. `<Name>SideEffect.ShowError(error)`로 보내고 Route가 문구를 골라 스낵바로 보여 준다.

`Result.failure`는 예외가 아니라 값이다. `MutableMviContainer.launch`의 `onError`는 블록에서 예상 못 한 예외가 날 때만 불린다. UseCase 실패는 블록 안에서 처리한다([state-management.md](state-management.md)).

## 오류에 담지 않는 것

알림 원문, 발신자, 대화방 이름은 예외 메시지, 로그, Crashlytics 키, Analytics 파라미터에 넣지 않는다([ADR-0009](../adr/0009-on-device-privacy-boundary.md)). 예외를 만들 때 알림 내용을 메시지로 쓰지 않고, 패키지명·개수 같은 메타데이터만 쓴다.
