---
id: ADR-0007
title: 로컬 저장소 Room과 DataStore
status: accepted
date: 2026-11-13
deciders: Pushlog
supersedes:
superseded_by:
related_adr: [ADR-0008, ADR-0009, ADR-0010]
related_spec: [docs/superpowers/specs/2026-11-13-pushlog-design.md]
related_architecture: [data-layer, data-layer-database, data-layer-datastore]
platforms: android
tags: [adr, data, room, datastore]
---

# ADR-0007: 로컬 저장소 Room과 DataStore

## 맥락
Pushlog는 서버 없이 기기 안에 모든 기록을 둔다(ADR-0009). 알림 기록은 영구 보관, 검색, 대화방·태그 같은 파생 데이터 조회가 필요한 관계형 데이터다. 반면 설정은 몇 개의 키-값이다. 두 성격을 한 저장소에 넣으면 어느 한쪽이 불편하다.

## 결정
구조화된 기록은 Room(`core:database`), 설정은 Preferences DataStore(`core:datastore`)에 둔다.

- `PushlogDatabase` 하나를 쓰고 모든 버전 스키마를 `core/database/schemas/`로 export해 커밋한다.
- 스키마를 바꾸면 `version`을 올리고 마이그레이션(AutoMigration, `AutoMigrationSpec`, 수동 `Migration`)을 반드시 추가한다. 배포한 버전의 스키마 json은 고치지 않는다.
- `PushlogDatabaseMigrationTest`가 export된 이전 스키마로 DB를 만들어 현재 DB로 연다. 마이그레이션이 빠지면 테스트가 실패한다.
- 일반 설정은 `SettingsDataSource`(`@SettingsPreferences` DataStore)에 키를 추가한다. 민감 값은 ADR-0008의 `SecureStore`를 쓴다.
- 두 DataStore 모두 손상된 파일을 빈 값으로 바꾸는 `ReplaceFileCorruptionHandler`를 쓴다. 모든 읽기가 계속 실패하는 것보다 설정 초기화가 낫다.
- entity와 DataStore 키는 `data`에서 domain 모델로 바꾼다. `feature`·`domain`으로 새지 않는다(ADR-0001).

entity 추가·스키마 변경 절차는 [data-layer/database](../architecture/data-layer/database.md), 설정 키 추가는 [data-layer/datastore](../architecture/data-layer/datastore.md)가 단일 출처다.

## 대안
- **SQLDelight** — SQL을 직접 쓰고 KMP를 지원한다. 그러나 KMP 계획이 없고, Room이 Flow·Paging·마이그레이션 테스트·스키마 export를 공식 지원한다.
  **→ 기각:** Android 단독 앱에서 Room의 도구 이점이 크다.
- **SharedPreferences** — 단순하다. 그러나 메인 스레드 I/O와 원자성 문제가 있고 Flow 관찰이 없다.
  **→ 기각:** DataStore가 대체제다.
- **설정까지 Room** — 저장소가 하나다. 그러나 키-값 몇 개에 테이블·마이그레이션 비용을 치른다.
  **→ 기각:** 성격이 달라 나눈다.

## 영향

**긍정**

- 마이그레이션 누락이 배포 전에 테스트로 잡힌다.
- 관찰(`Flow`)이 두 저장소 모두에서 기본이다.

**트레이드오프**

- 스키마 변경마다 버전·마이그레이션·테스트 케이스를 함께 써야 한다.
- 손상 시 설정이 초기화된다(복구하지 않음).

**위험·방어**

- 버전을 올리지 않은 스키마 변경은 기존 설치에서 크래시한다: `PushlogDatabase` KDoc 절차와 마이그레이션 테스트로 막는다.
- 파생 테이블 재계산과 사용자 데이터 분리 같은 스키마 원칙은 ADR-0010이 정한다.
