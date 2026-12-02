# 문서 작업 로그

점검·lint·구조 변경의 시간순 기록. append-only다.

- 2026-11-13 — `docs/`·`wiki/` 두 갈래 구조 도입. `AGENTS.md`의 모듈·의존·MVI·feature 추가·데이터 계층·빌드 절을 `docs/architecture/`로 옮겼다.
- 2026-11-13 — `docs/script/search.py`가 위키 페이지(`wiki/pages`)도 검색한다(`--scope`). 위키의 graphify 연동을 뺐다.
- 2026-12-02 — architecture 세분화: `navigation-flow`·`data-flow`·`dependency-injection` 추가, `data-layer`를 디렉터리(`README`·`database`·`datastore`)로 나눔, `adding-feature`의 nav2 절 삭제. ADR과 `related_adr`/`related_architecture` 상호 링크. 구조 신호에서 문서 갱신을 제안하는 `propose-doc-update` 스킬과 리마인드 훅 추가.
