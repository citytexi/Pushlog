# CI Gradle 캐시 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** `develop` push에서 `setup-gradle` 캐시를 채워 PR CI가 캐시에서 시작하게 하고, 옛 캐시 정리와 수동 비우기를 더한다.

**Architecture:** `test.yml`·`build-debug.yml`에 `develop` push 트리거와 캐시 정리 잡을 더한다. 정리 로직은 `.github/scripts/gradle_cache/prune.py` 하나에 두고 정리 잡과 수동 비우기 워크플로가 같이 쓴다. configuration cache 암호화 키는 composite action 입력으로 넘긴다.

**Tech Stack:** GitHub Actions, `gradle/actions/setup-gradle` v4.4.4, Python 3 표준 라이브러리 + `gh` CLI, `unittest`

**Spec:** `docs/superpowers/specs/2026-12-02-ci-gradle-cache-design.md`

## Global Constraints

- PR 런은 캐시 읽기 전용 그대로 둔다(`setup-gradle` 기본값을 바꾸지 않는다).
- 캐시 만료 기간은 GitHub 기본(7일)을 쓴다. 기간 기준 삭제를 넣지 않는다.
- `ui-diff.yml`에는 시크릿을 넘기지 않는다.
- 액션은 지금처럼 커밋 SHA로 고정한다. 새 서드파티 액션을 넣지 않는다.
- 문서만 바꾼 PR은 지금처럼 빌드 스텝을 건너뛴다.
- 주석·문서는 한국어, 식별자는 영어.

## Review Focus

- 키 끝에 40자리 SHA가 없는 캐시(`setup-gradle` 추출 항목 등) → 정리 대상이 아니다. Task 1 테스트로 고정.
- 같은 그룹에 `created_at`이 같은 캐시 두 개 → 하나만 남는다(id 큰 쪽). Task 1 테스트로 고정.
- `develop`이 아닌 ref의 캐시 → 정리 잡이 건드리지 않는다. Task 1 테스트로 고정.
- `GRADLE_ENCRYPTION_KEY` 미등록 → 잡이 실패하지 않고 configuration cache만 저장되지 않는다. Task 2에서 빈 입력일 때 `cache-encryption-key`를 넘기지 않는지 확인.
- push 런에서 `concurrency` 그룹이 PR 번호 없이 `test-`로 겹침 → `github.ref`로 대체. Task 2.

---

### Task 1: 캐시 정리 스크립트

**Files:**
- Create: `.github/scripts/gradle_cache/prune.py`
- Test: `.github/scripts/gradle_cache/test_prune.py`

**Interfaces:**
- Produces:
  - `select_superseded(caches: list[dict], ref: str) -> list[dict]` — `ref`가 같은 캐시 중, 키에서 끝의 `-<40자리 hex>`를 뗀 접두사가 같은 그룹마다 최신(`created_at`, 같으면 `id` 큰 쪽) 하나만 남기고 나머지를 돌려준다. 접미사가 없는 키는 돌려주지 않는다.
  - CLI: `python3 .github/scripts/gradle_cache/prune.py --repo <owner/name> (--ref <ref> | --all) [--dry-run]`. `--ref`는 `select_superseded` 결과를, `--all`은 저장소의 모든 캐시를 지운다. 목록: `gh api --paginate "repos/<repo>/actions/caches?per_page=100" --jq '.actions_caches[]'`, 삭제: `gh api -X DELETE repos/<repo>/actions/caches/<id>`. `--repo`는 `ui_diff/prune.py`의 `REPO_RE`로 검증한다. 출력은 지운(또는 dry-run 대상) 키 한 줄씩.

- [ ] **Step 1: 실패하는 테스트 작성** — `test_prune.py`(`unittest`, `ui_diff/test_prune.py` 형식):
  - `test_keeps_newest_per_prefix`: `gradle-home-v1|Linux-X64|unit-test[abc]-<sha1>`(1일), `...-<sha2>`(2일) → 1일 것만 반환
  - `test_ignores_keys_without_sha_suffix`: `gradle-dependencies-v1-deadbeef` 두 개 → `[]`
  - `test_ignores_other_refs`: `refs/pull/5/merge` 캐시 → `[]`
  - `test_tie_breaks_by_id`: `created_at` 같은 두 캐시 → id 작은 쪽 반환
  - `test_groups_are_independent`: `unit-test`·`build-debug` 그룹 각 1개 → `[]`
- [ ] **Step 2: 실패 확인** — `python3 -m unittest discover -s .github/scripts/gradle_cache -p 'test_*.py'` → ImportError/FAIL
- [ ] **Step 3: `select_superseded`와 CLI 구현**
- [ ] **Step 4: 통과 확인** — 같은 명령 → OK. `python3 .github/scripts/gradle_cache/prune.py --repo citytexi/Pushlog --all --dry-run` → 오류 없이 종료(지금은 캐시가 없어 출력 없음)
- [ ] **Step 5: 커밋** — `ci: Gradle 캐시 정리 스크립트 추가`

### Task 2: `develop` push 캐시 채우기와 정리 잡

**Files:**
- Modify: `.github/actions/setup-android-build/action.yml`
- Modify: `.github/workflows/test.yml`
- Modify: `.github/workflows/build-debug.yml`

**Interfaces:**
- Consumes: Task 1 CLI `--repo "$GITHUB_REPOSITORY" --ref refs/heads/develop`
- Produces: composite 입력 `cache-encryption-key`(선택, 기본 `""`)

- [ ] **Step 1: composite 입력 추가** — `inputs.cache-encryption-key`를 받아 `setup-gradle`의 `cache-encryption-key`로 넘긴다. 빈 값이면 `setup-gradle`이 configuration cache 저장을 건너뛰는 기본 동작이다(별도 분기 불필요, 빈 문자열 그대로 전달).
- [ ] **Step 2: `test.yml` 수정**
  - `on.push.branches: [ develop ]` 추가
  - `concurrency.group: test-${{ github.event.pull_request.number || github.ref }}`
  - `changes` 스텝에 `if: github.event_name == 'pull_request'`, 이후 스텝 조건을 `steps.changes.outputs.code != 'false'`로(`build-debug.yml`과 같은 방식)
  - setup 스텝에 `with: cache-encryption-key: ${{ secrets.GRADLE_ENCRYPTION_KEY }}`
  - 잡 `prune-cache` 추가: `needs: unit-test`, `if: github.event_name == 'push' && !cancelled()`, `permissions: actions: write, contents: read`, checkout 후 Task 1 unittest 실행, 이어서 `prune.py --repo "$GITHUB_REPOSITORY" --ref refs/heads/develop`(`GH_TOKEN: ${{ github.token }}`)
- [ ] **Step 3: `build-debug.yml` 수정** — `push: branches: [ develop ]` 추가, setup 스텝에 같은 `cache-encryption-key`, 같은 `prune-cache` 잡(`needs: build-debug`). 워크플로 단위 `permissions`는 그대로 두고 잡 단위로만 `actions: write`를 준다.
- [ ] **Step 4: 검증** — `actionlint .github/workflows/*.yml` → 출력 없음
- [ ] **Step 5: 커밋** — `ci: develop push에서 Gradle 캐시를 채우고 옛 캐시를 정리`

### Task 3: 수동 비우기 워크플로

**Files:**
- Create: `.github/workflows/gradle-cache-purge.yml`

**Interfaces:**
- Consumes: Task 1 CLI `--all [--dry-run]`

- [ ] **Step 1: 워크플로 작성** — `ui-snapshots-prune.yml` 형식. `workflow_dispatch` + `dry_run` boolean(기본 false), `permissions: actions: write, contents: read`, `concurrency: gradle-cache-purge`(cancel false), `timeout-minutes: 10`, checkout(`persist-credentials: false`) 후 `prune.py --repo "$GITHUB_REPOSITORY" --all` (+ `--dry-run`).
- [ ] **Step 2: 검증** — `actionlint .github/workflows/gradle-cache-purge.yml` → 출력 없음
- [ ] **Step 3: 커밋** — `ci: Gradle 캐시 수동 비우기 워크플로 추가`

### Task 4: 문서와 최종 검증

**Files:**
- Modify: `docs/architecture/build-and-release.md` (`## 검증` 뒤에 `## CI 캐시` 절)
- Add: 스펙·계획 문서

- [ ] **Step 1: `## CI 캐시` 작성** — 코드로 알 수 없는 것만: PR은 읽기만 하고 `develop` push가 채운다는 이유, `GRADLE_ENCRYPTION_KEY` 등록 명령(`gh secret set GRADLE_ENCRYPTION_KEY --body "$(openssl rand -base64 16)"`)과 없을 때 동작, 만료는 GitHub 기본 7일을 쓰는 이유(3일이면 머지가 뜸할 때 마지막 캐시까지 사라짐), 캐시가 의심되면 `gradle-cache-purge`를 돌린다는 것.
- [ ] **Step 2: 링크 검사** — `python3 docs/script/check_links.py docs` → 0건
- [ ] **Step 3: 전체 검증** — `./gradlew verifyStarter` → BUILD SUCCESSFUL
- [ ] **Step 4: 커밋** — `docs: CI Gradle 캐시 동작과 설계 문서 추가`
