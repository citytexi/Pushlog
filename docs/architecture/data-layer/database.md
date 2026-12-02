---
id: data-layer-database
title: 데이터 계층: Room과 마이그레이션
category: architecture
status: living
platforms: android
verified: 2026-12-02
related_spec: [docs/superpowers/specs/2026-11-13-pushlog-design.md]
related_adr: [ADR-0007, ADR-0010]
related_architecture: [data-layer, dependency-injection]
related_code: [PushlogDatabase, DatabaseModule, PushlogDatabaseMigrationTest, SampleItemDao, SampleItemEntity]
tags: [architecture, data, room]
---

# 데이터 계층: Room과 마이그레이션

> Room을 고른 이유는 [ADR-0007](../../adr/0007-room-datastore-local-storage.md), 원본 append-only와 파생 재계산은 [ADR-0010](../../adr/0010-raw-append-only-derived-recompute.md)이 다룬다.

## 구성

| 조각 | 위치 |
|---|---|
| DB 클래스 | `core:database`의 `PushlogDatabase`. DB는 하나만 둔다 |
| entity | `core:database`의 `model/`(`SampleItemEntity`) |
| DAO | `core:database`의 `dao/`(`SampleItemDao`) |
| Hilt 제공 | `DatabaseModule`. DB는 `@Singleton`, DAO는 DB에서 꺼낸다 |
| 스키마 export | `core/database/schemas/`(`room { schemaDirectory(...) }`). 커밋한다 |
| 마이그레이션 테스트 | `core:database`의 `PushlogDatabaseMigrationTest`(Robolectric). export된 스키마를 단위 테스트 asset으로 읽는다 |

## entity 추가

1. `model/`에 entity, `dao/`에 DAO를 만든다.
2. `@Database(entities = [...])`에 entity를 추가하고 DAO 접근 함수를 `PushlogDatabase`에 둔다.
3. `DatabaseModule`에서 DAO를 `@Provides`한다.
4. 아래 "스키마 변경" 절차를 따른다. 테이블 추가도 스키마 변경이다.

## 스키마 변경

**스키마를 바꾸면 `@Database`의 `version`을 올리고 마이그레이션을 반드시 추가한다.** 버전을 안 올리면 기존 설치에서 크래시한다.

- 단순 변경(테이블 추가, 기본값 있는 열 추가)은 `autoMigrations = [AutoMigration(from, to)]`.
- 이름 변경·삭제는 `AutoMigrationSpec`(`@RenameColumn`, `@DeleteColumn` 등).
- 데이터를 다시 써야 하면 수동 `Migration(from, to)`을 `DatabaseModule`의 `addMigrations`에 넘긴다.
- 빌드하면 Room이 `<새 버전>.json`을 export한다. 새 json을 커밋한다. **이미 배포한 버전의 json은 고치거나 지우지 않는다.** 마이그레이션 테스트의 기준이 사라진다.
- `PushlogDatabaseMigrationTest`에 이전 버전으로 만든 DB를 현재 DB로 여는 케이스를 버전마다 추가한다. 행이 남는지까지 확인한다.

정확한 예시는 `PushlogDatabase` KDoc에 있다.

## 원본과 파생 테이블

알림 기록을 넣을 때는 [ADR-0010](../../adr/0010-raw-append-only-derived-recompute.md)을 따른다.

- 원본 테이블은 쓰기만 한다. 수정하지 않는다. 지우는 것은 삭제 정책의 영구 삭제뿐이다.
- 파생 테이블(대화방, 태그 지정, 추출 결과)은 지우고 원본에서 다시 만들 수 있어야 한다.
- 원본에서 다시 만들 수 없는 사용자 데이터(수동 태그, 삭제 표시 등)는 파생 테이블과 나눠 둔다. 재계산이 건드리지 않게 하려는 것이다.

테이블 구성과 원본 직렬화 형식은 아직 정하지 않았다. 정하면 ADR을 추가하고 이 절을 갱신한다.

## DB 파일 이름

`DatabaseModule`은 DB 파일을 `starter.db`로 연다. 스타터에서 온 이름이다. 배포 뒤 바꾸면 기존 설치의 데이터를 잃으므로 첫 배포 전에 정한다([open-questions](../../synthesis/open-questions.md)).
