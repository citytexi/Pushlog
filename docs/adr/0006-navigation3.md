---
id: ADR-0006
title: Navigation 3
status: accepted
date: 2026-11-13
deciders: Pushlog
supersedes:
superseded_by:
related_adr: [ADR-0001]
related_spec: [docs/superpowers/specs/2026-11-13-pushlog-design.md]
related_architecture: [navigation-flow, module-structure]
platforms: android
tags: [adr, navigation]
---

# ADR-0006: Navigation 3

## 맥락
화면 이동 방식은 앱 전체 구조를 묶는다. feature끼리 서로를 몰라야 하므로(ADR-0001), 이동 대상은 공통 모듈의 키로만 표현해야 한다. 스타터는 Navigation 2와 Navigation 3 중 하나를 고르게 했다.

## 결정
Navigation 3(`androidx.navigation3`)를 쓴다(설계 §7 "스타터 옵션: nav3").

- 화면 키는 `core:navigation`에 `@Serializable` `NavKey`로 둔다(`SampleKey`). `rememberNavBackStack`이 프로세스 종료 뒤 복원하므로 직렬화가 필요하다.
- feature는 `EntryProviderScope<NavKey>` 확장 함수로 자기 entry를 등록한다(`sampleEntry()`).
- `app`의 `PushlogNavHost`가 back stack을 갖고 `NavDisplay`와 `entryProvider`로 entry를 조립한다.
- `core:navigation`이 Navigation 3 라이브러리를 `api`로 노출해 feature와 app이 같은 버전을 받는다.
- back stack은 앱이 가진 상태(리스트)라 이동은 리스트 조작이다.

키·entry·호스트의 현재 구성은 [navigation-flow](../architecture/navigation-flow.md)가 단일 출처다.

## 대안
- **Navigation 2(Compose)** — 안정판이고 자료가 많다. 그러나 back stack을 라이브러리가 갖고 문자열 route 중심이라, 상태 기반 UI와 적응형 레이아웃(목록·상세 동시 표시)에 맞추기 어렵다.
  **→ 기각:** 새 앱이라 이전 비용이 없고, Navigation 3가 Compose 방향과 맞다.
- **직접 만든 back stack** — 의존이 없다. 그러나 저장·복원, 예측 뒤로 가기, ViewModel 범위를 직접 구현해야 한다.
  **→ 기각:** 라이브러리가 이미 제공한다.

## 영향

**긍정**

- 이동 상태가 평범한 리스트라 테스트와 디버깅이 쉽다.
- feature 간 의존 없이 키만으로 이동한다.

**트레이드오프**

- 알파 버전이다. 버전은 lifecycle과 맞춰 검증된 조합으로 고정한다(catalog `navigation3` 주석).

**위험·방어**

- 키 클래스가 R8에 지워져 복원이 깨지는 문제: `core:navigation`의 `consumer-rules.pro`가 `NavKey` 구현체를 keep한다.
- API 변경: 알파를 올릴 때 `verifyStarter`와 UI diff로 확인한다.
