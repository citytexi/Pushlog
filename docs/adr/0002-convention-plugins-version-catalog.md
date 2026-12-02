---
id: ADR-0002
title: convention plugin과 version catalog
status: accepted
date: 2026-11-13
deciders: Pushlog
supersedes:
superseded_by:
related_adr: [ADR-0001, ADR-0003]
related_spec:
related_architecture: [build-and-release]
platforms: android
tags: [adr, build, gradle]
---

# ADR-0002: convention plugin과 version catalog

## 맥락
모듈이 여럿이면 compileSdk, Kotlin 옵션, Compose, Hilt, 린트 설정이 build 파일마다 복사된다. 복사본은 하나만 바뀌어 어긋나기 쉽다. 의존 버전도 모듈마다 적으면 같은 라이브러리가 두 버전으로 섞인다.

## 결정
빌드 설정은 `build-logic` included build의 convention plugin으로, 버전은 `gradle/libs.versions.toml` 하나로 관리한다.

- plugin id는 역할 단위다: `starter.android.application`, `starter.android.library`, `starter.android.compose`, `starter.android.feature`, `starter.android.screenshot`, `starter.hilt`, `starter.jvm.library`, `starter.quality`.
- 모듈 build 파일은 plugin을 고르고 자기 고유 의존만 적는다. 공통 설정을 모듈 파일에 직접 쓰지 않는다.
- `ModuleRules`(ADR-0001)와 품질 검사(detekt, ktlint)도 plugin 안에서 모든 모듈에 걸린다. 모듈이 검사를 빠질 방법이 없다.
- 앱 버전(`versionCode`, `versionName`)도 catalog `[versions]`에 둔다. 릴리스 절차가 이 파일만 고친다.
- 검증 진입점은 루트의 `testStarter`, `verifyStarter` 두 태스크다.

## 대안
- **루트 `subprojects {}` / `allprojects {}`** — 한 파일에 모인다. 그러나 구성 순서에 묶이고, 모듈마다 다른 설정(Android vs JVM, feature vs core)을 조건문으로 나눠야 하며, configuration cache·격리와 맞지 않는다.
  **→ 기각:** 역할별 조합이 어렵고 Gradle 권장 방향과 반대다.
- **`buildSrc`** — 설정이 쉽다. 그러나 `buildSrc`가 바뀌면 모든 모듈이 다시 구성되고, plugin id로 골라 쓰는 구조가 약하다.
  **→ 기각:** included build가 같은 일을 하면서 무효화 범위가 좁다.

## 영향

**긍정**

- 새 모듈은 plugin 두세 개로 규칙과 설정을 모두 받는다.
- 버전 변경은 catalog 한 줄이다. 함께 올려야 하는 버전(예: Roborazzi와 ComposablePreviewScanner)은 catalog 주석으로 묶는다.

**트레이드오프**

- 빌드 설정을 바꾸려면 `build-logic` Kotlin 코드를 읽어야 한다. 모듈 파일만 보고는 실제 설정이 보이지 않는다.
- plugin id 접두사 `starter.`는 스타터에서 온 이름이다. 이름만 바꾸는 작업은 이득이 없어 그대로 둔다.

**위험·방어**

- plugin 순서 의존: `starter.hilt`는 Android plugin이 먼저 적용되지 않으면 `check`로 바로 실패한다.
- catalog와 스타터 원본의 어긋남: catalog 머리 주석의 규칙(패키지명·접두사 토큰 금지)을 지킨다.
