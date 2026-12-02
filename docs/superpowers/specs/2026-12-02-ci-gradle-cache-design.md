# CI Gradle 캐시 설계

이슈: #61

## 의도

PR CI(`test` 약 6.5분, `build-debug` 약 5분, `UI diff` 약 6분)가 매번 빈 상태에서 빌드한다.
`setup-gradle`은 기본 브랜치(`develop`) 런에서만 캐시를 저장하고 PR 런은 읽기만 하는데(`cache-read-only: true`),
`develop` push로 도는 워크플로가 없어 캐시가 한 번도 저장되지 않았다. 캐시를 채우는 경로를 만들어 PR CI 시간을 줄인다.

## 목표

- PR 런이 `develop` 캐시(Gradle User Home, 로컬 build cache, configuration cache)를 받아 시작한다.
- 캐시 저장소에는 `develop`의 최신 캐시 세트만 남는다.
- 깨진 캐시를 손으로 비울 수 있다.

## 비목표

- 원격 build cache 서버(Develocity, 자체 서버) 도입
- `build-debug`와 `test` 잡 통합. 캐시가 채워지면 중복 컴파일 비용이 작고, 빌드 결과를 따로 빨리 보는 편이 낫다.
- 캐시 만료 기간 변경. GitHub 기본(7일 미사용 삭제, 10GB 초과 시 LRU)을 그대로 쓴다. 3일로 줄이면 머지가 뜸할 때 마지막 캐시까지 사라져 다음 PR이 다시 빈 상태가 되므로 하지 않는다.

## 안티 목표

- PR 코드가 캐시를 써서 다른 PR·`develop`에 영향을 주는 것. PR 런은 지금처럼 읽기 전용으로 둔다.
- 문서만 바꾼 PR의 빠른 통과(`detect-code-changes`)가 깨지는 것.

## 접근

| 안 | 내용 | 판단 |
|---|---|---|
| A. `develop`에서 캐시를 채우고 PR이 읽는다 | `develop` push에서 `test`·`build-debug`를 돌려 `setup-gradle`이 캐시를 저장한다 | **채택.** 기존 구성에 트리거만 더하면 되고 외부 의존이 없다 |
| B. 원격 build cache | 잡끼리 실시간 공유 | 서버 운영·비용이 혼자 쓰는 저장소에 과하다 |
| C. 컴파일 잡 + artifact 전달 | 한 번 컴파일하고 산출물을 넘긴다 | Gradle이 옮긴 `build/`를 up-to-date로 보지 않는 경우가 많아 깨지기 쉽다 |

## 정한 것

1. **캐시 채우기**: `test.yml`, `build-debug.yml`에 `push: branches: [develop]`를 더한다. push 이벤트에서는 PR 파일 목록 API가 없으므로 `detect-code-changes`를 건너뛰고 항상 빌드한다. 잡 이름이 PR과 같아 `setup-gradle` 캐시 키가 그대로 맞는다.
2. **configuration cache**: `setup-gradle`에 `cache-encryption-key: ${{ secrets.GRADLE_ENCRYPTION_KEY }}`를 준다. 시크릿은 사용자가 등록한다(`openssl rand -base64 16`). 시크릿이 없으면 configuration cache만 저장되지 않고 나머지는 동작한다.
3. **옛 캐시 정리**: `develop` 런이 캐시를 저장한 뒤 `refs/heads/develop`의 같은 키 접두사 캐시 중 최신 것만 남기고 지운다. `setup-gradle`은 post 스텝에서 저장하므로, 정리는 같은 워크플로의 후속 잡(`needs`)이 `actions: write` 권한으로 한다.
4. **수동 비우기**: `gradle-cache-purge.yml`(`workflow_dispatch`, `dry_run` 입력)을 추가해 저장소의 Gradle 캐시를 지운다. `ui-snapshots-prune.yml`과 같은 형식이다.
5. **문서**: `docs/architecture/build-and-release.md`에 캐시 동작, 시크릿, 수동 비우기 방법을 적는다.

## 빌더에게 맡기는 것

- 옛 캐시를 고르는 키 접두사 규칙(`setup-gradle` v4 키 형식 확인 후)
- 정리 스크립트를 인라인 셸로 둘지 `.github/scripts/`로 뺄지
- push 런에서 `test-reporter`·리포트 업로드를 그대로 둘지

## 검증

- 머지 뒤 `develop` 런에서 `gh cache list`에 캐시가 생기는지 본다.
- 다음 PR 로그에 `Gradle User Home cache restored`와 configuration cache 재사용이 찍히고, 잡 시간이 줄었는지 본다.
