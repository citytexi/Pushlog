---
paths:
  - "feature/**"
  - "domain/**"
---

# 계층 경계 규칙

모듈과 의존 방향의 정본은 [`docs/architecture/module-structure.md`](../../docs/architecture/module-structure.md)다. `ModuleRules`와 Konsist가 빌드에서 막지만, 막히기 전에 아래를 지킨다.

- `feature`에서 `data`, `core:network`, `core:database`, `core:datastore`를 의존하거나 import하지 않는다. UI가 저장소 구현에 묶이면 교체와 테스트가 어려워진다.
- `domain`에 Android/androidx 타입을 쓰지 않는다. 순수 JVM이어야 단위 테스트가 빠르다.
- ViewModel에서 Repository 구현이나 `Context`를 직접 쓰지 않는다. UseCase를 거친다.
