---
id: data-layer-datastore
title: 데이터 계층: DataStore 설정과 SecureStore
category: architecture
status: living
platforms: android
verified: 2026-12-02
related_spec: [docs/superpowers/specs/2026-11-13-pushlog-design.md]
related_adr: [ADR-0007, ADR-0008]
related_architecture: [data-layer, dependency-injection]
related_code: [SettingsDataSource, SecureStore, DataStoreSecureStore, KeystoreStringCipher, DecryptResult, DataStoreModule, SecurePreferences, SettingsPreferences]
tags: [architecture, data, datastore, security]
---

# 데이터 계층: DataStore 설정과 SecureStore

> Preferences DataStore를 고른 이유는 [ADR-0007](../../adr/0007-room-datastore-local-storage.md), Keystore 암호화 저장소는 [ADR-0008](../../adr/0008-secure-store-keystore.md)이 다룬다.

`core:datastore`에는 Preferences DataStore가 두 개 있다. 둘 다 `DataStoreModule`이 `@Singleton`으로 만들고, qualifier로 구분한다.

| DataStore | qualifier | 파일 | 쓰는 클래스 | 용도 |
|---|---|---|---|---|
| 설정 | `@SettingsPreferences` | `settings` | `SettingsDataSource` | 평문 설정 |
| 보안 | `@SecurePreferences` | `secure_prefs` | `DataStoreSecureStore`만 | 암호화한 민감 값 |

- 둘 다 `ReplaceFileCorruptionHandler { emptyPreferences() }`를 쓴다. 파일이 손상되면 빈 값으로 바꾼다. 모든 읽기가 계속 실패하는 것보다 설정 초기화가 낫다.
- `feature`는 `core:datastore`를 쓸 수 없다. `data`의 `*RepositoryImpl`이 주입받고 `domain`의 Repository 인터페이스로 감싸 노출한다. `app`의 `MainViewModel`만 스플래시 때문에 `SettingsDataSource`를 직접 받는다.

## 일반 설정 키 추가

`SettingsDataSource`에 키와 읽기·쓰기 함수를 추가한다.

- 키는 `private companion object`에 `longPreferencesKey("...")` 같은 상수로 둔다(`LAST_REFRESHED_AT`). 키 문자열은 저장된 이름이라 배포 뒤 바꾸지 않는다.
- 읽기는 `Flow`로 연다. `IOException`은 빈 설정으로 바꿔 수집자가 죽지 않게 한다(`lastRefreshedAt`의 `catch`).
- 쓰기는 `suspend` 함수로 `dataStore.edit { }`을 부른다.
- 토큰, 비밀번호, API 키처럼 새면 안 되는 값은 여기 두지 않는다. 아래 `SecureStore`를 쓴다.

## SecureStore

`SecureStore`는 값을 AndroidKeyStore 키로 암호화해 `secure_prefs`에 저장하는 key-value 저장소다. 구현은 `DataStoreSecureStore`, 암호화는 `KeystoreStringCipher`(`StringCipher`)다.

```kotlin
interface SecureStore {
    suspend fun get(key: String): String?   // 없거나 지금 읽을 수 없으면 null. 예외를 던지지 않음
    suspend fun put(key: String, value: String)   // 쓰기/암호화 실패 시 예외
    suspend fun remove(key: String)
}
```

- 모든 호출은 `suspend`다. 암호화·복호화(Keystore binder IPC)는 주입받은 `@Dispatcher(IO)`에서 돈다.
- 복호화 결과는 `DecryptResult` 셋 중 하나다.
  - `Unreadable`: 키가 사라졌거나(재설치, 백업 복원) 값이 손상됐다. 값을 지우고 `null`을 돌려준다. 그 사이에 새로 쓴 값은 지우지 않는다(`removeIfUnchanged`). 호출부는 `null`을 "로그인 필요" 같은 재입력 상태로 처리한다.
  - `Unavailable`: Keystore가 잠깐 실패했다(`KeyStoreException`, `ProviderException`). 값은 지우지 않고 `null`을 돌려준다. 다음 호출에서 다시 읽힐 수 있다. 파일을 읽지 못할 때도 같다.
  - `Success`: 평문을 돌려준다.
- `put`은 파일 쓰기(`IOException`)나 암호화(`GeneralSecurityException`, `ProviderException`)가 실패하면 예외를 던진다. `*RepositoryImpl`은 이 예외를 그대로 두고 UseCase가 `runSuspendCatching`으로 감싼다([data-flow.md](../data-flow.md)).

## 백업 제외

`secure_prefs` 파일은 백업에서 뺀다(`app/src/main/res/xml/backup_rules.xml`, `data_extraction_rules.xml`의 `datastore/secure_prefs.preferences_pb`). 복원된 기기에는 그 Keystore 키가 없어 어차피 읽지 못한다. 그래서 `DataStoreModule.SECURE_PREFS_NAME`은 바꾸지 않는다. 바꾸면 백업 규칙도 함께 바꿔야 한다.
