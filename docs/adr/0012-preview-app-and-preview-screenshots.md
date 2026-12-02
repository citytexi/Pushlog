---
id: ADR-0012
title: 미리보기 앱과 프리뷰 스크린샷 테스트
status: accepted
date: 2026-11-14
deciders: Pushlog
supersedes:
superseded_by:
related_adr: [ADR-0011]
related_spec: [docs/superpowers/specs/2026-11-13-app-preview-design.md, docs/superpowers/specs/2026-11-14-preview-snapshot-design.md]
related_architecture: [design-system-preview, build-and-release]
platforms: android
tags: [adr, design-system, testing, screenshot]
---

# ADR-0012: 미리보기 앱과 프리뷰 스크린샷 테스트

## 맥락
디자인 시스템 컴포넌트는 라이트·다크·큰 글자에서 모두 맞아야 하고, 디자이너가 실기기에서 검수해야 한다. Android Studio 미리보기만으로는 기기 검수가 안 되고, 바뀐 화면을 PR에서 눈으로 비교할 방법도 없다. 컴포넌트를 추가하면서 검수 화면이나 스크린샷을 빠뜨리기도 쉽다.

## 결정
디버그 전용 미리보기 앱(`:app-preview`)을 두고, `@Preview`를 Roborazzi로 자동 캡처해 PR에서 비교한다. 빠뜨림은 테스트로 막는다.

- `:app-preview`는 release 변형이 없는 디버그 앱이다. 테마(라이트/다크/시스템)와 글자 배율을 조작 바에서 바꾼다. `core:designsystem`, `core:ui`, `core:navigation`, `core:common`에만 의존한다(ADR-0001).
- `core:designsystem` `component` 패키지의 공개 composable마다 `app-preview`에 `<이름>PreviewScreen.kt`와 `<이름>PreviewKey`가 있어야 한다. Konsist `PreviewCoverageRulesTest`가 검사하고, 고아 키도 막는다. `PreviewEntryProviderTest`가 catalog와 entry 등록 일치를 검사한다.
- `starter.android.screenshot`을 적용한 모듈은 namespace 아래 `@Preview`를 Roborazzi Compose Preview 스캔으로 캡처한다. UI diff CI가 PR 코멘트로 비교한다.
- 캡처 테스트는 실행 그래프에 Roborazzi 태스크가 있을 때만 돈다(task graph로 판정). `verifyStarter`와 UI diff CI에서는 돌고 `testStarter`·CI `test`에서는 빠진다.
- 상태는 되도록 프리뷰로 표현한다. 직접 쓴 스크린샷 테스트는 프리뷰로 못 그리는 상태(눌림 주입, 애니메이션 시점, 특수 폭)에만 쓴다.
- 기준 스크린샷은 커밋하지 않는다(CLAUDE.md 금지 사항).

## 대안
- **Android Studio 미리보기만** — 추가 코드가 없다. 그러나 실기기 검수와 PR 비교가 안 된다.
  **→ 기각:** 디자이너 검수와 회귀 비교가 필요하다.
- **캡처 테스트를 항상 실행** — 가장 단순하고 렌더 오류가 바로 보인다. 그러나 프리뷰가 늘수록 `testStarter`와 CI `test`가 느려진다.
  **→ 기각:** 작업 중 반복 루프를 빠르게 둔다. 완료 게이트(`verifyStarter`)에서는 잡힌다.
- **캡처 전용 Test 태스크** — 가장 깔끔하게 나뉜다. 그러나 Roborazzi 태스크가 `testDebugUnitTest`에 묶여 있어 plugin과 CI를 많이 고쳐야 한다.
  **→ 기각:** 비용 대비 이득이 작다.

## 영향

**긍정**

- 컴포넌트 변경이 PR에서 이미지 diff로 보인다.
- 검수 화면과 스크린샷 누락이 빌드에서 걸린다.

**트레이드오프**

- 컴포넌트 하나에 미리보기 화면 파일, 키, 등록 두 곳이 따라온다.
- `testStarter`만 돌리면 프리뷰 렌더 오류를 못 본다.

**위험·방어**

- 라이브러리 짝 버전: Roborazzi와 ComposablePreviewScanner는 함께 올린다(catalog 주석).
- 미리보기 캔버스가 넘치는 부분을 잘라낸다: 새 크기·레이아웃마다 섹션 프리뷰를 추가한다.
