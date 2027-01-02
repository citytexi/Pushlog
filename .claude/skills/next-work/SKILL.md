---
name: next-work
description: Use when the user asks what to work on next in the Pushlog repo, or asks for a prompt to start the next session. Read-only. Not for starting or resuming an issue (work-issue) or creating one (create-issue). Keywords - 다음 작업 추천, 뭐 할까, 다음 세션 프롬프트, 진행할 작업 하나 추천.
---

# Next Work

## Overview

다음에 할 이슈를 하나 추천하고, 새 세션에 붙여 넣을 프롬프트를 준다. 조회만 한다. 브랜치, 이슈, 파일을 바꾸지 않고 작업을 시작하지도 않는다.

사용자가 할 이슈를 이미 정하고 프롬프트만 달라고 했으면 그 이슈로 2단계의 확인과 3단계만 한다.

## Steps

### 1. Collect

```bash
git fetch -q origin
gh issue list -R citytexi/Pushlog --state open --limit 200 \
  --json number,title,labels,parent,subIssues,blockedBy \
  --jq '.[] | "#\(.number) \(.title) | 라벨 \([.labels[].name] | join(",")) | 상위 \(.parent.number // "없음") | 열린 하위 \([.subIssues.nodes[] | select(.state == "OPEN") | .number]) | 막는 이슈 \([.blockedBy.nodes[] | select(.state == "OPEN") | .number])"'
gh pr list -R citytexi/Pushlog --json number,title,headRefName,closingIssuesReferences
git status -sb
git branch -vv
```

열린 이슈 중 `.superpowers/work-issue/<번호>/progress.md`가 있는 것은 그 기록도 읽는다. 기록은 이 기기에만 있으므로 없다고 해서 시작하지 않은 이슈라고 단정하지 않는다.

### 2. Choose one

먼저 아래 이슈를 뺀다.

- 열린 이슈에 막힌 이슈
- 열린 하위 이슈가 있는 상위 이슈. 그 하위 이슈를 후보로 본다
- 열린 PR이 닫을 이슈. 머지나 리뷰가 남았다고 따로 알린다

남은 후보는 아래 순서로 견준다. 앞 기준에서 갈리면 뒤 기준은 보지 않는다.

1. 시작했다가 끝나지 않은 이슈. 작업 브랜치나 진행 기록이 있고 PR이 없는 이슈다
2. 사용자가 겪는 버그나 `develop`의 CI 실패
3. 다른 열린 이슈를 많이 막고 있는 이슈
4. 이미 진행 중인 상위 이슈를 끝내는 데 필요한 이슈

기준으로 갈리지 않으면 그렇다고 말하고, 하나를 고른 이유를 적는다. 구현하기 쉽다는 것은 이유로 쓰지 않는다.

고른 이슈는 본문과 코멘트를 읽어 지금 시작할 수 있는지 확인한다. 본문에만 `선행: #<N>`이 적힌 기존 이슈도 있다. 시작할 수 없으면 다음 후보로 넘어간다. 사용자가 답해야 시작할 수 있는 이슈는 추천할 수 있지만, 그 질문을 보고의 3번에 적는다. 남은 후보가 없으면 추천하지 않고 그 이유를 알린다.

```bash
gh issue view <N> -R citytexi/Pushlog --json title,body,comments \
  --jq '.title, .body, (.comments[] | "--- \(.createdAt)\n\(.body)")'
```

### 3. Report

아래를 짧게 알리고 끝낸다. 시작할지 묻지 않는다.

1. 추천 이슈 하나: 번호, 제목, 링크
2. 고른 기준과 근거. 다른 후보가 있었으면 밀린 이유를 한 줄씩, 많아도 두 개
3. 먼저 처리할 것: 열린 PR, 커밋하지 않은 변경, 사용자만 정할 수 있는 것. 없으면 뺀다
4. 프롬프트

프롬프트는 코드 블록 하나로 준다.

```
이슈 #<N> 진행해.
- <이슈에 없는 사실이나 이 대화에서 사용자가 정한 것>
```

- 둘째 줄부터는 쓸 내용이 있을 때만 적는다.
- 이슈, `CLAUDE.md`, 스킬에 이미 있는 내용은 옮기지 않는다. 같은 규칙을 두 곳에 두면 어긋난다.
- 이슈에 남길 만한 사실이면 이슈 코멘트로 남기자고 제안한다.
- 사용자가 하지 않은 승인을 적지 않는다. 새 세션은 프롬프트를 사용자의 말로 읽는다.
