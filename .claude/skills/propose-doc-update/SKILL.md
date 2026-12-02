---
name: propose-doc-update
description: Use when a change in the Pushlog repo adds or removes a module, adds a dependency or library to the version catalog, changes `settings.gradle.kts`, `build-logic/` or `ModuleRules`, changes a layer rule or Konsist rule, picks a storage or navigation approach, or when a hook reminds you about structural files. Proposes a new ADR or an architecture doc update; it never writes them without approval. Keywords - ADR 추가, 문서 갱신, 구조 결정, 새 모듈, 라이브러리 도입, 의존성 추가, 계층 규칙 변경, 저장소 선택.
---

# Propose Doc Update

## Overview

구조 결정은 코드보다 문서가 먼저 낡는다. 이 스킬은 작업 중 구조 신호를 보면 기존 ADR과 architecture 문서를 찾아 읽고, 무엇을 새로 쓰거나 고쳐야 하는지 **제안만** 한다.

- ADR(`docs/adr/`)은 "왜"다: 결정, 대안, 트레이드오프.
- architecture(`docs/architecture/`)는 "어떻게"다: 현재 규칙과 절차. 모듈 표, 허용 의존 표, 토큰 표의 단일 출처다.
- 사용자가 받아들이기 전에는 문서를 쓰지 않는다. 결정의 주인은 사용자다. Claude가 혼자 쓴 ADR은 사용자가 내리지 않은 결정을 기록으로 굳힌다.

## Signals

아래 중 하나라도 보이면 이 스킬을 쓴다.

| 신호 | 보통 필요한 것 |
|---|---|
| `settings.gradle.kts`에 모듈 추가·삭제 | `module-structure.md` 모듈 표 갱신. 새 종류의 모듈이면 ADR |
| `ModuleRules`의 허용 의존 변경 | `module-structure.md` 의존 표 갱신 + ADR-0001 갱신 또는 새 ADR |
| `gradle/libs.versions.toml`에 새 라이브러리 | 대안이 있던 선택(DI, 저장소, 이미지 로딩, 직렬화 등)이면 새 ADR. 기존 라이브러리 버전 올림은 대개 필요 없음 |
| `build-logic/`에 convention plugin 추가·변경 | `build-and-release.md` 또는 `dependency-injection.md` 갱신. 규칙이 바뀌면 ADR-0002 |
| Konsist 규칙 추가·완화 | 해당 architecture 문서와 `module-structure.md` "검사 위치" 표. 계층 규칙 변경이면 ADR |
| 저장소 선택(Room 테이블 구성, 새 DataStore, 파일 저장) | `data-layer/` 갱신. ADR-0007·0010이 "별도 ADR로 남긴다"고 한 항목이면 새 ADR |
| 화면 이동 방식 결정 | `navigation-flow.md` 갱신, ADR-0006 갱신 |
| 기기 밖으로 데이터를 보내는 경로(Crashlytics 키, Analytics 이벤트, 네트워크) | ADR-0009 대조. 범위를 넓히면 반드시 사용자 확인 |
| `docs/synthesis/open-questions.md` 항목이 정해짐 | 항목을 닫고 해당 문서 갱신. 구조 결정이면 ADR |

신호가 아닌 것: 버그 수정, 같은 패턴을 따르는 새 화면, 버전 올림, 이름 변경. 이런 변경은 제안하지 않는다. 제안이 잦으면 무시당한다.

## Procedure

1. **기존 문서를 찾는다.** 새로 쓰기 전에 이미 다룬 문서가 있는지 본다.

   ```bash
   sed -n '/^| \[/p' docs/adr/README.md                 # ADR 인덱스
   grep -rln '<키워드>' docs/adr docs/architecture
   python3 docs/script/search.py "<키워드>" --scope docs
   ```

   ADR frontmatter의 `related_architecture`와 architecture 문서의 `related_adr`로 짝을 따라간다.

2. **어느 경우인지 고른다.**
   - 기존 결정 안의 변경: architecture 문서만 고친다.
   - 기존 결정을 보강하거나 번복: 그 ADR 본문을 최종 상태로 고친다. 이력을 쌓지 않는다(`docs/adr/template.md` 작성 규칙).
   - 기존 결정을 대체: 새 ADR + 구 ADR `status: superseded`, `superseded_by`.
   - 새 결정: 새 ADR + 관련 architecture 문서.

3. **제안을 보여 준다.** 쓰지 않고 아래 형식으로 사용자에게 묻는다.

   ```
   문서 갱신 제안
   - 신호: <무엇을 바꿨나>
   - 기존 문서: <ADR-NNNN, architecture/<id>.md 또는 "없음">
   - 제안: <새 ADR "NNNN-<slug>" | ADR-NNNN 본문 갱신 | architecture/<id>.md의 <절> 갱신>
   - 담을 내용: <결정 한 문장, 검토한 대안, 바뀌는 규칙>
   - 지금 쓸까요, 이 PR 뒤로 미룰까요?
   ```

   결정 자체가 아직 안 정해졌으면 쓰지 말고 `docs/synthesis/open-questions.md`에 올릴지 묻는다.

4. **받아들이면 쓴다.**
   - 새 ADR: `docs/adr/template.md`를 복사한다. 번호는 인덱스의 마지막 번호 + 1. `docs/adr/README.md` 인덱스에 같은 커밋으로 한 줄 추가한다.
   - architecture 문서: `docs/architecture/template.md` frontmatter를 따른다. 코드와 대조했으면 `verified`를 오늘 날짜로 바꾼다.
   - 양쪽 frontmatter를 함께 고친다: 문서의 `related_adr`, ADR의 `related_architecture`(문서 `id`).
   - `python3 docs/script/check_links.py docs`가 0건인지 본다.

## Writing rules

- 근거는 파일명 + 심볼명으로 쓴다. 라인번호, 파일 개수, 사용 횟수, 진행률은 쓰지 않는다(`docs/adr/README.md`).
- 표의 단일 출처는 architecture 문서다. ADR에 모듈 표나 토큰 표를 복사하지 않고 링크한다.
- `deciders`에 실명을 쓰지 않는다. 공개 저장소다.
- 코드에서 바로 나오는 사실은 쓰지 않는다. 왜 그렇게 했는지, 무엇을 하지 않기로 했는지를 쓴다.
- 알림 원문·발신자·대화방 이름을 예시로도 쓰지 않는다.
