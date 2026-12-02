---
id: data-layer
title: 데이터 계층
category: architecture
status: living
platforms: android
verified: 2026-12-02
related_spec: [docs/superpowers/specs/2026-11-13-pushlog-design.md]
related_adr: [ADR-0004, ADR-0007, ADR-0008, ADR-0009, ADR-0010]
related_architecture: [module-structure, data-flow, dependency-injection, data-layer-database, data-layer-datastore]
related_code: [SampleRepositoryImpl, DataModule, PushlogDatabase, SettingsDataSource, SecureStore, SampleApi]
tags: [architecture, data]
---

# 데이터 계층

> 저장소 선택의 이유는 [ADR-0007](../../adr/0007-room-datastore-local-storage.md), 원본·파생 분리는 [ADR-0010](../../adr/0010-raw-append-only-derived-recompute.md), 기기 밖으로 내보내지 않는 범위는 [ADR-0009](../../adr/0009-on-device-privacy-boundary.md)가 다룬다.

`data`의 `*RepositoryImpl`이 아래 core 모듈을 조합해 `domain`의 Repository 인터페이스를 구현한다. `feature`는 이 core 모듈을 의존하거나 import하지 못한다([module-structure.md](../module-structure.md)). 계층 사이의 실패 표현은 [data-flow.md](../data-flow.md)를 따른다.

## 작업별 문서

| 작업 | 문서 |
|---|---|
| Room entity·DAO 추가, 스키마 변경과 마이그레이션 | [database.md](database.md) |
| 일반 설정 키 추가, 토큰 같은 민감 값 저장(`SecureStore`) | [datastore.md](datastore.md) |
| Hilt 바인딩, dispatcher 주입 | [dependency-injection.md](../dependency-injection.md) |

## Repository 구현 규칙

- 모델 변환은 `data`에서 한다. DTO와 entity를 `domain` 모델로 바꿔 돌려주고, `domain`·`feature`로 새지 않게 한다(`SampleItemEntity.toDomain`).
- DB를 단일 출처로 둔다. 화면은 DAO의 `Flow`를 관찰하고, 갱신은 별도 `suspend` 함수가 DB에 쓴다. 갱신 결과를 화면에 바로 넘기지 않는다(`SampleRepositoryImpl`의 `observeItems`, `refresh`).
- 여러 테이블을 함께 바꾸면 `database.withTransaction { }`으로 묶는다. 실패하면 롤백되어 캐시가 비지 않는다.
- 트랜잭션 밖의 후속 쓰기(DataStore 등)는 트랜잭션이 커밋된 뒤에 한다. 실패한 쓰기가 갱신 시각을 남기지 않게 하려는 것이다.
- Room, DataStore, Retrofit suspend 호출은 이미 main-safe다. 그래도 변환이나 이후 추가될 블로킹 작업을 위해 `withContext(ioDispatcher)`로 감싼다. dispatcher는 주입받는다.
- 실패하면 예외를 던진다. `Result`로 감싸는 일은 UseCase가 한다.

## 네트워크(`core:network`)

`core:network`의 Retrofit, `SampleApi`, `NetworkModule`은 스타터가 넣은 것이다. 이 앱은 서버가 없어 걷어낼 예정이다([ADR-0009](../../adr/0009-on-device-privacy-boundary.md)). 새 API를 추가하지 않는다. 제거 전까지 base URL은 `/`로 끝나므로 `@GET` 경로는 `/` 없이 시작한다.
