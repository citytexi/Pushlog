"""GitHub Actions 캐시를 정리한다.

- `--ref`: 그 ref 의 캐시 중 키 끝 커밋 SHA 만 다른 묶음마다 최신 하나만 남긴다.
  `setup-gradle` 은 실행마다 `<접두사>-<SHA>` 키로 새 캐시를 저장하므로, 옛 것은 다시 쓰이지 않고 한도만 차지한다.
- `--ref --discard-sha <SHA> --job <잡 id>`: 그 잡이 그 커밋에서 저장한 Gradle User Home 캐시를 지운다.
  `setup-gradle` 은 잡이 실패해도 캐시를 저장하므로, 실패한 런의 거의 빈 캐시가 묶음의 최신이 되어 PR 런이 그것을 복원한다.
  이 항목을 지우면 직전 정상 캐시가 다시 최신이 되고, 같은 SHA 로 다시 돌린 런이 캐시를 새로 저장할 수 있다.
- `--all`: `gradle-` 로 시작하는 키를 모두 지운다. `setup-gradle` 이 저장한 캐시와 Robolectric SDK jar 캐시다. 캐시가 깨졌다고 의심될 때 쓴다.
"""

import argparse
import json
import re
import subprocess
import sys

REPO_RE = re.compile(r"[A-Za-z0-9_.\-]+/[A-Za-z0-9_.\-]+")
SHA_RE = re.compile(r"[0-9a-f]{40}")
SHA_SUFFIX_RE = re.compile(r"(.+)-([0-9a-f]{40})")
JOB_RE = re.compile(r"[A-Za-z0-9_\-]+")
GRADLE_KEY_PREFIX = "gradle-"
HOME_KEY_PREFIX = "gradle-home-"


def select_superseded(caches: list[dict], ref: str) -> list[dict]:
    """ref 가 같고 SHA 접미사를 뗀 접두사가 같은 묶음에서 최신(created_at, 같으면 id 큰 쪽)을 뺀 나머지를 돌려준다.

    SHA 접미사가 없는 키(내용 해시로 공유하는 항목 등)는 대상이 아니다.
    """
    groups: dict[str, list[dict]] = {}
    for c in caches:
        if c.get("ref") != ref:
            continue
        m = SHA_SUFFIX_RE.fullmatch(c.get("key", ""))
        if m:
            groups.setdefault(m.group(1), []).append(c)
    superseded = []
    for members in groups.values():
        # ISO 8601 UTC 문자열은 사전순이 시간순이다
        members.sort(key=lambda c: (c["created_at"], c["id"]))
        superseded.extend(members[:-1])
    return sorted(superseded, key=lambda c: c["id"])


def select_gradle(caches: list[dict]) -> list[dict]:
    """`gradle-` 로 시작하는 키만 돌려준다. `setup-gradle` 이 저장한 캐시와 Robolectric SDK jar 캐시다.

    다른 Actions 캐시는 건드리지 않는다.
    """
    return [c for c in caches if c.get("key", "").startswith(GRADLE_KEY_PREFIX)]


def select_job_home(caches: list[dict], ref: str, sha: str, job: str) -> list[dict]:
    """ref 가 같고 키가 `gradle-home-…|<job>[…]-<sha>` 인 Gradle User Home 캐시를 돌려준다.

    내용 해시로 키를 정하는 추출 항목(dependencies, transforms 등)은 다른 잡과 공유될 수 있어 대상이 아니다.
    home 캐시가 없어지면 그 항목들은 아무도 가리키지 않게 되어 GitHub 만료 정책으로 사라진다.
    """
    selected = []
    for c in caches:
        key = c.get("key", "")
        if c.get("ref") != ref or not key.startswith(HOME_KEY_PREFIX):
            continue
        m = SHA_SUFFIX_RE.fullmatch(key)
        if m and m.group(2) == sha and f"|{job}[" in m.group(1):
            selected.append(c)
    return sorted(selected, key=lambda c: c["id"])


def gh_api(*args: str) -> str:
    return subprocess.run(["gh", "api", *args], check=True, capture_output=True, text=True).stdout


def list_caches(repo: str) -> list[dict]:
    out = gh_api("--paginate", "--jq", ".actions_caches[]", f"repos/{repo}/actions/caches?per_page=100")
    return [json.loads(line) for line in out.splitlines() if line]


def delete_cache(repo: str, cache_id: int) -> None:
    gh_api("-X", "DELETE", f"repos/{repo}/actions/caches/{cache_id}")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--repo", required=True)
    target = parser.add_mutually_exclusive_group(required=True)
    target.add_argument("--ref")
    target.add_argument("--all", action="store_true")
    parser.add_argument("--discard-sha", help="--ref 와 함께: 이 커밋에서 --job 이 저장한 home 캐시를 지운다")
    parser.add_argument("--job", help="--discard-sha 대상 잡 id")
    parser.add_argument("--dry-run", action="store_true")
    args = parser.parse_args(argv)
    if not REPO_RE.fullmatch(args.repo):
        print(f"잘못된 저장소: {args.repo}", file=sys.stderr)
        return 2
    if (args.discard_sha is None) != (args.job is None) or (args.discard_sha and args.all):
        print("--discard-sha 와 --job 은 --ref 와 함께 둘 다 줘야 한다", file=sys.stderr)
        return 2
    if args.discard_sha and not (SHA_RE.fullmatch(args.discard_sha) and JOB_RE.fullmatch(args.job)):
        print(f"잘못된 SHA 또는 잡 id: {args.discard_sha} {args.job}", file=sys.stderr)
        return 2

    caches = list_caches(args.repo)
    if args.all:
        targets = select_gradle(caches)
    elif args.discard_sha:
        targets = select_job_home(caches, args.ref, args.discard_sha, args.job)
    else:
        targets = select_superseded(caches, args.ref)

    failed = 0
    for c in targets:
        if args.dry_run:
            print(f"[dry-run] 삭제 대상: {c['key']} ({c['ref']})")
            continue
        try:
            delete_cache(args.repo, c["id"])
            print(f"삭제: {c['key']} ({c['ref']})")
        except subprocess.CalledProcessError as e:
            # 다른 런이 먼저 지웠으면 404 다. 정리 결과는 같으니 실패로 세지 않되, 삭제 URL 이 깨진 경우를 알아챌 수 있게 남긴다
            if "HTTP 404" in (e.stderr or ""):
                print(f"이미 없음(404), 건너뜀: {c['key']} ({c['ref']})")
                continue
            failed += 1
            print(f"삭제 실패: {c['key']}: {e.stderr}", file=sys.stderr)
    print(f"캐시 {len(caches)}개 중 삭제 대상 {len(targets)}개")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
