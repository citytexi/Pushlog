# 팀 프로필

`work-issue` 스킬과 역할 에이전트가 이 저장소에서 쓸 값을 읽는 문서다. 규칙은 복사하지 않고 원래 문서를 가리킨다.

## 스킬

| 할 일 | 스킬 |
|---|---|
| 이슈 생성, 분할, 연결 | `create-issue` |
| 브랜치, 커밋, 푸시, PR | `git-flow` |
| 머지와 이슈 현행화(사용자가 요청할 때만) | `merge-pr` |
| ADR과 구조 문서 제안 | `propose-doc-update` |

## 읽을 문서

- 작업별 문서: [`CLAUDE.md`](../CLAUDE.md)의 `작업별 진입점` 표
- 이미 내린 결정: [`docs/adr/README.md`](adr/README.md)
- 제품 스펙과 기획 판단: [`wiki/CLAUDE.md`](../wiki/CLAUDE.md)
- 설계 판단 기준: [`decision-criteria.md`](decision-criteria.md)
- 스펙은 `docs/superpowers/specs/`, 계획은 `docs/superpowers/plans/`에 둔다.

## 작업 공간

메인 체크아웃에서 작업 브랜치를 바꿔 가며 한다. 워크트리는 사용자가 요청할 때만 만든다(`git-flow`의 `Overview`).

## 검증

[`CLAUDE.md`](../CLAUDE.md)의 `검증` 절을 따른다. 문서만 바꾼 변경의 예외도 거기 있다.

## 분야별 리뷰

`change-reviewer` 하나가 분야 하나를 맡는다.

| 분야 | 언제 | 기준 문서 |
|---|---|---|
| 정확성과 테스트 | 항상 | 이슈의 완료 조건, 스펙 |
| 안정성과 동시성 | 코드를 바꿀 때 | [`data-flow.md`](architecture/data-flow.md), [`state-management.md`](architecture/state-management.md) |
| 구조와 확장성 | 항상 | [`module-structure.md`](architecture/module-structure.md), `.claude/rules/layer-boundaries.md`, [`code-conventions.md`](code-conventions.md) |
| 디자인 시스템, 접근성, Compose 성능 | UI를 바꿀 때 | [`design-system/`](architecture/design-system/README.md), `.claude/rules/design-system-components.md` |
| 데이터 계층과 마이그레이션 | Room, DataStore, `SecureStore`를 바꿀 때 | [`data-layer/`](architecture/data-layer/README.md) |
| 개인정보 | 알림 데이터, 로그, 네트워크, Crashlytics, Analytics를 다룰 때 | [ADR-0009](adr/0009-on-device-privacy-boundary.md) |

## 추가로 멈출 조건

`work-issue`의 공통 조건에 더해, 아래에 닿으면 사용자에게 묻는다.

- 알림 내용이 기기 밖으로 나가거나 로그에 남을 수 있다.
- `ModuleRules`나 Konsist 규칙을 더하거나 바꿔야 한다. 규칙을 약화하는 것은 `CLAUDE.md`의 금지 사항이라 선택지로 내지 않는다. 구조를 바꾸는 대안이나 완료 조건 조정을 묻는다.
- 새 라이브러리나 모듈이 필요하다.
- 릴리스, 핫픽스, 버전 변경이다.
