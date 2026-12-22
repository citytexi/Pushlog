#!/usr/bin/env python3
"""propose_doc_update_reminder 훅 테스트. 임시 git 저장소에서 훅을 실제 프로세스로 돌린다.

용법:
    python3 -m unittest discover -s .claude/hooks -p 'test_*.py'
"""
import json
import os
import re
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

HOOK = Path(__file__).with_name("propose_doc_update_reminder.py")
SETTINGS = Path(__file__).parent.parent / "settings.json"
TOML = "gradle/libs.versions.toml"
SETTINGS_GRADLE = "settings.gradle.kts"
RULES = "build-logic/convention/ModuleRules.kt"


class HookTestCase(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        root = Path(tmp.name)
        self.repo = root / "repo"
        self.markers = root / "markers"
        self.markers.mkdir()
        self.env = {k: v for k, v in os.environ.items() if not k.startswith("GIT_")}
        self.env.update(
            CLAUDE_PROJECT_DIR=str(self.repo),
            TMPDIR=str(self.markers),
            GIT_CONFIG_GLOBAL=os.devnull,
            GIT_CONFIG_SYSTEM=os.devnull,
            GIT_AUTHOR_NAME="t",
            GIT_AUTHOR_EMAIL="t@example.com",
            GIT_COMMITTER_NAME="t",
            GIT_COMMITTER_EMAIL="t@example.com",
        )
        for rel in (TOML, SETTINGS_GRADLE, RULES, "README.md"):
            self.write(rel, "old\n")
        self.write(".gitignore", "build/\n")
        self.sh("git init -q -b main . && git add -A && git commit -qm init")
        self.calls = 0

    def write(self, rel, text):
        path = self.repo / rel
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text)

    def sh(self, command, check=True):
        return subprocess.run(
            command, shell=True, cwd=self.repo, env=self.env, check=check, capture_output=True, text=True
        )

    def hook_raw(self, stdin, env=None):
        result = subprocess.run(
            [sys.executable, str(HOOK)], input=stdin, env=env or self.env, capture_output=True, text=True
        )
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(result.stderr, "")
        return result.stdout

    def hook(self, event, tool_name, tool_input, session="s1", tool_use_id="t1"):
        out = self.hook_raw(
            json.dumps(
                {
                    "hook_event_name": event,
                    "tool_name": tool_name,
                    "tool_input": tool_input,
                    "session_id": session,
                    "tool_use_id": tool_use_id,
                    "cwd": str(self.repo),
                }
            )
        )
        if not out:
            return ""
        output = json.loads(out)["hookSpecificOutput"]
        self.assertEqual(output["hookEventName"], event)
        return output["additionalContext"]

    def bash(self, command, session="s1", ok=True):
        """Claude Code처럼 실행 전 훅, 명령, 실행 후 훅을 차례로 돌린다."""
        self.calls += 1
        call = {"tool_input": {"command": command}, "session": session, "tool_use_id": f"t{self.calls}"}
        self.assertEqual(self.hook("PreToolUse", "Bash", **call), "")
        result = self.sh(command, check=False)
        self.assertEqual(result.returncode == 0, ok, result.stderr)
        return self.hook("PostToolUse" if ok else "PostToolUseFailure", "Bash", **call)


class BashChangeTest(HookTestCase):
    def test_in_place_edit(self):
        for rel in (TOML, SETTINGS_GRADLE, RULES):
            with self.subTest(rel):
                message = self.bash(f"perl -pi -e s/old/new/ {rel}")
                self.assertIn(rel, message)
                self.assertIn("propose-doc-update", message)

    def test_script_that_hides_the_path(self):
        self.write("fix.py", f"open('{TOML}', 'a').write('x')\n")
        self.assertIn(TOML, self.bash(f"{sys.executable} fix.py"))

    def test_new_and_deleted_files(self):
        message = self.bash(f"echo x > build-logic/New.kt; rm {SETTINGS_GRADLE}")
        self.assertIn("build-logic/New.kt", message)
        self.assertIn(SETTINGS_GRADLE, message)

    def test_non_ascii_name(self):
        self.assertIn("build-logic/새 파일.kt", self.bash("echo x > 'build-logic/새 파일.kt'"))

    def test_command_that_fails_after_the_change(self):
        self.assertIn(TOML, self.bash(f"echo x >> {TOML}; exit 3", ok=False))

    def test_non_structural_change(self):
        self.assertEqual(self.bash("echo x >> README.md"), "")

    def test_ignored_build_output(self):
        self.assertEqual(self.bash("mkdir -p build-logic/build && echo x > build-logic/build/ModuleRules.class"), "")

    def test_snapshot_is_removed(self):
        self.bash("true")
        self.assertEqual(list(self.markers.iterdir()), [])


class BashReadTest(HookTestCase):
    def test_read_only_commands(self):
        for command in (f"cat {TOML}", f"grep old {SETTINGS_GRADLE} > out.txt", f"sed s/old/new/ {RULES}"):
            with self.subTest(command):
                self.assertEqual(self.bash(command), "")


class AlreadyModifiedTest(HookTestCase):
    def test_untouched_by_this_command(self):
        self.write(TOML, "user edit\n")
        self.write("build-logic/Untracked.kt", "user edit\n")
        self.assertEqual(self.bash(f"cat {TOML}"), "")
        self.assertEqual(self.bash("git add -A && git commit -qm wip"), "")

    def test_changed_again_by_this_command(self):
        self.write(TOML, "user edit\n")
        self.assertIn(TOML, self.bash(f"echo x >> {TOML}"))


class GitOperationTest(HookTestCase):
    def setUp(self):
        super().setUp()
        self.sh(f"git switch -qc other && echo new > {TOML} && git commit -qam other && git switch -q main")

    def test_switch(self):
        self.assertEqual(self.bash("git switch -q other"), "")

    def test_pull(self):
        self.sh("git clone -q . ../clone && git -C ../clone switch -q main")
        self.sh(f"echo up > ../clone/{TOML} && git -C ../clone commit -qam upstream")
        for flags, local in (("--ff-only", "true"), ("--rebase", "git reset -q --hard HEAD~1 && git commit -q --allow-empty -m local")):
            with self.subTest(flags):
                self.sh(local)
                self.assertEqual(self.bash(f"git pull -q {flags} ../clone main"), "")
                self.assertEqual((self.repo / TOML).read_text(), "up\n")

    def test_restore(self):
        self.write(TOML, "user edit\n")
        self.assertEqual(self.bash(f"git restore {TOML}"), "")

    def test_edit_and_commit_in_one_command(self):
        self.assertIn(TOML, self.bash(f"echo x >> {TOML} && git commit -qam edit"))

    def test_switch_then_edit_reports_only_the_edit(self):
        message = self.bash(f"git switch -q other && echo x >> {SETTINGS_GRADLE}")
        self.assertIn(SETTINGS_GRADLE, message)
        self.assertNotIn(TOML, message)

    def test_switch_then_commit_reports_only_the_commit(self):
        message = self.bash(f"git switch -q other && echo x >> {SETTINGS_GRADLE} && git commit -qam edit")
        self.assertIn(SETTINGS_GRADLE, message)
        self.assertNotIn(TOML, message)


class OncePerSessionTest(HookTestCase):
    def test_same_file_reminds_once(self):
        command = f"echo x >> {TOML}"
        self.assertIn(TOML, self.bash(command))
        self.assertEqual(self.bash(command), "")
        self.assertIn(TOML, self.bash(command, session="s2"))

    def test_shared_between_bash_and_edit(self):
        self.assertIn(TOML, self.bash(f"echo x >> {TOML}"))
        self.assertEqual(self.hook("PostToolUse", "Edit", {"file_path": str(self.repo / TOML)}), "")


class BadInputTest(HookTestCase):
    def test_malformed_payload(self):
        bash = {"tool_name": "Bash", "session_id": "s", "tool_use_id": "t"}
        payloads = ["", "not json", "[]", "null", "{}", '{"tool_input": "x"}']
        payloads += [json.dumps({**bash, "hook_event_name": e}) for e in ("PostToolUse", "PostToolUseFailure", "Nope")]
        payloads.append(json.dumps({"tool_name": "Bash", "hook_event_name": "PreToolUse"}))
        for payload in payloads:
            with self.subTest(payload):
                self.assertEqual(self.hook_raw(payload), "")

    def test_corrupt_snapshot(self):
        call = {"tool_input": {"command": "true"}}
        self.hook("PreToolUse", "Bash", **call)
        for path in self.markers.iterdir():
            path.write_text("broken")
        self.assertEqual(self.hook("PostToolUse", "Bash", **call), "")

    def test_not_a_git_repository(self):
        env = {**self.env, "CLAUDE_PROJECT_DIR": str(self.markers)}
        for event in ("PreToolUse", "PostToolUse"):
            payload = {"hook_event_name": event, "tool_name": "Bash", "session_id": "s", "tool_use_id": "t"}
            self.assertEqual(self.hook_raw(json.dumps(payload), env), "")


class EditToolTest(HookTestCase):
    def test_structural_edit(self):
        for tool, rel in (("Edit", TOML), ("Write", RULES), ("MultiEdit", SETTINGS_GRADLE)):
            with self.subTest(tool):
                call = (tool, {"file_path": str(self.repo / rel)})
                self.assertIn(rel, self.hook("PostToolUse", *call))
                self.assertEqual(self.hook("PostToolUse", *call), "")

    def test_non_structural_edit(self):
        self.assertEqual(self.hook("PostToolUse", "Edit", {"file_path": str(self.repo / "README.md")}), "")


class SettingsTest(unittest.TestCase):
    def test_hook_is_registered(self):
        hooks = json.loads(SETTINGS.read_text())["hooks"]
        expected = {
            "PreToolUse": ["Bash"],
            "PostToolUse": ["Edit", "Write", "MultiEdit", "Bash"],
            "PostToolUseFailure": ["Bash"],
        }
        for event, tools in expected.items():
            matchers = [
                entry["matcher"]
                for entry in hooks.get(event, [])
                if any(HOOK.name in hook["command"] for hook in entry["hooks"])
            ]
            for tool in tools:
                with self.subTest(event=event, tool=tool):
                    self.assertTrue(any(re.fullmatch(m, tool) for m in matchers))


if __name__ == "__main__":
    unittest.main()
