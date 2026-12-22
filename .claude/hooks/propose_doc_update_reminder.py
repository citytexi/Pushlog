#!/usr/bin/env python3
"""Tool hook: remind Claude to run the propose-doc-update skill after a structural edit.

Structural files: gradle/libs.versions.toml, settings.gradle.kts, build-logic/, ModuleRules*.
It only adds context; it never blocks the edit. Each file reminds at most once per session,
so a long edit loop on the same file does not repeat the message.

Edit tools name the file they change. Bash does not, so the hook hashes the structural files
before the command (PreToolUse) and compares them after it (PostToolUse, PostToolUseFailure).
Files that end up equal to HEAD were changed by git itself (switch, pull, restore) and are
skipped, unless the command committed them. Git-ignored build output is not checked.

Stdlib only. Any error exits 0 without output: a broken reminder must not break editing.
"""
import hashlib
import json
import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path

STRUCTURAL = (
    re.compile(r"(^|/)gradle/libs\.versions\.toml$"),
    re.compile(r"(^|/)settings\.gradle\.kts$"),
    re.compile(r"(^|/)build-logic/"),
    re.compile(r"(^|/)[^/]*ModuleRules[^/]*$"),
)

# Narrows what git lists; STRUCTURAL still decides.
PATHSPECS = (
    ":(glob)**/gradle/libs.versions.toml",
    ":(glob)**/settings.gradle.kts",
    ":(glob)**/build-logic/**",
    ":(glob)**/*ModuleRules*",
)

# Reflog actions that record a change made here, unlike checkout, pull, merge, rebase or reset.
COMMIT_ACTION = re.compile(r"(commit|cherry-pick|revert)\b")

MESSAGE = (
    "Structural file changed: {path}. Before finishing, follow the `propose-doc-update` skill: "
    "check whether this change needs a new ADR (docs/adr/) or an architecture doc update "
    "(docs/architecture/). Propose only; do not write the docs until the user agrees. "
    "Skip silently if it is only a version bump or a change that follows an existing pattern."
)


def relative_path(file_path: str, project_dir: str) -> str:
    try:
        return Path(file_path).resolve().relative_to(Path(project_dir).resolve()).as_posix()
    except ValueError:
        return Path(file_path).as_posix()


def already_reminded(session_id: str, rel: str) -> bool:
    safe_session = re.sub(r"[^A-Za-z0-9_-]", "_", session_id) or "unknown"
    marker = Path(tempfile.gettempdir()) / f"pushlog-doc-reminder-{safe_session}"
    seen = set(marker.read_text().splitlines()) if marker.exists() else set()
    if rel in seen:
        return True
    with marker.open("a") as f:
        f.write(rel + "\n")
    return False


def is_structural(rel: str) -> bool:
    return any(p.search(rel) for p in STRUCTURAL)


def git(project_dir: str, *args: str) -> list[str]:
    result = subprocess.run(
        ["git", "--no-optional-locks", *args], cwd=project_dir, check=True, capture_output=True
    )
    return [os.fsdecode(item) for item in result.stdout.split(b"\0") if item]


def head_commit(project_dir: str) -> str:
    return git(project_dir, "rev-parse", "HEAD")[0].strip()


def hash_structural_files(project_dir: str) -> dict[str, str]:
    listed = git(project_dir, "ls-files", "-co", "--exclude-standard", "-z", "--", *PATHSPECS)
    hashes = {}
    for rel in filter(is_structural, listed):
        try:
            hashes[rel] = hashlib.sha256(Path(project_dir, rel).read_bytes()).hexdigest()
        except OSError:  # deleted but still in the index
            continue
    return hashes


def snapshot_path(payload: dict) -> Path:
    key = re.sub(r"[^A-Za-z0-9_-]", "_", f"{payload['session_id']}-{payload['tool_use_id']}")
    return Path(tempfile.gettempdir()) / f"pushlog-doc-snapshot-{key}.json"


def save_snapshot(payload: dict, project_dir: str) -> None:
    snapshot = {"head": head_commit(project_dir), "files": hash_structural_files(project_dir)}
    snapshot_path(payload).write_text(json.dumps(snapshot))


def committed_since(project_dir: str, old_head: str) -> set[str]:
    files: set[str] = set()
    for entry in git(project_dir, "reflog", "show", "-z", "--format=%H %gs", "HEAD"):
        commit, _, action = entry.partition(" ")
        if commit == old_head:
            break
        if COMMIT_ACTION.match(action):
            files.update(
                git(project_dir, "diff-tree", "--root", "--no-commit-id", "--name-only", "-r", "-z", commit)
            )
    return files


def changed_by_bash(payload: dict, project_dir: str) -> list[str]:
    path = snapshot_path(payload)
    text = path.read_text()
    path.unlink()
    snapshot = json.loads(text)
    before, after = snapshot["files"], hash_structural_files(project_dir)
    changed = sorted(rel for rel in before.keys() | after.keys() if before.get(rel) != after.get(rel))
    if not changed:
        return []
    status = git(
        project_dir, "status", "--porcelain", "-z", "--no-renames", "--untracked-files=all", "--", *PATHSPECS
    )
    own = {entry[3:] for entry in status}
    if head_commit(project_dir) != snapshot["head"]:
        own |= committed_since(project_dir, snapshot["head"])
    return [rel for rel in changed if rel in own]


def changed_files(payload: dict, project_dir: str) -> list[str]:
    if payload.get("tool_name") == "Bash":
        return changed_by_bash(payload, project_dir)
    tool_input = payload.get("tool_input") or {}
    file_path = tool_input.get("file_path") or tool_input.get("notebook_path")
    if not file_path:
        return []
    rel = relative_path(file_path, project_dir)
    return [rel] if is_structural(rel) else []


def main() -> None:
    payload = json.load(sys.stdin)
    event = payload.get("hook_event_name", "PostToolUse")
    project_dir = os.environ.get("CLAUDE_PROJECT_DIR") or payload.get("cwd") or os.getcwd()
    if event == "PreToolUse":
        save_snapshot(payload, project_dir)
        return
    session_id = str(payload.get("session_id", ""))
    fresh = [rel for rel in changed_files(payload, project_dir) if not already_reminded(session_id, rel)]
    if not fresh:
        return
    print(
        json.dumps(
            {
                "hookSpecificOutput": {
                    "hookEventName": event,
                    "additionalContext": MESSAGE.format(path=", ".join(fresh)),
                }
            }
        )
    )


if __name__ == "__main__":
    try:
        main()
    except Exception:  # noqa: BLE001 - a reminder must never fail the tool call
        pass
    sys.exit(0)
