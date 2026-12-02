---
id: ADR-0008
title: SecureStore (AndroidKeyStore 암호화 키-값 저장소)
status: accepted
date: 2026-11-13
deciders: Pushlog
supersedes:
superseded_by:
related_adr: [ADR-0007, ADR-0009]
related_spec:
related_architecture: [data-layer-datastore]
platforms: android
tags: [adr, security, datastore]
---

# ADR-0008: SecureStore (AndroidKeyStore 암호화 키-값 저장소)

## 맥락
토큰이나 키 같은 민감 값을 평문 DataStore·SharedPreferences에 두면 루팅 기기나 백업에서 그대로 읽힌다. 흔히 쓰던 `androidx.security:security-crypto`(`EncryptedSharedPreferences`)는 deprecated되었다. 또 Keystore는 재설치·백업 복원 뒤 키가 사라지거나, 일시적으로 실패하는 경우가 있어 호출부가 이를 구분 없이 크래시로 받으면 안 된다.

## 결정
`core:datastore`에 `SecureStore` 인터페이스를 두고, AndroidKeyStore의 AES-256/GCM 키로 값을 암호화해 별도 DataStore 파일에 저장한다.

- 구현: `DataStoreSecureStore`가 `StringCipher`(`KeystoreStringCipher`)로 암호화하고 `@SecurePreferences` DataStore(`secure_prefs`)에 쓴다.
- `get`은 예외를 던지지 않는다. 키가 사라졌거나 값이 손상되면 값을 지우고 `null`, 일시 실패면 지우지 않고 `null`을 돌려준다. 호출부는 `null`을 재입력 필요 상태로 처리한다.
- `put`은 쓰기·암호화 실패 시 예외를 던진다. UseCase가 `runSuspendCatching`으로 감싼다(ADR-0004).
- `secure_prefs` 파일은 백업 규칙에서 제외한다. 복원돼도 키가 없어 읽을 수 없기 때문이다.
- 민감 값은 반드시 `SecureStore`에 둔다(CLAUDE.md 금지 사항). `feature`는 직접 쓰지 못하고 `data`의 Repository를 거친다.

`SecureStore`의 현재 동작과 쓰는 법은 [data-layer/datastore](../architecture/data-layer/datastore.md#securestore)가 단일 출처다.

## 대안
- **`EncryptedSharedPreferences`** — 바로 쓸 수 있다. 그러나 deprecated이고, 키 손실 시 예외로 앱이 깨지는 사례가 많다.
  **→ 기각:** 유지보수가 끝난 라이브러리에 민감 값을 맡기지 않는다.
- **평문 저장 + 기기 암호화에 의존** — 단순하다. 그러나 루팅·백업 추출에 무방비다.
  **→ 기각:** 최소한의 앱 수준 암호화가 필요하다.
- **Tink** — 검증된 암호 라이브러리다. 그러나 문자열 몇 개를 암호화하는 데 의존이 크다.
  **→ 기각:** 플랫폼 `Cipher`와 Keystore로 충분하다. 요구가 늘면 다시 검토한다.

## 영향

**긍정**

- 민감 값 저장 경로가 하나로 고정된다.
- 키 손실·손상·일시 실패를 호출부가 `null` 하나로 처리한다.

**트레이드오프**

- 재설치·복원 뒤 저장 값은 사라진다(재입력 필요).
- Robolectric에 AndroidKeyStore가 없어 `KeystoreStringCipher`는 단위 테스트하지 않는다. JVM 테스트는 `FakeStringCipher`를 쓴다.

**위험·방어**

- 예외 종류 분기 순서(구체 예외 먼저)를 `KeystoreStringCipher` 주석에 둔다.
- 알림 원문은 민감 값이지만 Room에 둔다. 앱 데이터 영역 밖으로 나가지 않는 것은 ADR-0009가 다룬다.
