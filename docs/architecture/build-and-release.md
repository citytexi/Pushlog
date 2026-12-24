---
id: build-and-release
title: 빌드·검증·버전·release 서명
category: architecture
status: living
platforms: android
verified: 2026-11-14
related_spec:
related_adr: [ADR-0002, ADR-0012]
related_architecture:
related_code: [AndroidConfig, configureAndroidApplication]
tags: [architecture, build]
---

# 빌드·검증·버전·release 서명

> 빌드 로직을 convention plugin과 version catalog로 모은 이유는 [ADR-0002](../adr/0002-convention-plugins-version-catalog.md), 프리뷰 스크린샷을 완료 게이트에서만 돌리는 이유는 [ADR-0012](../adr/0012-preview-app-and-preview-screenshots.md)가 다룬다.

## 검증

변경을 끝내기 전에 반드시 실행한다.

```bash
./gradlew verifyStarter
```

문서만 바꾼 변경은 `verifyStarter`를 돌리지 않고 아래 둘을 돌린다. 바뀐 파일이 모두 `docs/`, `wiki/` 아래이거나 `*.md`일 때만 해당한다. CI도 같은 범위(`.github/actions/detect-code-changes`)에서 빌드를 건너뛴다.

```bash
python3 docs/script/check_links.py docs
python3 wiki/script/lint.py
```

Gradle task는 두 개다. 모듈에 없는 task는 건너뛴다.

- `testStarter`: 작업 중 자주 돌리는 빠른 검사. CI의 `test` workflow가 이것을 돌린다.
  - Android: `testDebugUnitTest`, `assembleDebugAndroidTest`(컴파일만)
  - JVM: `test` (`:konsist` 포함, 아키텍처 규칙)
  - `build-logic`: `:convention:test` (`ModuleRulesTest`)
  - 전체: `detekt`, `ktlintCheck`
- `verifyStarter`: 끝내기 전의 완료 게이트. `testStarter` 전부에 더해 Android 모듈의 `assembleDebug`, `assembleRelease`, `recordRoborazziDebug`를 실행한다. `:app-preview`는 debug 전용이라 release 변형이 없어 `assembleRelease`에서 빠진다.

`recordRoborazziDebug`는 직접 쓴 스크린샷 테스트와 함께 `@Preview` 자동 캡처(Roborazzi가 만드는 생성 테스트)도 돌린다. 생성 테스트는 실행 그래프에 Roborazzi 기록·비교 태스크(`record`/`compare`/`verify`/`verifyAndRecord` + `Roborazzi<Variant>`)가 있을 때만 돈다. 그래서 `verifyStarter`와 CI `ui-diff`에서는 돌고 `testStarter`와 CI `test`에서는 빠진다.

- 이유: 프리뷰 수에 비례해 느려지는 렌더를 빠른 검사에서 빼고, 렌더 오류는 완료 게이트에서 잡는다.
- 명령줄 태스크 이름이 아니라 실행 그래프로 판정한다. `verifyStarter`는 `recordRoborazziDebug`를 이름 없이 끌어오기 때문이다.
- 생성 테스트(`RoborazziPreviewParameterizedTests`)를 `testDebugUnitTest --tests`나 IDE에서 단독으로 돌리면 필터에 걸려 0건으로 통과한다. 프리뷰 렌더를 확인하려면 `./gradlew :<module>:recordRoborazziDebug`를 쓴다.
- Roborazzi 실행에서도 일반 단위 테스트는 함께 돈다. `verifyStarter`가 둘을 한 실행에 부르므로 어느 쪽도 뺄 수 없다. 그래서 UI diff CI에서 단위 테스트가 실패하면 그 모듈은 렌더 실패로 보고된다.

포맷 오류는 `./gradlew ktlintFormat`으로 고친다. 기준 스크린샷은 커밋하지 않는다.

Gradle configuration cache가 켜져 있다(`gradle.properties`). 빌드 스크립트에서 설정 시점에 파일이나 환경변수를 읽으면 캐시 오류가 날 수 있다.

## CI 캐시

CI는 `gradle/actions/setup-gradle`로 Gradle User Home(의존성, 로컬 build cache)과 configuration cache를 GitHub Actions 캐시에 둔다. 설계는 [CI Gradle 캐시 설계](../superpowers/specs/2026-12-02-ci-gradle-cache-design.md)에 있다.

- **저장은 `develop` push 런만 한다.** `setup-gradle`은 기본 브랜치 런에서만 캐시를 쓰고 PR 런은 읽기만 한다. 그래서 `test`·`build-debug`가 `develop` push에서도 돈다. 이 트리거를 빼면 캐시가 다시 비고 PR이 매번 처음부터 빌드한다.
- **configuration cache는 `GRADLE_ENCRYPTION_KEY` 시크릿이 있어야 저장된다.** 없어도 잡은 실패하지 않고 configuration cache만 빠진다. 등록: `gh secret set GRADLE_ENCRYPTION_KEY --body "$(openssl rand -base64 16)"`. `ui-diff`는 PR 코드를 시크릿 없이 돌리는 워크플로라 키를 넘기지 않는다.
- **옛 캐시는 `develop` 런 끝의 `prune-cache` 잡이 지운다.** 키 끝 커밋 SHA만 다른 캐시 중 최신 하나만 남긴다(`.github/scripts/gradle_cache/prune.py`).
- **빌드 잡이 실패하거나 취소된 `develop` 런은 옛 캐시를 지우지 않고, 그 런이 저장한 Gradle User Home 캐시를 지운다.** `setup-gradle`은 잡이 실패해도 캐시를 저장한다. 외부 오류(예: Maven Central `429`)로 초반에 실패한 런은 거의 빈 캐시를 남기고, 그것이 최신이 되면 PR 런이 빈 캐시를 복원한다. 같은 SHA 키가 있으면 `setup-gradle`이 덮어쓰지 않아 재실행만으로는 고쳐지지 않는다. 지우고 나면 직전 정상 캐시가 다시 쓰인다.
- **만료는 GitHub 기본(7일 미사용 삭제, 10GB 초과 시 오래된 것부터)을 쓴다.** 더 줄이지 않는다. 머지가 며칠 없으면 마지막 캐시까지 사라져 다음 PR이 빈 상태에서 시작하기 때문이다.
- **캐시가 깨졌다고 의심되면** Actions에서 `Gradle cache purge`를 돌린다(`dry_run`으로 대상만 볼 수 있다). `gradle-`로 시작하는 캐시만 지운다. Robolectric jar 캐시도 여기에 든다. 다음 `develop` push가 다시 채운다.

테스트가 쓰는 Robolectric `android-all-instrumented` jar는 따로 캐시한다. Robolectric이 Maven Central에서 재시도 없이 받아 `429` 한 번에 테스트가 실패하기 때문이다. 설계는 [CI Robolectric jar 캐시 설계](../superpowers/specs/2026-12-24-robolectric-jar-cache-design.md)에 있다.

- **저장은 `develop` push의 `unit-test`만 한다.** 테스트 전에 `.github/scripts/robolectric_sdks/jars.txt`에 적힌 jar를 모두 받아 SHA-512가 맞을 때만 저장한다. 키는 이 목록 파일의 해시다. PR의 `unit-test`와 `render`는 읽기만 하고, 캐시가 없으면 Robolectric이 테스트 중에 받는다.
- **Robolectric 버전이나 테스트 SDK를 바꾸면 `jars.txt`를 고친다.** `unit-test` 오류가 알려 주는 대로 줄을 더하거나 고친다. 줄을 지울 때는 그 SDK를 쓰는 테스트가 없는지 먼저 확인한다. 목록만 바꾼 PR에서는 테스트가 `FROM-CACHE`여서 검사가 틀린 목록을 잡지 못할 수 있다.
- **jar 캐시가 깨졌다고 의심되면** 이 캐시만 지운다. `gh cache list --key gradle-robolectric-sdks-`로 키를 찾아 `gh cache delete <키>`로 지운다. 모든 Gradle 캐시를 함께 비우려면 `Gradle cache purge`를 돌린다.
- **받았는지는 `Report Robolectric SDK downloads` 단계의 로그로 본다.** `robolectric sdks: before=2 downloaded=0`은 있던 jar가 2개이고 테스트 중에 받은 것이 없다는 뜻이다. `downloaded=0`은 테스트가 실제로 실행됐을 때만 증거다. 테스트 태스크가 `FROM-CACHE`면 jar를 쓰지 않아 늘 0이다.

## 앱 버전

`versionCode`와 `versionName`은 `gradle/libs.versions.toml`의 `[versions]`에 있고 `AndroidConfig.kt#configureAndroidApplication`이 읽는다.

- `versionName` 형식은 `yyyy.MM.ddvNN`이다. 배포 날짜 + 같은 날 몇 번째 빌드인지(01부터). 예: `2026.11.13v01`.
- 배포할 때마다 `versionCode`를 1 올린다.
- 작업 PR은 `develop`에 squash로, release·hotfix·백머지 PR은 merge commit으로 머지한다. release·hotfix를 squash하면 `main`과 `develop`이 같은 변경을 다른 커밋으로 갖게 되어 백머지마다 충돌하고, 태그가 `develop` 이력에 없게 된다.
- `<versionName>` 태그는 머지 뒤 `main`의 머지 커밋에 단다.
- 릴리스·핫픽스 뒤에는 `main`에서 `chore/back-merge-<versionName>` 브랜치를 따서 `develop`에 merge commit으로 합친다. `main`을 head로 PR을 열면 head 브랜치 자동 삭제 설정이 `main`을 지우려 한다.
- 명령 순서는 `.claude/skills/git-flow/SKILL.md`의 릴리스·핫픽스·백머지 절, 머지와 이슈 정리는 `.claude/skills/merge-pr/SKILL.md`를 따른다.

## release 서명

`release`는 아래 4개 값이 모두 있으면 해당 키스토어로 서명한다. 하나도 없으면 debug 키로 서명하고, `assembleRelease`/`bundleRelease`를 실행할 때 경고를 출력한다(그 빌드는 업로드하지 않는다). 일부만 있으면 빠진 키 이름을 알려 주며 빌드가 실패한다. 값은 루트 `local.properties`와 환경변수에서 읽고, 둘 다 있으면 `local.properties`가 우선한다.

| 이름 | 의미 |
|---|---|
| `STARTER_KEYSTORE_PATH` | 키스토어 파일 경로(프로젝트 루트 기준) |
| `STARTER_KEYSTORE_PASSWORD` | 키스토어 비밀번호 |
| `STARTER_KEY_ALIAS` | 키 alias |
| `STARTER_KEY_PASSWORD` | 키 비밀번호 |
