# CI Robolectric jar 캐시 Implementation Plan

이슈: #104

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** CI의 `unit-test`와 `render`가 Robolectric의 `android-all-instrumented` jar를 캐시에서 읽게 한다.

**Architecture:** 필요한 jar의 버전과 SHA-512를 `jars.txt`에 적고 그 해시를 캐시 키로 쓴다. `setup-android-build`가 복원과 검증을 하고, `develop` push의 `unit-test`만 없는 jar를 받아 저장한다. 테스트 뒤에는 `sdks.py report`가 받은 jar와 목록 누락을 알린다.

**Tech Stack:** GitHub Actions(composite action, `actions/cache` v5.1.0), Python 3 표준 라이브러리, `unittest`

**Spec:** [`docs/superpowers/specs/2026-12-24-robolectric-jar-cache-design.md`](../specs/2026-12-24-robolectric-jar-cache-design.md). 출력 문구, YAML 단계, 재시도 값은 스펙에 적힌 것을 글자 그대로 쓴다.

## Global Constraints

- 저장은 `develop` push 런만 한다. PR 런은 읽기만 한다. `ui-diff.yml`에 시크릿, 권한, 저장 단계, 받기 단계를 더하지 않는다.
- `actions/cache/restore`와 `actions/cache/save`는 `caa296126883cff596d87d8935842f9db880ef25 # v5.1.0`으로 고정한다. `restore-keys`는 쓰지 않는다.
- 스크립트는 Python 표준 라이브러리만 쓰고 Python 3.12에서 동작해야 한다. 테스트는 네트워크와 실제 대기를 쓰지 않는다.
- `build-debug.yml`과 `prune.py`의 동작은 바꾸지 않는다.
- 주석과 사용자에게 보이는 문구는 `.github/scripts/gradle_cache`처럼 한국어로, 코드 식별자는 영어로 쓴다. `docs/code-conventions.md`와 `CLAUDE.md`의 금지 사항을 지킨다.
- 커밋은 `git-flow` 스킬의 `Message format`을 따른다. `의도:` 줄이 필수다. 끝에 `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`을 둔다.
- 하지 않는 것: 푸시, `adb`, `git stash`, rebase, 강제 푸시, `./gradlew --stop`, `gradle-cache-purge.yml` 실행, 다른 워크트리와 메인 체크아웃 접근. 다른 워크트리의 프로세스도 종료하지 않는다. Gradle 검증은 팀장이 한다.
- 명령은 짧게 나누고 zsh 전용 문법을 쓰지 않는다. 디스크가 부족하면 파일을 지우지 말고 멈춘다.
- 멈출 조건: 비교 규칙으로 갈리지 않는 선택, 이슈와 스펙에 답이 없는 제품 동작, ADR을 쓰거나 바꿔야 함, 되돌리기 어려운 작업, 알림 내용이 기기 밖이나 로그로 나갈 수 있음, `ModuleRules`나 Konsist 변경, 새 라이브러리나 모듈, 릴리스·핫픽스·버전 변경. 닿으면 정하지 않고 보고한다.

## Review Focus

- `Content-Length`가 없는 응답: 크기 검사를 건너뛰고 SHA-512로만 판단한다(Task 2).
- 이전 실행이 남긴 `.part`: 이어 쓰지 않고 처음부터 덮어쓴다(Task 2).
- 지난 날짜나 음수인 `Retry-After`: 기본 대기를 쓴다. 음수로 대기하지 않는다(Task 2).
- 첫 jar는 받고 둘째에서 실패: 첫 jar는 남고 스냅샷에 들어 있어 `report`가 Robolectric이 받은 것으로 세지 않는다(Task 2).
- 복원된 폴더에 pom과 `.sha512`만 있고 jar가 없음: 있는 것으로 세지 않는다(Task 1).

---

### Task 1: 목록, `verify`, `report`

**Files:**
- Create: `.github/scripts/robolectric_sdks/jars.txt`
- Create: `.github/scripts/robolectric_sdks/sdks.py`
- Test: `.github/scripts/robolectric_sdks/test_sdks.py`

**Interfaces:**
- Produces:
  - `class ListError(Exception)`
  - `parse_list(text: str) -> dict[str, str]`: 버전에서 SHA-512로. 파일에 적힌 순서를 지킨다
  - `jar_path(root: Path, version: str) -> Path`
  - `sha512_of(path: Path) -> str`: 나눠 읽는다
  - `installed(root: Path) -> set[str]`
  - `write_snapshot(root: Path, snapshot: Path) -> None`
  - `verify(root: Path, snapshot: Path, jars: dict[str, str]) -> int`
  - `report(root: Path, snapshot: Path, jars: dict[str, str]) -> int`
  - `main(argv: list[str] | None = None) -> int`: `<verify|fetch|report> --dir --snapshot [--list]`

- [ ] **Step 1: `jars.txt`를 쓴다.** 스펙의 두 줄을 그대로 옮기고, 위에 `#` 주석으로 고치는 때와 `unit-test` 오류가 고칠 줄을 알려 준다는 것을 적는다.

- [ ] **Step 2: 실패하는 테스트를 쓴다.** `sys.path` 처리는 `test_prune.py`를 따른다. 표준 출력은 `contextlib.redirect_stdout`으로 잡는다. 도우미 `put(root, version, data: bytes)`는 `jar_path`에 파일을 만든다.

| 테스트 | 확인 |
|---|---|
| `test_parse_ignores_comments_and_blank_lines` | 주석, 빈 줄, 항목 2개에서 항목 2개만 순서대로 |
| `test_parse_rejects_malformed_lines` | `subTest`로 칸 1개, 칸 3개, 버전 `a/b`, 127자리, 대문자 해시, 중복 버전, 항목 없음. 모두 `ListError`. 줄이 있는 오류에는 줄 번호가 있다 |
| `test_repository_list_is_valid` | 저장소의 `jars.txt`가 읽히고 비어 있지 않다. 버전은 고정하지 않는다 |
| `test_installed_counts_only_jars` | pom, `.jar.sha512`, `.jar.part`만 있는 버전은 빠진다. 폴더가 없으면 빈 집합 |
| `test_verify_removes_only_mismatched_jar` | 0을 돌려주고, 맞는 jar는 남고 틀린 jar는 없어지며, 스냅샷은 맞는 버전 한 줄, 출력에 `robolectric sdks: verified=1/2 removed=1`과 `::warning::SHA-512가 목록과 달라 지웠다: <버전>` |
| `test_verify_without_directory` | 0, 빈 스냅샷, `verified=0/2 removed=0` |
| `test_report_nothing_downloaded` | 0, `robolectric sdks: before=1 downloaded=0` |
| `test_report_listed_download` | 0, `downloaded=1`과 `robolectric sdks: downloaded <버전>` |
| `test_report_listed_download_with_wrong_hash` | 1, `이 줄로 고친다: <버전> <받은 jar의 SHA-512>` |
| `test_report_unlisted_jar` | 1, `이 줄을 더한다: <버전> <SHA-512>`. 스냅샷에 이미 있던 목록 밖 jar도 같다 |
| `test_report_shows_every_error` | 목록 밖 jar와 해시가 다른 jar가 함께 있으면 `::error`가 2개 |
| `test_main_returns_2` | `subTest`로 잘못된 목록, 없는 목록 파일, `report`에서 없는 스냅샷. 이유가 표준 오류에 있다 |

- [ ] **Step 3: 실패를 확인한다.**

Run: `python3 -m unittest discover -s .github/scripts/robolectric_sdks -p 'test_*.py'`
Expected: `ModuleNotFoundError: No module named 'sdks'`

- [ ] **Step 4: `sdks.py`에 위 함수를 구현한다.** 모듈 설명에는 세 명령이 하는 일과, Robolectric이 있는 jar를 검증하지 않아 여기서 검증한다는 이유를 적는다. `--dir`은 `Path(...).expanduser()`로 푼다. `argparse`의 인자 오류는 이미 종료 코드 2다. 모든 출력은 `flush=True`로 한다. `fetch` 하위 명령은 Task 2에서 더한다.

- [ ] **Step 5: 통과를 확인한다.** Step 3의 명령. Expected: `OK`

- [ ] **Step 6: 커밋한다.** `ci: Robolectric jar 목록과 검증 스크립트 추가`

### Task 2: `fetch`

**Files:**
- Modify: `.github/scripts/robolectric_sdks/sdks.py`
- Test: `.github/scripts/robolectric_sdks/test_sdks.py`

**Interfaces:**
- Consumes: Task 1의 함수 전부
- Produces:
  - `BASE_URL = "https://repo1.maven.org/maven2/org/robolectric/android-all-instrumented"`
  - `retry_wait(attempt: int, retry_after: str | None, now: datetime) -> float | None`: `attempt`는 방금 실패한 시도 번호(1부터). 60초를 넘으면 `None`이고 재시도하지 않는다
  - `fetch(root: Path, snapshot: Path, jars: dict[str, str], *, open_url=urllib.request.urlopen, sleep=time.sleep) -> int`. `open_url(url, timeout=30)`으로 부른다

- [ ] **Step 1: 실패하는 테스트를 쓴다.** 가짜 `open_url`은 준비한 결과를 차례로 돌려주거나 던지고, 받은 URL을 기록한다. 응답은 `read(n)`, `headers.get`, `with`를 지원한다. 가짜 `sleep`은 받은 값을 기록한다.

| 테스트 | 확인 |
|---|---|
| `test_fetch_downloads_only_missing` | 요청 1번, URL이 `<BASE_URL>/<버전>/android-all-instrumented-<버전>.jar`, 0, `.part` 없음, 스냅샷에 두 버전, `robolectric sdks: fetched=1 present=2/2` |
| `test_fetch_replaces_corrupted_jar` | 틀린 jar가 있으면 지우고 다시 받아 0 |
| `test_fetch_retries_transient_failures` | `subTest`로 HTTP 408, 429, 503, `URLError`, `TimeoutError`, `http.client.IncompleteRead`, `Content-Length`보다 짧은 응답. 그다음 정상 응답이면 0, 대기 `[5]`, `robolectric sdks: retry <버전> attempt=2/5 wait=5s reason=` |
| `test_fetch_gives_up_after_five_attempts` | 429 다섯 번이면 1, 요청 5번, 대기 `[5, 10, 20, 40]`, `::warning::` 있음, `::error` 없음 |
| `test_fetch_stops_on_permanent_failure` | `subTest`로 404와 해시 불일치. 1, 요청 1번, 대기 없음, `::error file=` 있음, 최종 경로와 `.part` 없음 |
| `test_fetch_does_not_blame_list_for_other_failures` | `subTest`로 HTTP 403과 응답의 `read` 밖에서 난 로컬 `OSError`(`.part` 자리에 폴더를 만들어 쓰기를 막는다). 1, 요청 1번 이하, 대기 없음, `::warning::` 있음, `::error` 없음 |
| `test_fetch_keeps_earlier_jar_on_failure` | 첫 jar 성공, 둘째 404면 1, 첫 jar와 스냅샷의 첫 버전이 남고 `present=1/2` |
| `test_fetch_without_content_length` | 헤더가 없어도 해시가 맞으면 0 |
| `test_fetch_overwrites_stale_part` | `.part`에 옛 내용이 있어도 0이고 해시가 맞는다 |
| `test_retry_wait` | `(1, None)`→5, `(4, None)`→40, `(1, "30")`→30, `(3, "7")`→20, `(1, "61")`→`None`, 45초 뒤 HTTP 날짜→45, 지난 날짜→5, `"-3"`→5, `"abc"`→5 |

- [ ] **Step 2: 실패를 확인한다.** Task 1의 명령. Expected: `ImportError` 또는 `AttributeError`

- [ ] **Step 3: `fetch`와 `retry_wait`를 구현하고 `main`에 연결한다.** 처리 표, 문구, 순서는 스펙의 `fetch`를 따른다. HTTP 날짜는 `email.utils.parsedate_to_datetime`으로 읽는다. `HTTPError`는 `URLError`의 하위 클래스이므로 먼저 잡는다. `URLError`와 `TimeoutError`는 `OSError`의 하위 클래스다. 네트워크 읽기와 파일 쓰기의 예외를 나눠 잡아, 로컬 파일 오류를 재시도하지 않는다. `.part`는 `finally`에서 지운다. `finally`의 삭제 실패가 결과를 바꾸지 않게 한다.

- [ ] **Step 4: 통과를 확인한다.** Expected: `OK`

- [ ] **Step 5: 실제 주소로 한 번 확인한다.** 스크래치 폴더를 `--dir`로 주고 SDK 34 한 줄만 적은 목록을 `--list`로 준다. 저장소와 `~/.m2`에는 쓰지 않는다.

Expected: `robolectric sdks: fetched=1 present=1/1`, 종료 코드 0. 네트워크가 막히면 실패로 보지 말고 확인하지 못했다고 보고한다.

- [ ] **Step 6: 커밋한다.** `ci: Robolectric jar를 재시도하며 받는 명령 추가`

### Task 3: 액션과 워크플로

**Files:**
- Modify: `.github/actions/setup-android-build/action.yml`
- Modify: `.github/workflows/test.yml`
- Modify: `.github/workflows/ui-diff.yml`

**Interfaces:**
- Consumes: `sdks.py verify|fetch|report --dir --snapshot`
- Produces: 액션 입력 `robolectric-sdks`, 출력 `robolectric-sdks-key`, `robolectric-sdks-path`, `robolectric-sdks-snapshot`, `robolectric-sdks-cache-hit`

- [ ] **Step 1: `action.yml`에 스펙의 입력, 출력, 세 단계를 더한다.** 출력마다 `description`을 적는다. 주석으로 PR 런이 읽기만 하는 이유, `restore-keys`를 쓰지 않는 이유, 복원한 jar를 검증하는 이유를 적는다.

- [ ] **Step 2: `test.yml`을 스펙대로 고친다.** 단계 순서는 checkout, `changes`, `Test Robolectric SDK script`, setup(`id: setup`), `Fetch Robolectric SDKs`, `Save Robolectric SDKs`, `Test`, `Report Robolectric SDK downloads`, 기존 리포트 둘이다. `Test`와 리포트 단계, `prune-cache` 잡은 바꾸지 않는다.

- [ ] **Step 3: `ui-diff.yml`을 스펙대로 고친다.** `paths` 한 줄, setup의 `id`와 입력, `Render head` 바로 뒤의 확인 단계다.

- [ ] **Step 4: 문법을 확인한다.**

Run: `ruby -ryaml -e 'ARGV.each { |f| YAML.load_file(f); puts "ok #{f}" }' .github/actions/setup-android-build/action.yml .github/workflows/test.yml .github/workflows/ui-diff.yml`
Expected: `ok` 세 줄. `actionlint`가 설치돼 있으면 두 워크플로에도 돌린다. 없으면 설치하지 않는다.

- [ ] **Step 5: 커밋한다.** `ci: Robolectric jar를 develop 캐시에서 읽음`

### Task 4: 정리 설명과 문서

**Files:**
- Modify: `.github/scripts/gradle_cache/prune.py` (모듈 설명, `select_gradle` 설명만)
- Modify: `.github/workflows/gradle-cache-purge.yml` (머리 주석만)
- Modify: `docs/architecture/build-and-release.md` (`CI 캐시` 절만)
- Test: `.github/scripts/gradle_cache/test_prune.py`

- [ ] **Step 1: `test_prune.py`에 테스트 둘을 더한다.** 지금 동작을 고정하는 테스트라 처음부터 통과한다.

```python
    # SelectSupersededTest
    def test_ignores_sha256_suffix_of_robolectric_sdks(self):
        caches = [
            cache(1, "gradle-robolectric-sdks-v1-" + "a" * 64, "2026-12-01T00:00:00Z"),
            cache(2, "gradle-robolectric-sdks-v1-" + "b" * 64, "2026-12-02T00:00:00Z"),
        ]
        self.assertEqual(select_superseded(caches, DEVELOP), [])

    # select_gradle 을 확인하는 클래스
    def test_includes_robolectric_sdks(self):
        sdks = cache(1, "gradle-robolectric-sdks-v1-" + "a" * 64, "2026-12-01T00:00:00Z")
        self.assertEqual(select_gradle([sdks]), [sdks])
```

- [ ] **Step 2: 설명과 주석을 고친다.** 뜻은 스펙의 `정리와 비우기`를 따른다. 동작하는 코드는 바꾸지 않는다.

- [ ] **Step 3: `build-and-release.md`의 `CI 캐시` 절에 스펙의 `문서` 항목 넷을 적고 스펙을 링크한다.** 기존 목록의 형식을 따르고 다른 항목은 다듬지 않는다. `Gradle cache purge` 항목은 jar 캐시도 지운다는 것만 더한다.

- [ ] **Step 4: 확인한다.**

Run: `python3 -m unittest discover -s .github/scripts/gradle_cache -p 'test_*.py'`
Expected: `OK`

Run: `python3 docs/script/check_links.py docs`
Expected: 깨진 링크 0건

Run: `python3 wiki/script/lint.py`
Expected: 종료 코드 0

- [ ] **Step 5: 커밋한다.** `docs: Robolectric jar 캐시 동작과 비우는 방법 설명`
