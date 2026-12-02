---
id: ADR-0011
title: 자체 디자인 토큰과 Material 3 연결
status: accepted
date: 2026-11-13
deciders: Pushlog
supersedes:
superseded_by:
related_adr: [ADR-0012]
related_spec: [docs/superpowers/specs/2026-11-13-design-system-foundation-design.md]
related_architecture: [design-system, design-system-foundation]
platforms: android
tags: [adr, design-system, compose]
---

# ADR-0011: 자체 디자인 토큰과 Material 3 연결

## 맥락
디자인 기준은 SEED 디자인 시스템 구조에 브랜드 색(forest)을 얹은 것이다. SEED는 용도별 색(bg/fg/stroke, 눌림 상태 포함), `t1`~`t14` 글자 단계, 간격, 모서리, 그림자, 모션을 가진다. Material 3 `ColorScheme`·`Typography` 칸은 이 토큰을 다 담지 못한다. 반면 Pushlog 컴포넌트가 다 나오기 전에는 M3 컴포넌트를 써야 하고, 그것들도 브랜드 색으로 보여야 한다.

## 결정
SEED 구조의 자체 토큰을 `CompositionLocal`로 제공하고, `MaterialTheme`에도 같은 값을 연결한다.

- `PushlogTheme`이 `color`, `typography`, `dimension`, `radius`, `shadow`, `motion` 여섯 묶음을 제공한다. 화면은 `PushlogTheme.color`처럼 읽는다.
- 팔레트(`LightPalette`, `DarkPalette`)는 `internal`이다. 화면은 용도별 색만 쓴다. 원색을 직접 집으면 다크 전환과 용도 분리가 깨진다.
- `MaterialMapping.kt`의 `toColorScheme()` 등이 토큰을 M3 `colorScheme`/`typography`/`shapes`에 채운다. `ColorScheme` 주 생성자에 모든 인자를 이름으로 채워 M3 기본 보라가 남지 않게 한다.
- M3 연결은 임시 다리다. Pushlog 컴포넌트가 생기면 M3 의존과 함께 줄인다.
- 브랜드 색 `#20874A`는 흰 글자 대비 4.5 이상을 지키도록 정했다. 다크 모드의 브랜드 배경과 브랜드 글자는 대비 조건 때문에 다른 단계에 연결한다.
- 미리보기는 `@PushlogPreview`와 `PushlogPreviewTheme`을 쓴다. 미리보기 파일에서 `PushlogTheme`을 직접 부르면 `PreviewThemeRulesTest`가 막는다.

토큰 표와 매핑 세부는 [design-system foundation](../architecture/design-system/foundation.md)이 단일 출처다.

## 대안
- **Material 3만 확장** — 연결 코드가 없다. 그러나 M3 칸(약 30개)에 SEED 용도별 색(약 80개)·눌림 상태·글자 단계·간격을 담을 수 없다.
  **→ 기각:** 토큰이 표현되지 않는다.
- **자체 토큰만, Material 3 제거** — 한 겹 적다. 그러나 Pushlog 컴포넌트가 나오기 전까지 M3 컴포넌트가 기본 보라색으로 보이고, ripple·텍스트 선택 색을 직접 챙겨야 한다.
  **→ 기각:** 전환기 동안 화면이 깨진다.

## 영향

**긍정**

- 화면 코드가 용도 이름으로 색을 써서 다크 모드가 자동으로 맞는다.
- M3 컴포넌트도 전환기 동안 브랜드 색과 Pretendard로 보인다.

**트레이드오프**

- 연결 코드 한 겹(`MaterialMapping`)을 유지해야 한다. SEED 계단과 M3 순서가 다른 칸은 SEED 의미를 따른다.

**위험·방어**

- SEED 값 어긋남: `SeedMappingTest`가 일부 잡는다. 기준 커밋을 foundation 문서에 고정한다.
- 라이선스 고지(Pretendard OFL, SEED Apache-2.0)가 APK에 들어가는 방식은 미결이다([open-questions](../synthesis/open-questions.md)).
