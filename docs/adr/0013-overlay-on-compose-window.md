---
id: ADR-0013
title: 오버레이를 Compose 창과 공용 계약 위에 만든다
status: accepted
date: 2026-12-21
deciders: Pushlog
supersedes:
superseded_by:
related_adr: [ADR-0011, ADR-0012]
related_spec: [docs/superpowers/specs/2026-12-21-design-system-feedback-components-design.md]
related_architecture: [design-system]
platforms: android
tags: [adr, design-system, overlay]
---

# ADR-0013: 오버레이를 Compose 창과 공용 계약 위에 만든다

## 맥락
bottom-sheet, dialog, popover처럼 화면 위에 뜨는 컴포넌트는 뒤로 가기, 바깥 탭, 포커스, 접근성, 모션을 똑같이 다뤄야 한다. 컴포넌트마다 따로 만들면 동작이 갈라진다. 디자인 시스템 코드는 다른 시스템으로 옮겨 쓸 표본이기도 해서, `core:designsystem`만 옮겨도 동작해야 한다.

## 결정
오버레이는 Compose의 `Dialog`와 `Popup` 창 위에 만들고, 열기·닫기는 공용 계약 하나를 따른다. scrim, 모션, 끌기는 직접 만든다.

- 모달(bottom-sheet, dialog, alert-dialog, menu-sheet)은 전체 화면 `Dialog`에 그린다.
- 앵커에 붙고 포커스를 받는 것(popover, select, menu)도 전체 화면 `Dialog`에 그리고 scrim만 뺀다. `Popup`은 뒤로 가기와 바깥 탭에 같은 콜백을 불러 닫기 이유를 구분할 수 없다.
- 포커스를 받지 않는 help-bubble은 `Popup`에 그린다.
- 상태는 호출하는 쪽이 갖는다. 컴포넌트는 이유와 함께 닫기를 요청만 하고, 호출하는 쪽은 거부할 수 있다.
- snackbar는 화면 조작을 막지 않아야 하므로 창을 쓰지 않는다. 화면이 호스트를 배치한다.

세부 동작은 관련 스펙이 정한다.

## 대안
- **Material 3(`ModalBottomSheet`, `BasicAlertDialog`)** — 끌기와 접근성이 이미 들어 있다. 그러나 `ModalBottomSheet`는 실험 API이고, 모션을 인자로 바꿀 수 없고, 멈춤 높이가 중간과 최대뿐이다.
  **→ 기각:** SEED의 모션과 멈춤 높이를 담지 못한다. `ComponentRulesTest`도 완화해야 한다.
- **앱 루트 호스트에 직접 그리기** — 창을 만들지 않아 가장 가볍다. 그러나 앱마다 루트에 호스트를 달아야 하고, 뒤로 가기, 포커스 가두기, TalkBack 가리기를 직접 만들어야 한다.
  **→ 기각:** 모듈만 옮겨서는 동작하지 않고, 접근성을 잘못 만들었을 때 피해가 크다.

## 영향

**긍정**

- 뒤로 가기 전달과 포커스·접근성 분리를 플랫폼 창이 맡는다.
- 새 오버레이는 레이어와 계약을 재사용한다.
- 앱에 따로 설정할 것이 없다.

**트레이드오프**

- 열 때마다 창을 하나 만들고, 그만큼 첫 프레임이 늦다. 비용은 대부분 시스템이 창을 등록하고 준비하는 시간이라 내용을 가볍게 해도 줄지 않는다. 측정값은 관련 스펙 §4에 있다.
- 시스템 바, 키보드, 창 사이의 좌표 변환을 직접 맞춰야 한다.
- 모달이 떠 있으면 snackbar가 그 아래에 가려진다.

**위험·방어**

- 창 비용이 첫 프레임의 대부분인 것을 재고도 창 구조를 유지한다(2026-12-22). 지연이 시트가 움직이기 전에 한 번만 생기고, 앱 루트 호스트로 줄어드는 시간보다 접근성 분리를 잘못 만들 위험이 크다. 다른 앱에 옮기는 목적이 없어지면 앱 루트 호스트를 다시 검토한다.
- 닫기 이유, 거부, 겹침, 포커스 복귀를 테스트로 확인한다. TalkBack과 키보드는 기기에서 확인한다.
