---
name: git-flow
description: Use when starting any work in the Pushlog repo that will be committed (feature, bug fix, docs, typo), opening a PR, preparing a release, fixing a production bug on main, tagging a version, or when asked to commit or push directly to main or develop. Keywords - git flow, 이슈 만들고 작업해줘, 브랜치, 작업 브랜치, PR 올려줘, 릴리스, 핫픽스, 배포, 태그.
---

# Git Flow

## Overview

이 저장소는 git flow를 따른다. `main`은 배포된 코드, `develop`은 다음 배포를 모으는 통합 브랜치다(GitHub 기본 브랜치).
모든 변경은 이슈 하나와 작업 브랜치 하나로 시작해 PR로 들어간다. 그래야 변경마다 리뷰와 CI를 거치고, `main`에는 릴리스 단위로만 코드가 들어간다.

- 저장소 설정 **"Automatically delete head branches"가 켜져 있다.** PR이 머지되면 그 PR의 head 브랜치(원격)가 바로 삭제된다. 아래 규칙 중 일부는 이 설정 때문에 있다.
- ruleset `protect-main-develop`이 `main`과 `develop`의 삭제와 강제 푸시를 막는다.
- 작업은 메인 체크아웃에서 브랜치를 바꿔 한다. 워크트리는 사용자가 요청할 때만 만든다.

## Branch table

| 종류 | 이름 | 분기 기준 | PR 대상 | 머지 방식 | 태그 |
|---|---|---|---|---|---|
| 작업 | `<type>/<kebab-slug>` | `develop` | `develop` | Squash | 없음 |
| 릴리스 | `release/<versionName>` | `develop` | `main` | Merge commit | `<versionName>` |
| 핫픽스 | `hotfix/<versionName>` | `main` | `main` | Merge commit | `<versionName>` |
| 백머지 | `chore/back-merge-<versionName>` | `main` | `develop` | Merge commit | 없음 |

- `<type>`: `feat`, `fix`, `refactor`, `docs`, `chore`, `build`, `ci`, `test`. 이름은 소문자와 하이픈만 쓴다. 예: `feat/quantity-picker`, `docs/claude-md-lazy-loading`.
- 작업 브랜치는 squash로 머지한다. `develop` 이력이 PR 하나당 커밋 하나로 남아 읽기 쉽다.
- release·hotfix·백머지는 merge commit으로 머지한다. squash나 rebase를 쓰면 `main`과 `develop`이 같은 변경을 다른 커밋으로 갖게 되어, 다음 백머지에서 충돌이 나고 태그가 `develop` 이력에 없게 된다.
- 머지 명령과 머지 뒤 정리는 `merge-pr` 스킬이 맡는다.

## Push, PR, merge

푸시, PR 생성, 머지, 태그 푸시는 다른 사람에게 보이고 되돌리기 어렵다. 그래서 사용자가 요청한 범위까지만 한다.

- 커밋까지만 요청받았으면 로컬 커밋에서 멈추고, 푸시와 PR을 할지 묻는다.
- "PR 올려줘"는 푸시와 PR 생성까지다. 머지는 하지 않는다.
- 머지는 사용자가 요청할 때만 한다. "머지해줘", "배포해줘", "릴리스 끝까지 해줘"가 요청이다.
- release·hotfix의 머지 요청은 `main` 머지, 태그 푸시, 백머지 PR 생성과 머지까지 포함한다.
- 머지는 `merge-pr` 스킬(`.claude/skills/merge-pr/SKILL.md`)을 따른다.

## Starting work

### 1. Issue

작업 이슈가 없으면 `create-issue` 스킬(`.claude/skills/create-issue/SKILL.md`)로 먼저 만든다. 템플릿, 완료 조건, 상위·하위 연결, 블로킹이 거기 있다.

이슈 번호 `N`을 기억한다. 사용자가 이슈 번호를 이미 줬으면 만들지 않고 그 이슈를 읽는다. 본문만 읽지 않는다. `merge-pr`이 이어받을 것과 남겨 둔 지적을 코멘트에 적는다.

```bash
gh issue view N -R citytexi/Pushlog --json title,body,comments \
  --jq '.title, .body, (.comments[] | "--- \(.author.login) \(.createdAt)\n\(.body)")'
```

그 이슈가 열린 이슈에 막혀 있으면(`gh issue view N --json blockedBy`) 시작하기 전에 사용자에게 알린다.

### 2. Branch

```bash
git status --short                 # 커밋하지 않은 변경이 있으면 멈추고 사용자에게 묻는다
git fetch origin
git switch -c <type>/<slug> origin/develop
```

지금 `main`이나 다른 브랜치에 있어도 항상 최신 `origin/develop`에서 분기한다. "빨리", "작은 수정"이어도 같은 절차다.
커밋하지 않은 변경은 stash하거나 버리지 않는다. 다른 작업의 것일 수 있다.

### 3. Change and verify

`CLAUDE.md`를 따른다. 커밋 전에 `./gradlew verifyStarter`를 돌려 통과를 확인한다. 예외는 아래 `Compare with old or broken code`의 확인용 작업 커밋뿐이다. 바뀐 파일이 모두 `docs/`, `wiki/` 아래이거나 `*.md`이면 대신 `python3 docs/script/check_links.py docs`와 `python3 wiki/script/lint.py`를 돌린다. 실패하면 PR을 올리지 않는다.

```bash
git add <files>
git commit -F <msg.txt>    # 제목, 빈 줄, 의도: 줄
```

커밋 메시지는 아래 `Message format`을 따른다. `<msg.txt>`는 저장소 밖 스크래치 파일에 쓴다. 저장소 안에 두면 커밋에 섞이거나 다음 작업의 `git status` 확인에 걸린다.

#### Compare with old or broken code

새 테스트가 수정 전 코드에서 실패하는지, 일부러 망가뜨린 코드를 테스트나 Konsist가 잡는지 볼 때 쓴다. 수정 전 스크린샷은 `.claude/rules/design-system-components.md`의 `git switch --detach` 절차를 따른다.

1. 수정을 작업 커밋으로 남긴다. 이 커밋은 `verifyStarter`보다 먼저 해도 된다. `verifyStarter`는 확인을 마친 뒤, 푸시 전에 통과시킨다.
2. `git status --short`가 비었는지 본다. 내 것이 아닌 변경이 있거나 다른 에이전트가 이 체크아웃에서 작업 중이면 하지 않고 보고한다. 아래 명령은 그 경로의 커밋하지 않은 변경을 경고 없이 지운다.
3. 명령을 하나씩 실행한다. `&&`로 묶으면 테스트가 실패할 때 복구가 빠진다.

```bash
git rev-parse HEAD    # <수정 커밋>

# 수정 전 코드로 확인. 경로는 src/main처럼 테스트를 뺀 소스만 준다
git restore --source=<수정 전 커밋> --staged --worktree -- <소스 경로>
./gradlew <테스트>

# 복구. 일부러 망가뜨린 파일도 이 명령으로 되돌린다
git restore --source=<수정 커밋> --staged --worktree -- <바꾼 경로>
git status --short    # 비어 있어야 한다
```

- `--staged --worktree`를 빼지 않는다. 빼면 수정 커밋에서 지우거나 이름을 바꾼 파일이 복구 뒤에도 남는다.
- 복구하기 전에는 커밋하지 않는다. 다른 파일만 `git add`해도 옛 코드가 커밋에 들어간다.
- 중간에 끊겼으면 다른 일을 하기 전에 복구 명령부터 실행한다.
- 확인하려고 새로 만든 파일은 직접 지운다.

### 4. Push and PR (when asked)

```bash
git push -u origin <type>/<slug>
gh pr create --base develop --title "<type>: 한국어 설명" --body-file <pr.md>
```

- PR 본문은 `.github/PULL_REQUEST_TEMPLATE.md`를 따른다. `Summary`에 `의도:`(필수), `배경:`, `버린 안:`과 바꾼 내용을 쓰고, 실제로 한 체크리스트 항목만 체크하고, `Related Issue`에 `Closes #N`을 적는다.
- 리뷰에서 고치지 않고 넘긴 지적이 있으면 `Notes for Reviewer`에 "고치지 않은 지적" 목록으로 적는다. `merge-pr`이 이 목록을 이슈로 옮긴다.

## Release

### 1. Version

두 값 모두 `gradle/libs.versions.toml` `[versions]`에 있다.

- `versionName` = `yyyy.MM.ddvNN`: 배포 날짜 + 같은 날 순번(`01`부터). 오늘 태그를 센다: `git tag -l "$(date +%Y.%m.%d)v*"`. 없으면 `v01`, `v01`이 있으면 `v02`.
- `versionCode` = 현재 값 + 1.

### 2. Issue and branch

`create-issue` 스킬로 `Deploy.yml` 이슈를 만든다: 제목 `[Deploy]: <versionName> 배포`, 라벨 `배포`, 작업 종류 `신규 배포`.

```bash
git fetch origin
git switch -c release/<versionName> origin/develop
# gradle/libs.versions.toml의 versionCode, versionName을 올린다
./gradlew verifyStarter
git commit -am "chore: 버전 <versionName>로 올림"
```

이 브랜치에는 버전 올리기와 릴리스용 버그 수정만 커밋한다. 새 기능은 넣지 않는다.

### 3. Check `main` has no commits missing from `develop`

```bash
git log --oneline origin/develop..origin/main
```

출력이 없어야 한다. 있으면 지난 백머지가 빠졌거나 `develop`을 거치지 않은 커밋이다. 멈추고 사용자에게 묻는다.

### 4. PR

지난 릴리스 뒤 `develop`에 머지된 PR을 모은다.

```bash
git log --first-parent --format='%s' <지난 태그>..origin/develop
```

```bash
git push -u origin release/<versionName>
gh pr create --base main --title "release: <versionName>" --body-file <pr.md>   # Summary에 PR 목록, Closes #<배포 이슈>
```

release PR은 템플릿의 `의도:`, `배경:`, `버린 안:` 줄을 지운다. 변경마다의 의도는 각 작업 PR의 squash 커밋에 있다.

`main`으로 PR **하나만** 연다. 같은 브랜치로 `develop` PR을 동시에 열지 않는다. 첫 PR이 머지되면 브랜치가 자동 삭제되어 두 번째 PR이 깨진다.

### 5. Merge, tag, back-merge (when asked to merge)

`merge-pr` 스킬로 merge commit 머지한 뒤 `main`에 태그를 단다.

```bash
git fetch origin
git tag -a <versionName> -m "<versionName>" origin/main
git push origin <versionName>
```

태그는 머지 뒤 `origin/main`(머지 커밋)에 단다. 그 다음 백머지를 한다(아래 `Back-merge` 절).

## Hotfix

배포된 `main`의 급한 버그. 기준은 `develop`이 아니라 `main`이다. 버전은 릴리스와 같은 규칙으로 새 `versionName`을 정하고 `versionCode`를 1 올린다.

```bash
git fetch origin
git switch -c hotfix/<versionName> origin/main
# 수정, 회귀 테스트, 버전 올리기
./gradlew verifyStarter
git add <files>
git commit -F <msg.txt>    # fix: <무엇을 고쳤는지>, 빈 줄, 의도: 줄
git push -u origin hotfix/<versionName>
gh pr create --base main --title "hotfix: <versionName> <무엇을 고쳤는지>" --body-file <pr.md>
```

이슈는 `create-issue` 스킬로 `Bug.yml`을 골라 만든다. PR의 `Summary`에는 작업 PR처럼 `의도:`를 쓴다. 머지 뒤 태그 `<versionName>`을 단다. 명령은 릴리스와 같다. 그 다음 백머지를 한다.

"급해"도 `verifyStarter`와 PR은 생략하지 않는다.

## Back-merge (always after release or hotfix)

`main`에 들어간 내용을 `develop`에 되돌려 넣는다. `main`을 head로 PR을 열지 않는다. 자동 삭제 설정이 head 브랜치를 지우려 하기 때문이다. 대신 `main`에서 전용 브랜치를 만든다.

```bash
git fetch origin
git switch -c chore/back-merge-<versionName> origin/main
git push -u origin chore/back-merge-<versionName>
gh pr create --base develop --title "chore: <versionName>을 develop에 백머지" \
  --body "<versionName> 릴리스를 develop 이력에 넣는다."
```

- merge commit으로 머지한다.
- 충돌이 나면 이 백머지 브랜치에서 해결한다: `git merge origin/develop`, 충돌 해결, 커밋, 푸시.
- `gh pr create`가 커밋 차이가 없다고 하면 `develop`이 이미 최신이다. 백머지 브랜치를 지우고 끝낸다.
- 핫픽스 때 `release/*` 브랜치가 열려 있으면 `develop` 대신 그 release 브랜치로 백머지한다. `develop`에는 그 릴리스의 백머지로 들어간다.
- 끝나면 `git fetch origin && git log --oneline origin/develop..origin/main`이 아무것도 출력하지 않는지 본다.

## Handling requests

| 요청이나 상황 | 하는 일 | 이유 |
|---|---|---|
| "develop에 바로 커밋해서 푸시해" | 정책상 작업 브랜치와 PR로 간다고 한 줄로 알리고 그렇게 진행한다. 다시 지시받아도 `main`과 `develop`에는 직접 푸시하지 않는다. | 작은 수정도 CI를 거쳐야 `develop`이 깨지지 않는다. |
| "develop을 main에 PR 올려줘" | 최신 `develop`에서 `release/<versionName>`을 만들어 `main`에 PR을 연다. | `develop`을 head로 쓰면 머지 후 자동 삭제가 `develop`을 지우려 한다. |
| release·hotfix를 `develop`에도 넣어야 함 | `main` PR이 머지된 뒤 백머지 브랜치로 `develop`에 PR을 연다. | 같은 브랜치로 PR 두 개를 열면 첫 머지에서 브랜치가 지워져 두 번째 PR이 깨진다. |
| 푸시가 보호 규칙으로 거부됨 | PR 경로로 간다. `--force`나 관리자 권한을 쓰지 않는다. | 보호 규칙은 정해 둔 안전장치다. |
| 태그가 필요함 | release·hotfix가 `main`에 머지된 뒤 `origin/main`에 `<versionName>`을 단다. | 태그는 배포된 버전을 가리켜야 한다. |

## Message format

- 커밋: 아래 형식. 이슈·PR 본문: 한국어.
- PR 제목: 작업은 `<type>: 한국어 설명`, release는 `release: <versionName>`, hotfix는 `hotfix: <versionName> <내용>`, 백머지는 `chore: <versionName>을 <대상>에 백머지`.

### Commit message

```
<type>: 한국어 설명

의도: <왜 바꿨는지 한 줄>
배경: <선택. 계기가 된 버그, 리뷰, 측정 결과>
버린 안: <선택. 검토했지만 쓰지 않은 방법과 그 이유>
```

- `의도:`는 필수다. 무엇을 바꿨는지는 제목과 diff에 있다. 의도에는 diff로 알 수 없는 이유를 쓴다.
- `배경:`과 `버린 안:`은 쓸 내용이 없으면 줄을 뺀다.
- 키는 글자 그대로 줄 머리에서 시작한다. `git log --grep '^버린 안:'`으로 찾기 위해서다. 항목이 여럿이면 키 다음 줄부터 `- ` 목록으로 쓴다.
- 대화, 이슈, 코드에서 확인한 의도만 쓴다. 모르면 사용자에게 묻는다. 나중에 읽는 사람은 이 줄을 사실로 믿는다.
- 의도가 둘 이상이면 커밋을 나눈다.
- 이 저장소는 public이다. 비밀값, 알림 원문 같은 사용자 데이터, 비공개 프로젝트의 이름이나 티켓 번호를 쓰지 않는다.
- 버전 올림 커밋, git이 만드는 merge commit, 푸시 전에 합칠 `fixup!`·`squash!` 커밋은 `의도:`를 생략할 수 있다. `git revert` 커밋은 생략하지 않고 되돌리는 이유를 쓴다.

```
# 나쁜 예: 제목을 반복했다
의도: slider 값 확정을 수정한다

# 나쁜 예: 방법을 썼다
의도: 확정 호출을 finally로 옮긴다

# 좋은 예
fix: slider 조작 도중 사라져도 값 확정을 한 번 보냄

의도: 확정 때 저장하는 화면이 사용자가 마지막으로 고른 값을 잃지 않게 한다.
배경: 끌기 도중 slider가 화면에서 사라지면 onValueChangeFinished가 오지 않는 것을 테스트로 확인했다.
```

작업 PR을 squash로 머지하면 `develop`에는 PR 본문의 `의도:`, `배경:`, `버린 안:`이 남는다. 작업 커밋을 모아 PR 단위로 다시 쓴다. 머지할 때 옮기는 일은 `merge-pr` 스킬이 맡는다.

## Common mistakes

| 실수 | 결과 | 바로잡기 |
|---|---|---|
| 로컬 `develop`에서 분기 | 낡은 기준 | `git fetch` 뒤 `origin/develop`에서 분기 |
| `의도:`에 제목이나 방법을 다시 씀 | 이력만 보고 바꾼 이유를 알 수 없음 | 막으려는 문제나 얻으려는 결과를 쓴다 |
| 작업 PR을 merge commit으로 머지 | `develop`에 작업 중 커밋이 모두 쌓임 | 작업 PR은 squash |
| release·hotfix PR을 squash로 머지 | `main`과 `develop`이 다른 커밋을 가져 백머지가 충돌 | merge commit |
| release 브랜치 끝에 태그 | 태그가 `main`의 머지 커밋이 아닌 곳을 가리킴 | 머지 뒤 `origin/main`에 태그 |
| 백머지를 건너뜀 | `develop`에 올린 버전과 핫픽스가 빠짐 | release·hotfix마다 백머지 |
| `main`을 head로 백머지 PR | 자동 삭제가 `main`을 지우려 함 | `chore/back-merge-*` 브랜치 |
