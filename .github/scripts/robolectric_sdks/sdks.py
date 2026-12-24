"""CI 가 캐시하는 Robolectric `android-all-instrumented` jar 를 검증하고, 받고, 확인한다.

- `verify`: 목록(`jars.txt`)과 SHA-512 가 다른 jar 를 지우고, 남은 버전을 스냅샷에 적는다.
  Robolectric 은 최종 경로에 있는 jar 를 검증 없이 쓰므로, 캐시에서 복원한 jar 는 여기서 검증한다.
- `fetch`: `verify` 를 한 뒤 없는 jar 를 Maven Central 에서 재시도하며 받는다. 목록을 모두 갖춰야 0 으로 끝난다.
  Robolectric 은 내려받기를 재시도하지 않아 HTTP 429 한 번에 테스트가 실패하므로, 테스트 전에 받아 둔다.
- `report`: 스냅샷과 비교해 테스트 중에 받은 jar 를 알린다. 목록에 없거나 SHA-512 가 목록과 다르면 고칠 줄을 내고 실패한다.
"""

import argparse
import contextlib
import email.utils
import hashlib
import http.client
import os
import re
import sys
import time
import urllib.error
import urllib.request
from collections.abc import Iterator
from datetime import datetime, timezone
from pathlib import Path

VERSION_RE = re.compile(r"[A-Za-z0-9._-]+")
SHA512_RE = re.compile(r"[0-9a-f]{128}")
DEFAULT_LIST = Path(__file__).resolve().parent / "jars.txt"
BASE_URL = "https://repo1.maven.org/maven2/org/robolectric/android-all-instrumented"
MAX_ATTEMPTS = 5
FIRST_WAIT_SECONDS = 5
MAX_WAIT_SECONDS = 60
SOCKET_TIMEOUT_SECONDS = 30
CHUNK_BYTES = 1024 * 1024
LIST_ERROR = "::error file=.github/scripts/robolectric_sdks/jars.txt::"


class ListError(Exception):
    """jar 목록을 읽을 수 없거나 형식이 틀렸다."""


class DownloadError(Exception):
    """jar 하나를 받지 못했다. `reason` 은 로그에 적을 HTTP 코드나 예외 이름이다."""

    def __init__(
        self, reason: str, *, transient: bool = False, list_is_wrong: bool = False, retry_after: str | None = None,
    ):
        super().__init__(reason)
        self.reason = reason
        self.transient = transient
        self.list_is_wrong = list_is_wrong
        self.retry_after = retry_after


def say(message: str) -> None:
    # 단계가 시간 초과로 끝나도 로그가 남도록 바로 비운다
    print(message, flush=True)


def parse_list(text: str) -> dict[str, str]:
    jars: dict[str, str] = {}
    for number, raw in enumerate(text.splitlines(), start=1):
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        fields = line.split()
        if len(fields) != 2:
            raise ListError(f"{number}번째 줄: `<버전> <SHA-512>` 두 칸이 아니다")
        version, sha512 = fields
        if not VERSION_RE.fullmatch(version):
            raise ListError(f"{number}번째 줄: 잘못된 버전: {version}")
        if not SHA512_RE.fullmatch(sha512):
            raise ListError(f"{number}번째 줄: SHA-512 가 소문자 16진수 128자리가 아니다")
        if version in jars:
            raise ListError(f"{number}번째 줄: 버전이 두 번 나온다: {version}")
        jars[version] = sha512
    if not jars:
        raise ListError("항목이 하나도 없다")
    return jars


def jar_path(root: Path, version: str) -> Path:
    return root / version / f"android-all-instrumented-{version}.jar"


def sha512_of(path: Path) -> str:
    with path.open("rb") as f:
        return hashlib.file_digest(f, "sha512").hexdigest()


def installed(root: Path) -> set[str]:
    """jar 가 최종 경로에 있는 버전만 돌려준다. pom 이나 받다 만 파일만 있는 폴더는 빠진다."""
    if not root.is_dir():
        return set()
    return {folder.name for folder in root.iterdir() if jar_path(root, folder.name).is_file()}


def write_snapshot(root: Path, snapshot: Path) -> None:
    snapshot.write_text("".join(f"{version}\n" for version in sorted(installed(root))), encoding="utf-8")


def verify(root: Path, snapshot: Path, jars: dict[str, str]) -> int:
    verified = removed = 0
    present = installed(root)
    for version, expected in jars.items():
        if version not in present:
            continue
        path = jar_path(root, version)
        if sha512_of(path) == expected:
            verified += 1
            continue
        path.unlink()
        removed += 1
        say(
            f"::warning::SHA-512가 목록과 달라 지웠다: {version}. 런마다 되풀이되면 "
            "gh cache list --key gradle-robolectric-sdks- 로 키를 찾아 gh cache delete <키> 로 이 캐시만 지운다"
        )
    write_snapshot(root, snapshot)
    say(f"robolectric sdks: verified={verified}/{len(jars)} removed={removed}")
    return 0


def retry_wait(attempt: int, retry_after: str | None, now: datetime) -> float | None:
    """`attempt` 번째 시도가 실패한 뒤 기다릴 초. 기본 대기와 `Retry-After` 중 긴 쪽이다.

    상한을 넘으면 None 이다. 막힌 IP 는 하루 가까운 값을 받으므로 짧게 다시 시도해도 풀리지 않는다.
    """
    wait: float = FIRST_WAIT_SECONDS * 2 ** (attempt - 1)
    if retry_after:
        # 읽지 못하는 값은 무시한다. 음수와 지난 날짜는 기본 대기보다 작아 쓰이지 않는다
        with contextlib.suppress(ValueError, OverflowError):
            wait = max(wait, _retry_after_seconds(retry_after.strip(), now))
    return wait if wait <= MAX_WAIT_SECONDS else None


def _retry_after_seconds(value: str, now: datetime) -> float:
    if value.isdecimal():
        return int(value)
    until = email.utils.parsedate_to_datetime(value)
    if until.tzinfo is None:
        until = until.replace(tzinfo=timezone.utc)
    return (until - now).total_seconds()


@contextlib.contextmanager
def _network_errors() -> Iterator[None]:
    """네트워크 예외를 `DownloadError` 로 바꾼다.

    `URLError` 와 `TimeoutError` 는 `OSError` 라서, 파일을 쓰는 코드까지 감싸면 디스크 부족도 재시도하게 된다.
    """
    try:
        yield
    except urllib.error.HTTPError as e:
        e.close()
        raise DownloadError(
            str(e.code),
            transient=e.code in (408, 429) or e.code >= 500,
            list_is_wrong=e.code in (404, 410),
            retry_after=e.headers.get("Retry-After"),
        ) from e
    except (OSError, http.client.HTTPException) as e:
        raise DownloadError(type(e).__name__, transient=True) from e


def _download(url: str, path: Path, expected: str, open_url) -> None:
    """검증한 jar 만 최종 경로에 둔다. 실패하면 `DownloadError` 를 던지고 받던 파일을 지운다."""
    part = path.with_name(path.name + ".part")
    try:
        path.parent.mkdir(parents=True, exist_ok=True)
        with _network_errors():
            response = open_url(url, timeout=SOCKET_TIMEOUT_SECONDS)
        with response, part.open("wb") as out:
            sha512 = _copy(response, out)
        if sha512 != expected:
            raise DownloadError("sha512-mismatch", list_is_wrong=True)
        os.replace(part, path)
    except OSError as e:
        raise DownloadError(type(e).__name__) from e
    finally:
        with contextlib.suppress(OSError):
            part.unlink()


def _copy(response, out) -> str:
    """응답을 `out` 에 나눠 쓰고 SHA-512 를 돌려준다."""
    digest = hashlib.sha512()
    received = 0
    while True:
        with _network_errors():
            chunk = response.read(CHUNK_BYTES)
        if not chunk:
            break
        out.write(chunk)
        digest.update(chunk)
        received += len(chunk)
    # read(n) 은 연결이 일찍 끊겨도 예외 없이 끝날 수 있어 크기를 직접 비교한다
    length = response.headers.get("Content-Length")
    if length and length.isdecimal() and received < int(length):
        raise DownloadError(http.client.IncompleteRead.__name__, transient=True)
    return digest.hexdigest()


def _download_with_retry(root: Path, version: str, expected: str, open_url, sleep) -> None:
    path = jar_path(root, version)
    url = f"{BASE_URL}/{version}/{path.name}"
    attempt = 1
    while True:
        try:
            return _download(url, path, expected, open_url)
        except DownloadError as e:
            if not e.transient or attempt == MAX_ATTEMPTS:
                raise
            wait = retry_wait(attempt, e.retry_after, datetime.now(timezone.utc))
            if wait is None:
                raise
            attempt += 1
            say(f"robolectric sdks: retry {version} attempt={attempt}/{MAX_ATTEMPTS} wait={wait:.0f}s reason={e.reason}")
            sleep(wait)


def fetch(
    root: Path, snapshot: Path, jars: dict[str, str], *, open_url=urllib.request.urlopen, sleep=time.sleep,
) -> int:
    verify(root, snapshot, jars)
    present = installed(root)
    fetched = 0
    code = 0
    for version, expected in jars.items():
        if version in present:
            continue
        try:
            _download_with_retry(root, version, expected, open_url, sleep)
        except DownloadError as e:
            if e.list_is_wrong:
                say(f"{LIST_ERROR}Robolectric SDK jar를 받을 수 없다. 목록의 이 줄을 고친다: {version} reason={e.reason}")
            else:
                say(
                    "::warning::Robolectric SDK jar를 받지 못했다. 다음 develop 런이 다시 시도한다: "
                    f"{version} reason={e.reason}"
                )
            code = 1
            break
        fetched += 1
        # 단계가 시간 초과로 끝나도 report 가 이 jar 를 테스트 중에 받은 것으로 세지 않게 받을 때마다 적는다
        write_snapshot(root, snapshot)
    write_snapshot(root, snapshot)
    say(f"robolectric sdks: fetched={fetched} present={len(installed(root) & jars.keys())}/{len(jars)}")
    return code


def report(root: Path, snapshot: Path, jars: dict[str, str]) -> int:
    try:
        before = set(snapshot.read_text(encoding="utf-8").splitlines())
    except OSError as e:
        print(f"스냅샷을 읽을 수 없다: {e}", file=sys.stderr, flush=True)
        return 2
    present = installed(root)
    downloaded = present - before
    say(f"robolectric sdks: before={len(before)} downloaded={len(downloaded)}")
    for version in sorted(downloaded):
        say(f"robolectric sdks: downloaded {version}")

    failed = False
    for version in sorted(present):
        if version not in jars:
            sha512 = sha512_of(jar_path(root, version))
            say(f"{LIST_ERROR}목록에 없는 Robolectric SDK jar를 받았다. 이 줄을 더한다: {version} {sha512}")
            failed = True
        elif version in downloaded:
            # Robolectric 은 받은 jar 를 Maven Central 의 .sha512 로 검증한다. 다르면 목록이 틀린 것이다
            sha512 = sha512_of(jar_path(root, version))
            if sha512 != jars[version]:
                say(f"{LIST_ERROR}목록의 SHA-512가 받은 jar와 다르다. 이 줄로 고친다: {version} {sha512}")
                failed = True
    return 1 if failed else 0


COMMANDS = {"verify": verify, "fetch": fetch, "report": report}


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("command", choices=COMMANDS)
    parser.add_argument("--dir", required=True, help="jar 폴더. ~ 를 푼다")
    parser.add_argument("--snapshot", required=True, type=Path, help="테스트 전에 있던 버전을 적는 파일")
    parser.add_argument("--list", default=DEFAULT_LIST, type=Path, help="jar 목록")
    args = parser.parse_args(argv)
    try:
        jars = parse_list(args.list.read_text(encoding="utf-8"))
    except (OSError, UnicodeDecodeError, ListError) as e:
        print(f"jar 목록을 읽을 수 없다: {args.list}: {e}", file=sys.stderr, flush=True)
        return 2
    return COMMANDS[args.command](Path(args.dir).expanduser(), args.snapshot, jars)


if __name__ == "__main__":
    sys.exit(main())
