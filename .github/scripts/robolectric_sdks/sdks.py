"""CI 가 캐시하는 Robolectric `android-all-instrumented` jar 를 검증하고 확인한다.

- `verify`: 목록(`jars.txt`)과 SHA-512 가 다른 jar 를 지우고, 남은 버전을 스냅샷에 적는다.
  Robolectric 은 최종 경로에 있는 jar 를 검증 없이 쓰므로, 캐시에서 복원한 jar 는 여기서 검증한다.
- `report`: 스냅샷과 비교해 테스트 중에 받은 jar 를 알린다. 목록에 없거나 SHA-512 가 목록과 다르면 고칠 줄을 내고 실패한다.
"""

import argparse
import hashlib
import re
import sys
from pathlib import Path

VERSION_RE = re.compile(r"[A-Za-z0-9._-]+")
SHA512_RE = re.compile(r"[0-9a-f]{128}")
DEFAULT_LIST = Path(__file__).resolve().parent / "jars.txt"
LIST_ERROR = "::error file=.github/scripts/robolectric_sdks/jars.txt::"


class ListError(Exception):
    """jar 목록을 읽을 수 없거나 형식이 틀렸다."""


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


COMMANDS = {"verify": verify, "report": report}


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
