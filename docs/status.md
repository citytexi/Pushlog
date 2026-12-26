# 기능별 현재 상태

덮어쓰기만 한다. 이력은 남기지 않는다.

| 기능 | 상태 | 근거 |
|---|---|---|
| 프로젝트 골격 | 스타터 생성 완료. `feature:sample`·Retrofit(`core:network`) 남아 있음 | `settings.gradle.kts` |
| 디자인 시스템 | foundation 토큰과 `PushlogTheme`, 동작(버튼·칩·플로팅 버튼), 선택 컨트롤, 글자 입력, 값 조절, 바텀시트(멈춤 높이 포함), menu-sheet, popover, dialog, snackbar, 배지·알림 배지·매너온도, progress-circle, skeleton, result-section, callout, page-banner 구현됨. 나머지 피드백(#80), 시트·선택기 입력(#38), 동작 2(#34), 목록·탐색(#22), 패턴(#23)은 남아 있음 | [디자인 시스템 문서](architecture/design-system/README.md), `core:designsystem`, 상위 이슈 #17 |
| 미리보기 앱(`app-preview`) | 디버그 전용 앱 구현됨. foundation 화면과 디자인 시스템의 모든 공개 컴포넌트 화면이 있고, 누락은 빌드에서 막음. 프리뷰를 스크린샷으로 자동 캡처함 | [미리보기 문서](architecture/design-system/preview.md), `PreviewCatalog.kt`, `PreviewCoverageRulesTest` |
| 알림 수집·기록 | 설계 초안 | [설계 스펙](superpowers/specs/2026-11-13-pushlog-design.md) |
| 대화방 묶기·태그·알림창 정리·정보 추출 | 설계 초안 | 위와 같음 |
