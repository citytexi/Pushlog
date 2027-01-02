# Pushlog

Claude Code가 이 프로젝트에서 지킬 규칙이다. 매 세션 읽히므로 모든 작업에 걸리는 것만 둔다.
작업별 세부 규칙은 그 작업을 할 때만 읽힌다: 아래 라우팅 표의 문서, 경로가 맞을 때 붙는 `.claude/rules/`, 요청이 맞을 때 부르는 `.claude/skills/`.

- 앱: Pushlog — 서버 없이 기기 안에서 푸시 알림을 수집·저장·분류·정리하는 Android 앱
- 패키지 루트: `com.citytexi.pushlog`, 클래스 접두사: `Pushlog`
- 스택: Kotlin, Compose, Hilt, Room, DataStore, Navigation 3

## 언어

- 사용자 응답, 이 레포의 문서(`docs/`, `wiki/`, 이슈·PR 본문): **한국어**
- 코드, 식별자, 파일명: **영어**
- PR 제목, 커밋 메시지 제목: `type: 한국어 설명` (예: `docs: 위키 골격 추가`). 커밋 본문에 `의도:` 줄이 필수고 `배경:`, `버린 안:`은 선택이다. 형식과 예외는 `git-flow` 스킬의 `Message format`을 따른다.
- `SKILL.md`는 본문을 한국어로 쓴다. 프론트매터와 헤딩은 영어로 쓰고, `description`에는 사용자가 쓸 한국어 표현을 함께 넣는다. 영어로 쓴 기존 `wiki-*` 스킬은 그대로 둔다.

## 작업별 진입점

작업 전에 해당 문서를 읽거나 스킬을 부른다. 문서 전체 지도는 [`docs/index.md`](docs/index.md)다.

| 작업 | 먼저 읽을 것 |
|---|---|
| 이슈 하나를 PR까지 진행, 끊긴 이슈 이어서 진행 | `work-issue` 스킬 |
| 다음에 할 이슈 추천, 새 세션용 프롬프트 | `next-work` 스킬 |
| 이슈 생성·분할·연결(하위 이슈, 블로킹) | `create-issue` 스킬 |
| 브랜치, 커밋, PR, 릴리스, 핫픽스, 태그 | `git-flow` 스킬 |
| PR 머지, 머지 뒤 이슈 현행화 | `merge-pr` 스킬 |
| 모듈 추가, 의존 변경, 클래스 이름 | [`docs/architecture/module-structure.md`](docs/architecture/module-structure.md) |
| 화면(ViewModel·Route·Screen), 화면 이동 | [`docs/architecture/state-management.md`](docs/architecture/state-management.md), [`docs/architecture/adding-feature.md`](docs/architecture/adding-feature.md), [`docs/architecture/navigation-flow.md`](docs/architecture/navigation-flow.md) |
| Repository·UseCase·오류 처리, Hilt 바인딩 | [`docs/architecture/data-flow.md`](docs/architecture/data-flow.md), [`docs/architecture/dependency-injection.md`](docs/architecture/dependency-injection.md) |
| Room, DataStore, `SecureStore` | [`docs/architecture/data-layer/`](docs/architecture/data-layer/README.md)(작업별 문서 표) |
| 빌드, 검증, 버전, 배포, 서명 | [`docs/architecture/build-and-release.md`](docs/architecture/build-and-release.md) |
| 디자인 시스템 토큰·컴포넌트, 미리보기 앱 | [`docs/architecture/design-system/`](docs/architecture/design-system/README.md)(작업별 문서 표), [미리보기 앱](docs/architecture/design-system/preview.md#미리보기-앱) |
| Kotlin 주석·KDoc | [`docs/code-conventions.md`](docs/code-conventions.md) |
| `docs/`, `wiki/` 문서 편집 | `.claude/rules/docs-and-wiki.md` (해당 경로를 열면 붙는다) |
| 제품 스펙·기획 판단 | [`wiki/CLAUDE.md`](wiki/CLAUDE.md)를 먼저 읽고 `python3 wiki/script/route.py --intent <의도>`로 시작 |
| 구조 결정을 새로 하거나 바꿈(모듈, 라이브러리, 계층 규칙, 저장소, 화면 이동 방식) | [`docs/adr/README.md`](docs/adr/README.md)에서 기존 결정을 찾고 `propose-doc-update` 스킬. 문서는 제안만 하고 사용자가 받아들이면 쓴다 |
| 앱 전체 설계 | [`docs/superpowers/specs/2026-11-13-pushlog-design.md`](docs/superpowers/specs/2026-11-13-pushlog-design.md) |

구현·리뷰를 서브에이전트에 맡길 때는 `docs/code-conventions.md`와 이 파일의 금지 사항을 브리프에 링크한다.

## 검증

변경을 끝내기 전에 반드시 실행한다.

```bash
./gradlew verifyStarter
```

문서만 바꾼 변경은 `verifyStarter`를 돌리지 않고 아래 둘을 돌린다. 바뀐 파일이 모두 `docs/`, `wiki/` 아래이거나 `*.md`일 때만 해당한다. CI의 `.github/actions/detect-code-changes`와 같은 범위다.

```bash
python3 docs/script/check_links.py docs
python3 wiki/script/lint.py
```

작업 중에는 `./gradlew testStarter`(유닛 테스트, Konsist, `ModuleRulesTest`, detekt, ktlint)를 돌린다. 포맷 오류는 `./gradlew ktlintFormat`으로 고친다. `verifyStarter`가 도는 동안 같은 체크아웃에서 다른 Gradle 작업을 돌리지 않는다. 테스트 결과 파일이 겹쳐 검증이 실패한다. 상세는 [`build-and-release.md`](docs/architecture/build-and-release.md).

## 금지 사항

모듈·계층 경계 규칙(`feature`·`domain`·ViewModel)은 `.claude/rules/layer-boundaries.md`에 있고, 해당 모듈 파일을 열면 붙는다. `ModuleRules`와 Konsist가 빌드에서도 막는다.

- `ModuleRules`나 Konsist 테스트를 약화하거나 삭제하지 않는다. 규칙이 막으면 구조를 고친다.
- `@Suppress`, detekt baseline, ktlint 비활성화로 검사를 우회하지 않는다. 이유 없이 린트가 통과한 것처럼 보이게 된다.
- 비밀값(토큰, 키스토어 비밀번호, API 키)을 코드, `gradle.properties`, 커밋에 넣지 않는다. 키스토어 값은 `local.properties` 또는 환경변수로만 준다.
- 토큰 같은 민감 값을 평문 DataStore나 SharedPreferences에 저장하지 않는다. `SecureStore`를 쓴다.
- 기준 스크린샷과 `local.properties`, 키스토어 파일을 커밋하지 않는다.
- `verifyStarter`를 건너뛰고 완료를 선언하지 않는다. 일부 모듈만 돌려서는 모듈 간 규칙 위반을 놓친다. 문서만 바꾼 변경은 예외이며 `검증` 절의 문서 검사를 돌린다.
- 알림 원문·발신자·대화방 이름을 로그, 예외 메시지, Crashlytics, Analytics에 넣지 않는다. 사용자 약속은 "알림 내용은 폰 밖으로 나가지 않는다"이다.
- 수정 전 코드와 비교하거나 코드를 일부러 망가뜨려 볼 때 `git stash`, `git checkout -- .`, `git restore .`을 쓰지 않는다. 커밋하지 않은 다른 변경까지 치우거나 지운다. 먼저 작업 브랜치에 커밋하고, 해당 경로만 바꿨다가 되돌린다. 명령은 `.claude/skills/git-flow/SKILL.md`의 `Compare with old or broken code` 절에 있다.
- `main`이나 `develop`에 직접 커밋·푸시하지 않는다. 모든 변경은 작업 브랜치에서 PR로 들어간다.
