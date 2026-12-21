# Architecture Decision Records

이 디렉토리는 Pushlog의 주요 아키텍처 결정을 기록합니다.

> ADR 형식: [Michael Nygard의 경량 ADR](https://cognitect.com/blog/2011/11/15/documenting-architecture-decisions) 기반
>
> 형식 권위 출처: [`template.md`](template.md)

| ADR | Title | Status | Date | Postscript |
|-----|-------|--------|------|-----------|
| [0001](0001-layered-multi-module-enforced-by-build.md) | 레이어드 멀티모듈과 빌드 강제 | accepted | 2026-11-13 | |
| [0002](0002-convention-plugins-version-catalog.md) | convention plugin과 version catalog | accepted | 2026-11-13 | |
| [0003](0003-hilt-ksp-di.md) | Hilt + KSP 의존성 주입 | accepted | 2026-11-13 | |
| [0004](0004-repository-usecase-viewmodel-error-contract.md) | Repository → UseCase → ViewModel 흐름과 오류 규약 | accepted | 2026-11-13 | |
| [0005](0005-mvi-container-composition.md) | MVI 컨테이너 조합 (BaseViewModel 없음) | accepted | 2026-11-13 | |
| [0006](0006-navigation3.md) | Navigation 3 | accepted | 2026-11-13 | |
| [0007](0007-room-datastore-local-storage.md) | 로컬 저장소 Room과 DataStore | accepted | 2026-11-13 | |
| [0008](0008-secure-store-keystore.md) | SecureStore (AndroidKeyStore 암호화 키-값 저장소) | accepted | 2026-11-13 | |
| [0009](0009-on-device-privacy-boundary.md) | 알림 내용은 기기 밖으로 나가지 않는다 | accepted | 2026-11-13 | |
| [0010](0010-raw-append-only-derived-recompute.md) | 원본 append-only 저장과 재계산 가능한 파생 계층 | accepted | 2026-11-13 | |
| [0011](0011-custom-design-tokens-m3-bridge.md) | 자체 디자인 토큰과 Material 3 연결 | accepted | 2026-11-13 | |
| [0012](0012-preview-app-and-preview-screenshots.md) | 미리보기 앱과 프리뷰 스크린샷 테스트 | accepted | 2026-11-14 | |
| [0013](0013-overlay-on-compose-window.md) | 오버레이를 Compose 창과 공용 계약 위에 만든다 | accepted | 2026-12-21 | |

## 작성 가이드

- 파일명: `NNNN-kebab-case-title.md` (예: `0001-mvi-store-pattern.md`)
- 번호는 4자리, 순차 증가
- Status: `proposed` / `accepted` / `superseded` / `deprecated`
- 결정이 다른 ADR을 대체하면 Postscript에 supersede 관계 명시
- 새 ADR 추가 시 위 인덱스 테이블에 한 줄 등록 (ADR 파일과 README 인덱스는 같은 커밋)
- 형식 권위 출처: [`template.md`](template.md)
- 짝이 되는 architecture 문서를 frontmatter `related_architecture`(문서 `id`)에 적고, 그 문서의 `related_adr`에도 이 ADR을 적는다
- 작업 중 구조 변경에서 ADR을 제안하는 절차는 `.claude/skills/propose-doc-update/SKILL.md`가 맡는다

## ⛔ 라인번호·수치 금지 규칙 (가장 중요)

이 디렉토리는 **"왜 이렇게 결정했는가"(구조 결정)** 만 기록한다. 코드와 함께 바뀌어 금방 거짓이 되는 정보는 **절대 적지 않는다.**

**적지 말 것:**
- **라인번호** — `Store.kt:34`, `:78` 같은 `:NN`. refactor 한 번에 전부 어긋난다.
- **파일/화면 개수** — "화면 74개", "37개 레거시".
- **진행률·비율** — "약 70% 이행".
- **사용 횟수** — "특정 API 206회 호출".
- **빌드 스크립트 라인 번호** — 파일명까지만.

**적을 것 (안정적):**
- **파일명 + 심볼명** — `Store.kt`의 `postState`, `FooRepositoryImpl`의 `flowItems`. 심볼명은 라인보다 훨씬 오래 산다.
- **설계 결정·대안·트레이드오프** — ADR의 본질. 코드가 안 바뀌는 한 유효.
- **방향성** — "A → B로 수렴", 수치 없이.

**현재 수치가 필요하면 코드에서 직접 측정한다** (예시):

```bash
# 화면 수
find . -name '*Screen*.kt' | wc -l
# 특정 API 사용 횟수
grep -rE '\bSomeApi\b' src | wc -l
```

**왜:** 한 번 거짓이 된 수치가 섞이면 문서 전체의 신뢰가 깨진다 — "없는 것보다 못한" 상태. 검증 불가능한 라인번호를 적느니, 검증 가능한 심볼명만 남긴다.

## Frontmatter (필수)
모든 ADR은 YAML frontmatter로 메타를 단다(형식 권위: [`template.md`](template.md)). 필드: `id`(ADR-NNNN) · `title` · `status`(**proposed / accepted / superseded / deprecated**) · `date` · `deciders`(팀/역할, **실명 금지**) · `supersedes` · `superseded_by` · `related_adr` · `related_spec` · `related_architecture` · `platforms`(=android) · `tags`. 대체 시 구 문서 `superseded`+`superseded_by`, 신 문서 `supersedes`.
