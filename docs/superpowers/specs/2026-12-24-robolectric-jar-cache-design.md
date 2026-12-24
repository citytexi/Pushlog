# CI Robolectric jar 캐시 설계

이슈: #104

## 의도

Robolectric은 테스트 실행 중에 `android-all-instrumented` jar를 Maven Central에서 받는다. 재시도가 없어 HTTP 429 한 번에 테스트가 실패한다. `develop` 런 51511390174가 그렇게 실패했다. jar를 CI 캐시에 두어 테스트가 이 내려받기에 기대지 않게 한다.

속도는 주된 이득이 아니다. 두 jar는 합쳐 약 365MB이고, 복원에 약 3~5.5초가 든다(추정).

## 목표

- 캐시가 저장된 뒤 `unit-test`와 `render`가 이 jar를 Maven Central에서 받지 않는다.
- `develop` push 런만 저장한다. PR 런은 읽기만 한다.
- 필요한 jar가 모두 있고 SHA-512가 맞을 때만 저장한다.
- 테스트가 받은 jar가 목록에 없거나 SHA-512가 목록과 다르면 `unit-test`가 실패하고 고칠 내용을 알린다.
- 받았는지를 런 로그로 확인할 수 있다.

## 비목표

- 로컬 테스트의 내려받기 경로를 바꾸는 것
- Robolectric 버전이나 SDK 변경을 자동으로 따라가는 것. 사람이 목록을 고치고, 누락은 검사가 잡는다.
- `build-debug`에서 jar를 복원하는 것. 이 잡은 테스트를 돌리지 않는다.
- 옛 jar 캐시를 바로 지우는 것. GitHub 만료에 맡긴다.

## 제약

- `ui-diff.yml`은 시크릿 없이 `contents: read`로 돈다. 이 설계도 시크릿과 권한을 더하지 않는다.
- `render`는 merge 커밋에서 `setup-android-build`를 한 번 실행하고, base와 merge를 차례로 체크아웃한다. base에는 새 스크립트가 없을 수 있다.
- GitHub 캐시는 같은 키로 덮어쓸 수 없다. 복원과 저장의 `path` 문자열이 같아야 같은 캐시로 본다.
- Robolectric은 최종 경로에 jar가 있으면 검증 없이 쓴다(`MavenArtifactFetcher.fetchArtifact`). 그래서 복원한 jar는 우리가 검증한다.
- 문서만 바꾼 PR은 지금처럼 빌드 단계를 건너뛴다.
- 새 액션은 커밋 SHA로 고정한다. 스크립트는 Python 표준 라이브러리만 쓴다.

## 설계

### 바뀌는 파일

| 파일 | 내용 |
|---|---|
| `.github/scripts/robolectric_sdks/jars.txt` | 새 파일. 필요한 jar의 버전과 SHA-512 |
| `.github/scripts/robolectric_sdks/sdks.py` | 새 파일. `verify`, `fetch`, `report` |
| `.github/scripts/robolectric_sdks/test_sdks.py` | 새 파일. 단위 테스트 |
| `.github/actions/setup-android-build/action.yml` | 입력, 출력, 복원과 검증 단계 |
| `.github/workflows/test.yml` | 스크립트 테스트, 받기, 저장, 확인 단계 |
| `.github/workflows/ui-diff.yml` | 입력, 확인 단계, `paths` 한 줄 |
| `.github/scripts/gradle_cache/prune.py`, `.github/workflows/gradle-cache-purge.yml` | 설명만 |
| `.github/scripts/gradle_cache/test_prune.py` | 새 키의 정리 대상 여부 |
| `docs/architecture/build-and-release.md` | `CI 캐시` 절 |

`build-debug.yml`은 바꾸지 않는다.

### 목록 파일 `jars.txt`

한 줄에 `<버전 문자열> <SHA-512>`를 공백으로 나눠 적는다. 빈 줄과 `#`으로 시작하는 줄은 무시한다. 첫 내용은 아래 두 줄이다. 위에 주석으로 고치는 때(Robolectric 버전이나 테스트 SDK가 바뀔 때)를 적는다.

```text
14-robolectric-10818077-i7 7cdc0b1306e7865f1acd25a363073149654caee5b8e278c5ae37ff4724185724eff39f0b0111800b521e640bb28698d9d2e655134a801569a0f07470e7b5f455
16-robolectric-13921718-i7 0576318b89abb0a1c9a760a61bb68ccd2d509b33164b8265d6b1fb587a4b7629e1e805b6c7f8fbefab94fc03c8db8100b1d4856a32728803c242d2677aa7ec76
```

아래는 형식 오류다. 오류에는 줄 번호를 넣는다.

- 칸이 둘이 아니다.
- 버전이 `[A-Za-z0-9._-]+`에 맞지 않는다.
- 해시가 소문자 16진수 128자리가 아니다.
- 같은 버전이 두 번 나온다.
- 파일이 없거나 항목이 하나도 없다.

### 스크립트 `sdks.py`

```text
python3 .github/scripts/robolectric_sdks/sdks.py <verify|fetch|report> --dir <폴더> --snapshot <파일> [--list <파일>]
```

- `--dir`: jar 폴더. `~`는 스크립트가 푼다. 폴더가 없으면 jar가 0개인 것으로 본다.
- `--snapshot`: 테스트 전에 있던 버전을 한 줄에 하나씩 정렬해 적는 파일
- `--list`: 기본값은 스크립트 옆의 `jars.txt`
- jar 위치: `<dir>/<버전>/android-all-instrumented-<버전>.jar`. 이 배치에 맞는 파일만 jar로 센다. pom, `.sha512`, `.part`는 세지 않는다.
- 종료 코드 2: 인자 오류, 목록 형식 오류, `report`에서 스냅샷 파일이 없음. 이유를 표준 오류에 적는다.
- 단계가 시간 초과로 끝나도 로그가 남도록 출력할 때마다 비운다(`flush=True`).

**`verify`**

1. 목록의 jar 중 있는 것의 SHA-512를 계산한다. 틀리면 jar를 지우고 아래 경고를 낸다.
2. 폴더에 남은 jar의 버전을 스냅샷에 쓴다.
3. 요약을 출력하고 0으로 끝난다. jar가 없거나 지운 jar가 있어도 0이다.

```text
::warning::SHA-512가 목록과 달라 지웠다: <버전>. 런마다 되풀이되면 gh cache list --key gradle-robolectric-sdks- 로 키를 찾아 gh cache delete <키> 로 이 캐시만 지운다
robolectric sdks: verified=<맞는 수>/<목록 수> removed=<지운 수>
```

**`fetch`**

1. `verify`를 한다.
2. 목록 순서대로 없는 jar를 받는다. 주소는 `https://repo1.maven.org/maven2/org/robolectric/android-all-instrumented/<버전>/android-all-instrumented-<버전>.jar`다.
3. 최종 경로 옆의 `<jar 이름>.part`에 나눠 쓰면서 SHA-512를 계산한다. 맞으면 `os.replace`로 최종 경로에 옮기고 스냅샷을 다시 쓴다.
4. 하나라도 실패하면 거기서 멈추고 1로 끝난다. 목록이 틀린 실패(404, 410, SHA-512 불일치)는 `::error`로, 나머지는 `::warning`으로 낸다. 앞서 받은 jar는 남긴다. 예외로 끝나는 경로에서도 `.part`를 지운다.
5. 모두 갖추면 0으로 끝난다. 성공과 실패 모두 끝에 스냅샷과 요약을 쓴다.

| 상황 | 처리 |
|---|---|
| HTTP 408, 429, 5xx | 재시도 |
| 연결 오류, 시간 초과, `http.client.HTTPException`, 받은 크기가 `Content-Length`보다 작음 | 재시도 |
| HTTP 404, 410 | 바로 실패. 목록의 버전이 틀린 것으로 본다 |
| 다른 4xx(예: 403) | 바로 실패. 차단일 수 있어 목록 탓으로 적지 않는다 |
| 로컬 파일 오류(디스크 부족, 권한) | 바로 실패. 연결 오류로 잡아 재시도하지 않는다. `reason`에 예외 이름을 적는다 |
| 다 받았는데 SHA-512가 다름 | 바로 실패. 목록의 SHA-512가 틀린 것으로 본다 |

- jar마다 첫 시도를 포함해 최대 5번 시도한다.
- 대기는 5, 10, 20, 40초다. `Retry-After`가 있으면 둘 중 긴 쪽을 쓴다. 기다릴 시간이 60초를 넘으면 재시도하지 않고 바로 실패한다. Maven Central은 막은 IP에 하루 가까운 값(`86216`)을 주기도 해서, 짧게 다시 시도해도 풀리지 않는다. `Retry-After`는 초와 HTTP 날짜를 모두 읽고, 읽지 못하면 무시한다.
- 소켓 시간 제한은 30초다. 느린 전송까지 포함한 전체 상한은 워크플로 단계의 `timeout-minutes: 10`이 맡는다.

```text
robolectric sdks: retry <버전> attempt=<다음 시도>/5 wait=<초>s reason=<HTTP 코드 또는 예외 이름>
::warning::Robolectric SDK jar를 받지 못했다. 다음 develop 런이 다시 시도한다: <버전> reason=<HTTP 코드 또는 예외 이름>
::error file=.github/scripts/robolectric_sdks/jars.txt::Robolectric SDK jar를 받을 수 없다. 목록의 이 줄을 고친다: <버전> reason=<HTTP 코드 또는 sha512-mismatch>
robolectric sdks: fetched=<받은 수> present=<갖춘 수>/<목록 수>
```

**`report`**

1. 지금 폴더에는 있고 스냅샷에는 없는 버전을 테스트 중에 받은 것으로 센다.
2. 요약을 출력하고, 받은 jar마다 한 줄을 더 출력한다.
3. 폴더에 목록에 없는 jar가 있으면 그 파일의 SHA-512를 계산해 넣을 줄을 오류로 낸다.
4. 테스트 중에 받은 jar가 목록에 있으면 SHA-512를 계산한다. 목록과 다르면 고칠 줄을 오류로 낸다.
5. 오류는 해당하는 jar마다 모두 낸다. 하나라도 있으면 1로, 없으면 0으로 끝난다.

```text
robolectric sdks: before=<스냅샷 수> downloaded=<받은 수>
robolectric sdks: downloaded <버전>
::error file=.github/scripts/robolectric_sdks/jars.txt::목록에 없는 Robolectric SDK jar를 받았다. 이 줄을 더한다: <버전> <SHA-512>
::error file=.github/scripts/robolectric_sdks/jars.txt::목록의 SHA-512가 받은 jar와 다르다. 이 줄로 고친다: <버전> <받은 jar의 SHA-512>
```

목록에 있고 SHA-512가 맞는 jar를 받은 것은 실패가 아니다. 캐시가 아직 없을 때의 정상 동작이다. Robolectric은 받은 jar를 Maven Central의 `.sha512`로 검증하므로, 목록과 다르면 목록이 틀린 것으로 본다.

### `setup-android-build`

- 입력 `robolectric-sdks`: `"true"` 또는 `"false"`, 기본 `"false"`
- 출력 `robolectric-sdks-key`, `robolectric-sdks-path`, `robolectric-sdks-snapshot`, `robolectric-sdks-cache-hit`. 입력이 꺼져 있으면 빈 문자열이다.

기존 단계 뒤에 아래를 더한다. 키와 경로, 스냅샷 파일은 첫 단계 한 곳에서만 정한다.

```yaml
outputs:
  robolectric-sdks-key:
    value: ${{ steps.robolectric-sdks-config.outputs.key }}
  robolectric-sdks-path:
    value: ${{ steps.robolectric-sdks-config.outputs.path }}
  robolectric-sdks-snapshot:
    value: ${{ steps.robolectric-sdks-config.outputs.snapshot }}
  robolectric-sdks-cache-hit:
    value: ${{ steps.robolectric-sdks-restore.outputs.cache-hit }}

# steps
- id: robolectric-sdks-config
  if: inputs.robolectric-sdks == 'true'
  shell: bash
  env:
    KEY: gradle-robolectric-sdks-v1-${{ hashFiles('.github/scripts/robolectric_sdks/jars.txt') }}
  run: |
    echo "key=$KEY" >> "$GITHUB_OUTPUT"
    echo "path=~/.m2/repository/org/robolectric/android-all-instrumented" >> "$GITHUB_OUTPUT"
    echo "snapshot=$RUNNER_TEMP/robolectric-sdks-snapshot.txt" >> "$GITHUB_OUTPUT"

- name: Restore Robolectric SDKs
  id: robolectric-sdks-restore
  if: inputs.robolectric-sdks == 'true'
  uses: actions/cache/restore@caa296126883cff596d87d8935842f9db880ef25 # v5.1.0
  with:
    path: ${{ steps.robolectric-sdks-config.outputs.path }}
    key: ${{ steps.robolectric-sdks-config.outputs.key }}

- name: Verify Robolectric SDKs
  if: inputs.robolectric-sdks == 'true'
  shell: bash
  env:
    SDKS_DIR: ${{ steps.robolectric-sdks-config.outputs.path }}
    SDKS_SNAPSHOT: ${{ steps.robolectric-sdks-config.outputs.snapshot }}
  run: >-
    python3 .github/scripts/robolectric_sdks/sdks.py verify
    --dir "$SDKS_DIR" --snapshot "$SDKS_SNAPSHOT"
```

- `restore-keys`는 쓰지 않는다.
- 캐시가 없으면 `cache-hit`은 `"false"`가 아니라 빈 문자열이다(`restoreImpl.ts`). 그래서 저장 조건은 `!= 'true'`로 쓴다.
- 출력마다 `description`을 적는다. 위 예에서는 줄였다.

### `test.yml`의 `unit-test`

단계 순서는 checkout, `changes`, 스크립트 테스트, `setup`, 받기, 저장, `Test`, 확인, 기존 리포트 단계다. 기존 `setup-android-build` 단계에 `id: setup`과 입력 `robolectric-sdks: "true"`를 더한다. `Test`와 리포트 단계는 바꾸지 않는다.

```yaml
- name: Test Robolectric SDK script
  if: steps.changes.outputs.code != 'false'
  run: python3 -m unittest discover -s .github/scripts/robolectric_sdks -p 'test_*.py'

# setup 단계 뒤
- name: Fetch Robolectric SDKs
  id: fetch_sdks
  if: github.event_name == 'push' && steps.changes.outputs.code != 'false'
  continue-on-error: true
  timeout-minutes: 10
  env:
    SDKS_DIR: ${{ steps.setup.outputs.robolectric-sdks-path }}
    SDKS_SNAPSHOT: ${{ steps.setup.outputs.robolectric-sdks-snapshot }}
  run: >-
    exec python3 .github/scripts/robolectric_sdks/sdks.py fetch
    --dir "$SDKS_DIR" --snapshot "$SDKS_SNAPSHOT"

- name: Save Robolectric SDKs
  if: >-
    github.event_name == 'push' && steps.changes.outputs.code != 'false'
    && steps.fetch_sdks.outcome == 'success'
    && steps.setup.outputs.robolectric-sdks-cache-hit != 'true'
  uses: actions/cache/save@caa296126883cff596d87d8935842f9db880ef25 # v5.1.0
  with:
    path: ${{ steps.setup.outputs.robolectric-sdks-path }}
    key: ${{ steps.setup.outputs.robolectric-sdks-key }}

# Test 단계 뒤
- name: Report Robolectric SDK downloads
  if: ${{ !cancelled() && steps.changes.outputs.code != 'false' && steps.setup.outcome == 'success' }}
  env:
    SDKS_DIR: ${{ steps.setup.outputs.robolectric-sdks-path }}
    SDKS_SNAPSHOT: ${{ steps.setup.outputs.robolectric-sdks-snapshot }}
  run: >-
    python3 .github/scripts/robolectric_sdks/sdks.py report
    --dir "$SDKS_DIR" --snapshot "$SDKS_SNAPSHOT"
```

- `push` 트리거는 `develop`에만 걸려 있어 `github.event_name == 'push'`가 곧 `develop` push다.
- `conclusion`은 `continue-on-error` 때문에 실패해도 `success`다. 저장 조건에는 `outcome`을 쓴다.
- 받기는 `exec`로 실행한다. 단계가 시간 초과로 끝날 때 신호가 `python3`에 바로 가야 한다. `bash`만 끝나면 받기가 `Test`와 함께 돌아 `downloaded` 값이 틀릴 수 있다.
- 확인 단계는 `Test`가 실패해도 돈다. `setup`이 실패하면 스냅샷이 없으므로 건너뛴다.

### `ui-diff.yml`의 `render`

- `paths`에 `'.github/scripts/robolectric_sdks/**'`를 더한다.
- 기존 `setup-android-build` 단계에 `id: setup`과 입력 `robolectric-sdks: "true"`를 더한다.
- `Render head` 바로 뒤에 아래 단계를 둔다. 이때는 merge 커밋이 체크아웃돼 있다. base 준비가 실패한 런은 base가 체크아웃된 채이므로 건너뛴다.
- 저장 단계와 받기 단계는 두지 않는다.

```yaml
- name: Report Robolectric SDK downloads
  if: steps.base_setup.outcome == 'success'
  continue-on-error: true
  env:
    SDKS_DIR: ${{ steps.setup.outputs.robolectric-sdks-path }}
    SDKS_SNAPSHOT: ${{ steps.setup.outputs.robolectric-sdks-snapshot }}
  run: >-
    python3 .github/scripts/robolectric_sdks/sdks.py report
    --dir "$SDKS_DIR" --snapshot "$SDKS_SNAPSHOT"
```

### 정리와 비우기

키가 `gradle-`로 시작하므로 `Gradle cache purge`가 이 캐시도 지운다. 코드는 바꾸지 않는다. `prune.py`의 모듈 설명과 `select_gradle` 설명, `gradle-cache-purge.yml`의 머리 주석을 "`gradle-`로 시작하는 키: `setup-gradle`이 저장한 캐시와 Robolectric SDK jar 캐시"라는 뜻으로 고친다.

이 캐시만 비울 때는 `gh cache list --key gradle-robolectric-sdks-`로 찾아 `gh cache delete <키>`로 지운다.

### 문서

`build-and-release.md`의 `CI 캐시` 절에 아래를 적고 이 스펙을 링크한다.

- 무엇을 저장하고, 누가 언제 저장하는가
- 목록을 고치는 때와 방법: Robolectric 버전이나 테스트 SDK를 바꾸면 `unit-test` 오류가 알려 주는 대로 줄을 더하거나 고친다. 줄을 지울 때는 그 SDK를 쓰는 테스트가 없는지 먼저 확인한다. 목록만 바꾼 PR에서는 테스트가 FROM-CACHE여서 검사가 잡지 못할 수 있다.
- 비우는 방법: 이 캐시만 지우는 명령을 먼저 적고, 모든 Gradle 캐시를 지우는 `Gradle cache purge`를 그다음에 적는다.
- 로그를 읽는 방법: `downloaded=0`은 테스트가 실제로 실행됐을 때만 증거다.

## 경계 입력과 실패 동작

| 상황 | 동작 |
|---|---|
| 캐시가 없거나 복원에 실패한 PR | Robolectric이 지금처럼 받는다. 저장하지 않는다 |
| 복원한 jar가 깨짐 | `verify`가 지운다. PR에서는 Robolectric이, `develop`에서는 `fetch`가 다시 받는다. `cache-hit`이 `"true"`라 저장은 하지 않는다. 경고를 보고 캐시를 비워야 끝난다 |
| `develop`에서 받기가 일시적으로 실패(재시도를 다 씀, 60초를 넘는 `Retry-After`, 단계 시간 초과, 403 같은 다른 4xx, 로컬 파일 오류) | 저장하지 않고 테스트로 간다. 없는 jar는 Robolectric이 받는다. 다음 `develop` 런이 같은 키로 다시 시도한다. 단계 시간 초과를 빼면 `::warning`이 남는다 |
| `develop`에서 목록이 틀려 받기가 실패(404, 410, SHA-512 불일치) | 저장하지 않고 테스트로 간다. 다음 런도 똑같이 실패하므로 `::error`를 보고 목록을 고쳐야 한다. 받기 단계 자체는 잡을 실패시키지 않는다. 다만 테스트가 목록과 다른 jar를 받으면 확인 단계가 `unit-test`를 실패시키고, `prune-cache`가 그 런의 Gradle home 캐시를 버린다 |
| 테스트가 모두 FROM-CACHE인 `develop` 런 | `fetch`가 테스트와 무관하게 받아 저장한다 |
| 저장 실패 | 액션이 경고만 남긴다. 다음 `develop` 런이 다시 시도한다 |
| 저장 뒤 테스트 실패나 취소 | 캐시는 남는다. 테스트 전에 검증한 jar만 들어 있어 안전하다 |
| 목록을 바꾼 PR | 새 키가 없어 모든 jar를 Robolectric이 받는다. 머지 뒤 첫 `develop` 런이 새 키로 저장한다 |
| 목록에 없는 SDK를 쓰는 PR | 그 테스트가 실행된 `unit-test`가 실패하고 넣을 줄을 알린다. 이 설계보다 먼저 만든 브랜치도 같다. 의도한 동작이다 |
| 목록의 SHA-512가 틀린 PR | 테스트가 그 jar를 받으면 `unit-test`가 실패하고 고칠 줄을 알린다 |
| 목록만 바꾼 PR | `jars.txt`는 Gradle 입력이 아니라서 테스트가 FROM-CACHE일 수 있다. 그러면 `report`가 볼 jar가 없다. 필요한 줄을 지우거나 SHA-512를 틀리게 적은 PR이 통과하고, 그 SDK를 쓰는 테스트가 실행되는 다음 PR이 실패할 수 있다. 오류가 알려 주는 대로 목록을 고친다 |
| 목록 형식 오류 | PR의 스크립트 테스트가 먼저 실패한다. `render`에서는 `verify`가 2로 끝나 잡이 실패한다 |
| 캐시가 만료되거나 비워짐 | 다음 `develop` push가 다시 채운다 |

`render`의 확인은 알리기만 한다. 두 경우를 알고 읽어야 한다.

- 목록에서 옛 줄을 지운 PR은 base 렌더가 옛 jar를 받아 오류 문구가 나올 수 있다. 이때는 줄을 더하지 않는다. 목록이 맞는지는 `unit-test`로 판단한다.
- 프리뷰 캡처만 쓰는 SDK가 생기면 `unit-test`는 그 누락을 잡지 못한다. `testStarter`가 프리뷰 캡처를 돌리지 않기 때문이다. `render`의 오류 문구를 보고 목록을 고친다. `targetSdk`만 올리는 변경은 여기에 들지 않는다. `core/designsystem`의 직접 쓴 테스트도 `testOptions.targetSdk`(`AndroidConfig.kt`)를 따라 새 SDK를 받는다.

## 테스트로 확인할 것

`test_sdks.py`는 임시 폴더, 작은 가짜 파일, 가짜 응답을 쓴다. 네트워크와 실제 대기는 쓰지 않는다.

- 목록: 주석과 빈 줄을 무시한다. 위의 형식 오류마다 실패한다. 저장소의 `jars.txt`가 읽힌다.
- `verify`: 맞는 jar는 남기고 틀린 jar만 지운다. 폴더가 없어도 0으로 끝나고 빈 스냅샷을 쓴다.
- `fetch` 성공: 있는 jar는 받지 않는다. 받은 jar가 최종 경로에 있고 `.part`가 없으며 스냅샷에 들어간다.
- `fetch` 재시도: 429 뒤 성공, 5xx 뒤 성공, 연결 오류 뒤 성공, 잘린 응답 뒤 성공. 5번 모두 실패하면 `::warning`을 내고 1로 끝난다. `::error`는 내지 않는다.
- `fetch` 대기: 5, 10, 20, 40초 순서, `Retry-After`의 초와 날짜, 읽지 못하는 값. 60초를 넘는 `Retry-After`는 한 번만 요청하고 `::warning`을 낸다.
- `fetch` 바로 실패: 403과 로컬 파일 오류는 재시도 없이 `::warning`을 내고 1로 끝난다. 404와 SHA-512 불일치는 한 번만 요청하고, 목록을 고치라는 `::error`를 내고 1로 끝난다. 최종 경로에 파일을 남기지 않는다.
- `report`: 받은 것이 없으면 `downloaded=0`과 0. 목록에 있고 SHA-512가 맞는 jar를 받으면 이름을 출력하고 0. 목록에 있지만 SHA-512가 다른 jar를 받으면 고칠 줄을 출력하고 1. 목록에 없는 jar가 있으면 넣을 줄을 출력하고 1. 스냅샷이 없으면 2.

`test_prune.py`에는 `gradle-robolectric-sdks-v1-<64자리>` 키로 아래를 더한다.

- `select_gradle`이 고른다.
- `select_superseded`는 해시가 다른 두 항목을 모두 고르지 않는다.

이 테스트는 CI에서 `push`의 `prune-cache` 잡만 돌리므로 머지 전에 로컬에서 돌린다.

```bash
python3 -m unittest discover -s .github/scripts/gradle_cache -p 'test_*.py'
```

## 완료 조건별 확인 시점

| 완료 조건 | 시점 | 볼 것 |
|---|---|---|
| `verifyStarter` 통과 | 머지 전 | 로컬 `./gradlew verifyStarter` |
| 문서에 동작과 비우는 방법이 있다 | 머지 전 | `build-and-release.md`와 문서 검사 둘 |
| PR 런이 저장하지 않는다 | 머지 전, 이 PR의 `test`와 `UI diff` | `unit-test`의 `Fetch Robolectric SDKs`와 `Save Robolectric SDKs`가 건너뜀이다. `render`에는 저장 단계가 없다. `gh cache list --ref refs/pull/<PR 번호>/merge`가 비어 있다 |
| 저장된 뒤 `unit-test`가 받지 않는다 | 머지 뒤 | 아래 순서 |
| 저장된 뒤 `render`가 받지 않는다 | 머지 뒤 | 아래 순서 |

머지 전에 이 PR의 `render`에서 확인 단계의 동작도 본다. 캐시가 없으므로 `Cache not found for input keys: gradle-robolectric-sdks-v1-…`가 나온다. 테스트가 실제로 실행됐다면 `downloaded`가 1 이상이다.

머지 뒤에는 이 순서로 본다.

1. 머지가 일으킨 `develop`의 `test` 런. `Fetch Robolectric SDKs`에 `robolectric sdks: fetched=2 present=2/2`가, `Save Robolectric SDKs`에 `Cache saved with key: gradle-robolectric-sdks-v1-…`가 있다.
2. 그 뒤 `core/designsystem`의 코드를 바꾼 첫 PR 런. 이 모듈의 테스트가 SDK 34와 36을 모두 쓴다. `unit-test`와 `render`에서 각각 아래 셋을 본다.
   - `Cache restored from key: gradle-robolectric-sdks-v1-…`와 `robolectric sdks: verified=2/2 removed=0`
   - `Task :core:designsystem:testDebugUnitTest` 줄에 `FROM-CACHE`가 없다. `render`는 `Render base`와 `Render head`에서 본다. 렌더 실패가 잡을 실패시키지 않으므로 `Failed to fetch maven artifact`가 없는 것도 본다.
   - `robolectric sdks: before=2 downloaded=0`

머지 뒤에만 확인되는 조건이 있으므로 PR은 이슈를 `Refs #104`로 연결한다. `Closes`처럼 머지로 이슈를 닫는 말은 쓰지 않는다. 머지한 뒤 확인한 런 번호를 이슈에 남긴다. 이슈를 닫는 것은 사용자가 정한다.

## 결정 기록

다섯 결정은 서로 묶인다. 아래의 1-B와 1-C는 결정 2~4를 `setup-gradle`에 맡기는 안이라 결정 2~4는 1-A 안에서 비교했다.

### 1. jar를 저장하고 복원하는 방법

| | A. 내려받는 폴더를 `actions/cache`로 저장 | B. Gradle 의존성으로 받기 | C. 내려받는 폴더를 Gradle User Home 안으로 옮기기 |
|---|---|---|---|
| 정확성 | `unit-test`와 `render`가 같은 키를 직접 찾는다. 완전한지는 결정 2, 3에 달렸다 | 좌표가 틀리면 바로 실패한다(`LocalDependencyResolver.validateFile`). `render`가 jar 없는 `build-debug` home을 받을 수 있어 따로 조치해야 한다 | 바뀐 SDK를 저절로 받는다. `render`에 B와 같은 조치가 필요하다 |
| 안정성 | 실패해도 지금 동작으로 돌아간다. 복원과 저장 오류는 경고다 | Gradle이 429를 짧게 재시도한다. 좌표가 틀리면 로컬까지 멈춘다 | `setup-java`가 매번 만드는 `settings.xml`과 순서로 묶인다. 어긋나면 조용히 저장되지 않는다 |
| 확장성 | 모듈이 늘어도 고칠 것이 없다. CI에서만 쓴다 | 로컬에서도 쓴다. 카탈로그, 빌드 로직, 모듈마다 설정이 필요하다 | 고칠 곳이 적다. `setup-gradle`과 `setup-java`의 동작에 묶인다 |
| 성능 | 약 365MB를 키가 바뀔 때 한 번 저장한다 | 의존성 항목이 바뀔 때마다 약 365MB를 더해 저장한다 | `develop` push마다 약 365MB를 올린다. 머지 직후 모든 home 캐시를 잃는다 |

- 고른 안: A. 최악의 경우가 지금 동작이고, 저장이 가장 적으며, `render`가 어느 home을 받는지에 기대지 않는다. 잃는 것은 로컬 재사용과, 좌표 누락이 저절로 실패로 드러나는 B의 성질이다. 뒤의 것은 결정 2의 누락 검사로 얻는다.
- 버린 안: B. 좌표가 틀리면 로컬까지 멈추고, `render`에 별도 조치가 필요하며, 의존성이 바뀔 때마다 다시 저장한다. C. push마다 다시 올리고, `settings.xml`의 순서에 묶이며, 머지 직후 모든 home 캐시를 잃는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 로컬에서도 같은 429 실패가 되풀이된다. Robolectric이 내려받는 위치나 검증 방식을 바꾼다.

### 2. 캐시 키와 무효화

| | A. 목록 파일의 해시 | B. 설정과 테스트 소스에서 뽑은 버전과 SDK | C. 저장할 때의 폴더 내용 |
|---|---|---|---|
| 정확성 | 이름과 SHA-512로 완전한지 판정한다 | 개수만 안다. `restore-keys`를 쓰면 틀린 묶음을 완전하다고 볼 수 있다 | 필요한 것이 다 있는지 판정하지 못한다 |
| 안정성 | 복원한 jar도 검증할 수 있다. 누락은 저절로 낫지 않는다 | 못 읽는 `@Config` 형식이 있으면 A의 누락과 같다 | 누락이 저절로 낫는다. 일부 묶음이 최신이 될 수 있다 |
| 확장성 | SDK나 버전이 바뀌면 사람이 고친다. 누락을 검사로 드러낼 수 있다 | 지금 표기에서는 자동이다. 표기가 늘면 파서를 고친다 | 고칠 것이 없다 |
| 성능 | 차이가 작다. 누락하면 그 jar를 매번 받는다 | 차이가 작다. 놓친 SDK를 매번 받는다 | 뺀 SDK의 jar가 남아 복원이 150~213MB 늘 수 있다 |

- 고른 안: A와 누락 검사. 완전함을 이름과 해시로 판정하는 유일한 안이다. 잃는 것은 자동 추종이다. 목록에 없거나 SHA-512가 목록과 다른 jar를 테스트가 받으면 `unit-test`를 실패시켜 막는다.
- 버린 안: B. jar 이름을 몰라 틀린 jar를 가려내지 못하고 결정 3의 미리 받기에 쓸 수 없다. C. 완전함을 보장하지 못한다.
- `restore-keys`는 쓰지 않는다. 옛 묶음의 jar가 섞이면 누락 검사가 틀리고, 저장 전에 옛 jar를 골라내야 한다. 잃는 것은 목록을 바꾼 PR이 바뀌지 않은 jar까지 다시 받는 것이고, 드물다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: 목록을 고치는 일이 잦아진다. 프리뷰 캡처만 쓰는 SDK가 생긴다.

### 3. 완전한 캐시만 저장하는 방법

| | A. 테스트 뒤 확인하고 저장 | B. 없으면 테스트 전에 미리 받아 저장 | C. 가진 것을 저장하고 다음 런이 더함 |
|---|---|---|---|
| 정확성 | 일부 묶음을 저장하지 않는다. 두 SDK를 모두 쓰는 `develop` 런까지 빈다 | 첫 `develop` 런에서 완전해진다. 목록이 맞아야 한다 | 일부 묶음이 남아 PR이 34를 다시 받을 수 있다 |
| 안정성 | 429 재시도가 없다. 테스트 중 취소되면 저장하지 못한다 | 429를 재시도한다. 테스트 실패와 취소에 덜 걸린다 | 재시도가 없다 |
| 확장성 | SDK가 여러 모듈로 흩어지면 한 런에서 모으기 어렵다 | 테스트 배치와 무관하다. 내려받기 코드를 유지해야 한다 | 고칠 것이 없다. 조합마다 키가 생긴다 |
| 성능 | 추가로 받는 것이 없다. 빈 기간이 길 수 있다 | 키마다 약 365MB를 한 번 받는다. 빈 기간이 가장 짧다 | A처럼 빈다. 묶음이 바뀌면 전체를 다시 올린다 |

- 고른 안: B. 결론을 가른 것은 머지 직후 `develop` 런이 캐시를 채우는가다. CI와 문서만 바꾼 `f9747af`의 `develop` 런 51491102492에서 Robolectric 모듈의 `testDebugUnitTest`가 모두 FROM-CACHE였다(로그로 확인). A와 C는 이런 런에서 아무것도 저장하지 않는다. 429를 재시도하는 것도 B뿐이다. 잃는 것은 내려받기 코드를 유지하는 부담이다.
- 버린 안: A, C. 이유는 위와 같다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: Robolectric이 스스로 재시도한다. Maven Central의 경로나 jar 배치가 바뀐다.

### 4. 정리와 비우기

| | A. 키를 `gradle-`로 시작 | B. 전용 접두사를 `prune.py`가 다룸 | C. 전용 접두사, 스크립트 그대로 |
|---|---|---|---|
| 정확성 | `--all`이 지운다. 64자리 해시라 옛 캐시 정리에 걸리지 않는다(`SHA_SUFFIX_RE`) | 옛 항목도 지운다. 목록을 되돌리면 쓰는 항목을 지울 수 있다 | `Gradle cache purge`로 지워지지 않는다 |
| 안정성 | 깨진 항목을 기존 비우기 한 번으로 지운다 | 비우기는 A와 같다. 쓰는 항목을 지우는 경로가 생긴다 | PR이 계속 읽어 깨진 항목이 만료되지 않는다 |
| 확장성 | 코드가 늘지 않는다. `gradle-`가 `setup-gradle`만 뜻하지 않게 된다 | 다음 캐시를 더하기 쉽다. 스크립트와 테스트를 고친다 | 캐시마다 손으로 비우는 절차가 는다 |
| 성능 | 옛 항목 약 365MB가 만료되거나 밀려날 때까지 남는다. 저장소 캐시는 152개, 10,601,267,286바이트로 한도 10GB에 닿아 있다(2026-12-24). 새 항목만큼 오래 쓰이지 않은 항목부터 밀려난다 | 옛 항목을 바로 지워 용량이 가장 작다. 한도와 밀려나는 순서는 A와 같다 | A와 같다 |

- 고른 안: A. 깨진 항목을 기존 비우기로 지우고 코드가 늘지 않는다. 잃는 것은 접두사의 뜻이 넓어지는 것이고 설명을 고쳐 맞춘다.
- 버린 안: B. 쓰는 항목을 지우는 경로가 생긴다. C. 깨진 항목이 비우기 뒤에도 남는다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: `setup-gradle`이 아닌 캐시가 더 는다. 옛 jar 캐시 때문에 쓰는 캐시가 밀려난다.

### 5. 받지 않았음을 로그로 확인하는 방법

| | A. 테스트 전후의 폴더 비교 | B. Robolectric 로그의 문구 세기 | C. 복원된 런에서 내려받기 주소 막기 |
|---|---|---|---|
| 정확성 | 받으면 jar가 최종 경로에 생기고, 실패하면 테스트가 실패한다(`fetchArtifact`). 테스트가 실행됐다는 줄을 함께 봐야 한다 | 요청의 직접 증거다. FROM-CACHE가 되살린 옛 XML을 잘못 셀 수 있다. XML에 남는지는 추정이다 | 가장 강하다. 실행 환경의 `/etc/hosts`를 고칠 수 있는지는 추정이다 |
| 안정성 | 테스트에 영향이 없다 | 속성을 주는 방법에 따라 다른 JVM에도 걸린다 | 429를 피할 대체 경로를 끊는다. base 렌더가 깨질 수 있다 |
| 확장성 | 폴더 배치에만 기댄다. 누락 검사에 다시 쓴다 | 로그 문구에 묶인다. 바뀌면 조용히 0이 된다 | 주소에 묶인다. 누락을 PR에서 드러낸다 |
| 성능 | 비용이 거의 없다 | 시스템 속성으로 주면 모든 Robolectric 테스트가 한 번 다시 돈다 | 비용이 거의 없다 |

- 고른 안: A. 확인된 동작만으로 판정하고 테스트 결과를 바꾸지 않는다. 잃는 것은 요청 자체의 증거다.
- 버린 안: B. build cache를 무효화하고 옛 XML을 잘못 셀 수 있다. C. 대체 경로를 끊고 base 렌더를 깨뜨릴 수 있다.
- 결정: 팀 (2026-12-24)
- 다시 볼 조건: Robolectric이 최종 경로를 거치지 않고 jar를 쓴다.

### 액션 버전

`actions/cache`는 v5.1.0(node24)을 쓴다. v4.3.0은 node20이고, 실행 환경이 node20 지원 중단을 경고한다. 두 버전의 `restore` 입력과 출력은 같다. 결정: 팀 (2026-12-24)
