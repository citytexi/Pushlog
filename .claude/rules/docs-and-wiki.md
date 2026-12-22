---
paths:
  - "docs/**"
  - "wiki/**"
---

# 문서 규칙 (`docs/`, `wiki/`)

- `docs/`는 **구현 문서**다. 무엇을 어떻게 만들었고 왜 그렇게 했는지 남긴다.
- `wiki/`는 **제품 스펙·기획**이다. 무엇을 만들기로/만들지 않기로 했고 그 판단이 언제 왜 바뀌었는지 남긴다. 의존 방향은 `docs/` → `wiki/` 단방향이다.
- 코드로 복원할 수 없는 것만 적는다. 코드에서 바로 나오는 사실, 변경 이력 나열은 적지 않는다.
- 구현 미결은 `docs/synthesis/open-questions.md`, 기획 미결은 `wiki/open-questions.md` 한 곳에서만 추적한다.
- 문서를 고친 뒤 `python3 docs/script/check_links.py docs`와 `python3 wiki/script/lint.py`를 둘 다 돌려 깨진 링크와 위반이 0건인지 확인한다.
