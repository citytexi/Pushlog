---
id: ADR-0001
title: 레이어드 멀티모듈과 빌드 강제
status: accepted
date: 2026-11-13
deciders: Pushlog
supersedes:
superseded_by:
related_adr: [ADR-0002, ADR-0004]
related_spec: [docs/superpowers/specs/2026-11-13-pushlog-design.md]
related_architecture: [module-structure]
platforms: android
tags: [adr, modules, konsist]
---

# ADR-0001: 레이어드 멀티모듈과 빌드 강제

## 맥락
Pushlog는 수집기, 원본 저장, 파생 계산, 여러 화면이 함께 자라는 앱이다. 계층 경계가 문서로만 있으면 급한 작업 한 번에 feature가 DB를 직접 읽거나 domain이 Android에 묶인다. 한 번 새면 되돌리기 비싸다. 코드를 Claude가 많이 쓰는 프로젝트라 "기억해서 지키는 규칙"보다 "어기면 빌드가 깨지는 규칙"이 필요했다.

## 결정
`app` / `feature:*` / `domain` / `data` / `core:*`로 모듈을 나누고, 의존 방향과 이름 규칙을 빌드에서 강제한다.

- 모듈 간 의존은 `build-logic`의 `ModuleRules`(`ModuleRulesEnforcement`)가 모든 구성에서 검사하고 어기면 빌드를 실패시킨다. 직접 만든 구성, `extendsFrom`, `afterEvaluate`로 추가한 의존도 본다.
- 패키지 import, 클래스 이름 위치, 파일당 최상위 타입 하나 같은 소스 규칙은 `:konsist` 모듈의 Konsist 테스트가 검사한다.
- `domain`은 JVM 모듈이라 Android에 의존할 수 없다.
- UI core(`core:designsystem`, `core:ui`, `core:navigation`)는 저장소 core(`network`, `database`, `datastore`)에 의존하지 못한다.
- 두 검사 모두 `testStarter`에 들어 있어 `verifyStarter`를 통과하지 못하면 머지하지 않는다.
- 규칙이 막으면 규칙을 약화하지 않고 구조를 고친다(CLAUDE.md 금지 사항).

모듈 표와 허용 의존 표의 현재 값은 [module-structure](../architecture/module-structure.md)가 단일 출처다.

## 대안
- **단일 모듈 + 패키지 규약** — 빌드가 빠르고 설정이 단순하다. 그러나 경계가 패키지 이름뿐이라 import 한 줄로 무너진다.
  **→ 기각:** 계층 위반을 컴파일 단계에서 막을 수 없다.
- **멀티모듈 + 문서 규약만** — 모듈 분리 이점은 얻는다. 그러나 `implementation(project(...))` 한 줄로 금지된 의존을 추가할 수 있고, 리뷰에서 놓치면 그대로 들어간다.
  **→ 기각:** 사람과 에이전트 모두 놓칠 수 있는 규칙은 빌드가 지켜야 한다.
- **feature를 api/impl로 쪼개기** — feature 간 직접 의존을 막고 빌드 병렬성이 좋다. 그러나 화면 수가 적은 지금은 모듈 수만 두 배가 된다.
  **→ 기각:** feature 간 이동은 `core:navigation`의 키로 충분하다. feature가 서로를 알아야 할 때 다시 검토한다.

## 영향

**긍정**

- 금지된 의존과 import가 PR 전에 빌드에서 걸린다.
- `domain`이 순수 JVM이라 UseCase와 규칙 로직을 Robolectric 없이 테스트한다.
- 새 feature는 `feature:sample`을 복사하면 규칙에 맞는 구조로 시작한다.

**트레이드오프**

- 모듈마다 build 파일과 Gradle 구성 비용이 든다.
- 규칙을 바꾸려면 `ModuleRules`, Konsist 테스트, 문서를 함께 고쳐야 한다.

**위험·방어**

- 검사 우회: `@Suppress`, baseline, 테스트 삭제로 통과시키는 것을 CLAUDE.md 금지 사항으로 막는다.
- 검사 누락: `ModuleRulesTest`가 `ModuleRules` 자체를 테스트한다. test 구성이 아닌 곳의 `testFixtures(project(...))` 요청도 실패시킨다.
