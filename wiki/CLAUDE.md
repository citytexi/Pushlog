# 위키 운영 진입점

위키 작업(ingest/query/lint/research/delete-source 중 하나, 또는 `wiki/` 아래
파일 편집)을 시작하기 전에 `wiki/script/route.py`를 돌린다. 작업마다 읽어야 할
규약과 페이지가 달라서, 돌리지 않으면 필요한 문서를 빠뜨리기 쉽다. 데이터 계약은
여기서 되풀이하지 않는다. 정본은 `wiki/conventions.md`다.

## 라우팅 절차 — 6단계

1. 요청을 아래 **의도 7종** 중 하나로 분류한다. 확신이 서지 않으면
   `unclear`로 둔다.
2. 아래 명령으로 `required`·`reference` 후보를 받는다.

   ```
   python3 wiki/script/route.py --intent <의도> [--seed <저장소상대경로> ...] [--json]
   ```

3. 키워드로 관련 페이지를 더 찾아야 하면 `python3 docs/script/search.py "<검색어>" --scope wiki`로
   후보를 받는다. 결과의 경로(`wiki/pages/...`)를 그대로 seed 후보에 더한다.
4. seed(`required` 페이지, `--seed`로 넘긴 페이지, 3번 결과)가 정해지면
   `--seed <저장소상대경로>`를 붙여 같은 명령을 다시 돌려 출처 중복 확장을
   받는다.
5. `required`만 읽는다. `reference`는 필요할 때만 연다. 이번 작업에 적용할
   규약이 무엇인지 이 시점에 명시한다.
6. 작업이 끝나면 "작업 후" 절차를 따른다.

## 의도 7종 — 판정 기준

- **ingest** — `wiki/raw/`의 새 원본을 위키 페이지로 통합하는 요청.
- **query** — 기존 위키 내용을 조회·답하는 요청. 기존 서술은 고치지 않는다.
  다시 쓸 분석이나 문답은 `synthesis/`·`queries/`에 저장하고, 이때 필요한
  `index.md` 등록, 관련 페이지 링크, `wiki/log.md` 기록은 한다.
- **research** — 위키에 없는 지식을 웹 검색으로 메우려는 요청. 결과는
  `wiki/raw/`에 먼저 저장한 뒤 ingest로 이어진다.
- **delete-source** — 사용자가 `wiki/raw/`에서 원본을 이미 지웠고, 연결된
  위키 페이지를 정리해야 하는 요청.
- **lint** — 위키의 위반과 모순을 점검하는 요청. 먼저 바꾸지 않고 점검한 뒤,
  `wiki/references/lint-rules.md`가 허용하는 수정과 미결 등록만 한다. 남길 만한
  발견이 있으면 보고서를 `synthesis/`에 저장하고 `index.md` 등록과 `wiki/log.md`
  기록을 한다.
- **schema-change** — `wiki/conventions.md`가 정의하는 데이터 계약 자체
  (필드, 값 집합, 디렉토리 배치 등)를 바꾸는 요청.
- **unclear** — 위 여섯 중 어디에도 확신이 서지 않는 요청.

## 멈출 조건

`route.py`의 종료 코드가 아래 두 코드(3, 4) 중 하나면 **진행하지 않고
사용자에게 확인한다.** 4 아래 나열된 항목들은 별개의 정지 조건이 아니라 4
하나가 갈리는 원인들이다.

- **3** — 의도가 `unclear`다. 의도를 짐작으로 채우지 않는다. 단, `--seed`를
  함께 넘겼는데 그 seed가 해석되지 않으면 3이 아니라 4가 뜬다 — seed 오류가
  의도 불명보다 먼저, 그리고 우선해서 걸린다(아래 2번째 항목).
- **4** — 라우팅 입력이 잘못됐다. 표준 출력이 아니라 표준 오류의 메시지를 읽고
  원인을 가린다.
  - 의도를 모른다 → 오타면 정정하고, 허용된 7종 중에서 다시 고른다.
  - `--seed`가 수집된 페이지가 아니다 → 저장소 상대 경로로 고친다. `[[이름]]`은
    경로가 아니므로 그대로 넘기지 않는다. 의도가 `unclear`라도 이 검사는 건너뛰지
    않는다.
  - `routing.json`이 실재하지 않는 경로를 가리키거나 `expansion` 블록이
    불완전하다 → 맵을 고친다.
  - `routing.json` 자체가 없거나 JSON 문법이 깨졌다 → 파일 경로와 문법을
    확인한다. 이 경우도 트레이스백이 아니라 이 코드로 끝난다.

(참고: **0**은 정상, **2**는 저장소 루트가 아닌 곳에서 실행했다는 뜻이다 —
저장소 루트로 이동한 뒤 다시 돈다.)

## 읽기 폭

`route.py` 출력의 `required`가 7개를 넘으면 라우팅이 과하다는 신호다(스크립트가
직접 이 임계치로 경고를 낸다) — 그래도 읽기는 진행하되, 아래 "라우팅 실패 기록"
절차를 따른다.

## 작업 후

`python3 wiki/script/lint.py`로 위반 0건을 확인한다.

개념 그래프 도구(graphify)는 쓰지 않는다. 이 위키는 작고, 관계는 `[[링크]]`와
`route.py`의 출처 중복 확장, `docs/script/search.py`의 키워드 검색으로 충분하다.
그래프를 쓰면 페이지가 바뀔 때마다 다시 만들어야 하고, 그 비용이 검색 이득보다 크다.

## 라우팅 실패 기록

작업 중 라우팅 맵이 놓친 문서를 열었거나, 반대로 필요 없는 문서까지
`required`로 끌려왔다면 `wiki/routing-misses.md`에 적고
`wiki/routing.json`을 고친다. 기록하지 않으면 같은 실패가 반복된다.

## 더 읽을 곳

- **데이터 계약(필드, 값, 디렉토리 배치, frontmatter, 민감 데이터 등급)** —
  `wiki/conventions.md`가 정본이다. 이 문서와 어긋나면 `conventions.md`가
  옳다.
- **긴 절차** — `wiki/references/ingest-checklist.md`,
  `wiki/references/cascade-delete.md`, `wiki/references/lint-rules.md`,
  `wiki/references/research.md`. 해당 의도로 라우팅하면 `route.py`가 알맞은
  파일을 `reference`로 알려준다.
