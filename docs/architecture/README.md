# Architecture

Pushlog의 구조·설계 명세 문서를 모읍니다. (모듈 구조, 상태관리 패턴, 데이터 계층, 빌드·배포 등)

> **참고** — 모든 주장은 **파일명 + 심볼명(클래스/함수/프로퍼티)** 으로 근거를 표시하고, 추정은 **Assumption** 라벨을 붙입니다.
>
> **⚠ 라인번호와 수치(파일 수·진행률·사용 횟수)는 적지 않습니다** — 커밋마다 바뀌어 금방 거짓이 됩니다.
>
> `architecture/`는 "어떻게/어디"(구현 가이드)를, `adr/`는 "왜"(결정·대안)를 다룹니다. 상호 보완입니다.

| 문서 | 내용 | 관련 ADR |
|------|------|------|
| [module-structure.md](module-structure.md) | 모듈 목록·허용 의존 표·import·네이밍 규칙·검사 위치 | 0001, 0004 |
| [data-flow.md](data-flow.md) | Repository → UseCase → ViewModel 흐름·계층별 실패 표현·오류 경로 | 0004, 0009 |
| [dependency-injection.md](dependency-injection.md) | Hilt 모듈 위치·qualifier·ViewModel 범위 | 0003 |
| [state-management.md](state-management.md) | MVI 컨테이너(`UiState`/`UiIntent`/`UiSideEffect`)·Route와 Screen·컨테이너 API·테스트 | 0004, 0005 |
| [navigation-flow.md](navigation-flow.md) | Navigation 3 키·entry·호스트·화면 사이 이동·app-preview 이동 | 0006 |
| [adding-feature.md](adding-feature.md) | 새 feature 모듈 추가 절차·nav 등록·문구·테스트 | 0001, 0004, 0005, 0006 |
| [data-layer/](data-layer/README.md) | Repository 구현 규칙, Room·마이그레이션, DataStore 설정·`SecureStore`. 작업별 문서로 나뉨 | 0007, 0008, 0009, 0010 |
| [build-and-release.md](build-and-release.md) | `testStarter`/`verifyStarter`·앱 버전 규칙·release 브랜치·서명 | 0002, 0012 |
| [design-system/](design-system/README.md) | 디자인 시스템 토큰·컴포넌트·미리보기 앱. 작업별 문서로 나뉨 | 0011, 0012 |

ADR과 architecture 문서는 서로 링크한다. 문서 frontmatter의 `related_adr`와 ADR의 `related_architecture`(문서 `id`)를 함께 고친다. 문서 `id`를 바꾸면 그 id를 적은 ADR도 고친다.

## Frontmatter (필수)
모든 architecture 문서는 YAML frontmatter를 단다(형식 권위: [`template.md`](template.md)). 필드: `id` · `title` · `category`(=architecture) · `status`(**living / superseded / deprecated**) · `platforms`(=android) · `verified`(코드 대조일) · `related_spec` · `related_adr` · `related_architecture` · `related_code`(심볼명, 라인번호 금지) · `tags`.
