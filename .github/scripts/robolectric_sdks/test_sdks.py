import contextlib
import hashlib
import io
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import sdks  # noqa: E402
from sdks import ListError, installed, jar_path, parse_list, report, verify  # noqa: E402

V1 = "14-robolectric-1-i7"
V2 = "16-robolectric-2-i7"
DATA1 = b"jar one"
DATA2 = b"jar two"
HASH1 = hashlib.sha512(DATA1).hexdigest()
HASH2 = hashlib.sha512(DATA2).hexdigest()
JARS = {V1: HASH1, V2: HASH2}


def put(root, version, data):
    path = jar_path(root, version)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(data)
    return path


def capture(func, *args, **kwargs):
    out = io.StringIO()
    with contextlib.redirect_stdout(out):
        code = func(*args, **kwargs)
    return code, out.getvalue()


class TempDirTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.tmp = Path(tmp.name)
        self.root = self.tmp / "jars"
        self.snapshot = self.tmp / "snapshot.txt"


class ParseListTest(unittest.TestCase):
    def test_parse_ignores_comments_and_blank_lines(self):
        text = f"# 설명\n\n{V2} {HASH2}\n   \n# 설명\n{V1}   {HASH1}\n"
        self.assertEqual(list(parse_list(text).items()), [(V2, HASH2), (V1, HASH1)])

    def test_parse_rejects_malformed_lines(self):
        cases = {
            "칸 1개": V1,
            "칸 3개": f"{V1} {HASH1} x",
            "버전 문자": f"a/b {HASH1}",
            "127자리": f"{V1} {HASH1[:-1]}",
            "대문자 해시": f"{V1} {'A' * 128}",
        }
        for name, line in cases.items():
            with self.subTest(name), self.assertRaisesRegex(ListError, "2"):
                parse_list(f"# 설명\n{line}\n")
        with self.subTest("중복 버전"), self.assertRaisesRegex(ListError, "3"):
            parse_list(f"# 설명\n{V1} {HASH1}\n{V1} {HASH2}\n")
        with self.subTest("항목 없음"), self.assertRaises(ListError):
            parse_list("# 설명\n\n")

    def test_repository_list_is_valid(self):
        text = (Path(__file__).resolve().parent / "jars.txt").read_text(encoding="utf-8")
        self.assertEqual(list(parse_list(text)), ["14-robolectric-10818077-i7", "16-robolectric-13921718-i7"])


class InstalledTest(TempDirTest):
    def test_installed_counts_only_jars(self):
        self.assertEqual(installed(self.root), set())
        for version, suffix in (("a", ".pom"), ("b", ".jar.sha512"), ("c", ".jar.part"), ("d", ".jar")):
            folder = self.root / version
            folder.mkdir(parents=True)
            (folder / f"android-all-instrumented-{version}{suffix}").write_bytes(DATA1)
        self.assertEqual(installed(self.root), {"d"})


class VerifyTest(TempDirTest):
    def test_verify_removes_only_mismatched_jar(self):
        good = put(self.root, V1, DATA1)
        bad = put(self.root, V2, b"broken")
        code, out = capture(verify, self.root, self.snapshot, JARS)
        self.assertEqual(code, 0)
        self.assertTrue(good.exists())
        self.assertFalse(bad.exists())
        self.assertEqual(self.snapshot.read_text(), f"{V1}\n")
        self.assertIn(f"::warning::SHA-512가 목록과 달라 지웠다: {V2}", out)
        self.assertIn("robolectric sdks: verified=1/2 removed=1\n", out)

    def test_verify_without_directory(self):
        code, out = capture(verify, self.root, self.snapshot, JARS)
        self.assertEqual(code, 0)
        self.assertEqual(self.snapshot.read_text(), "")
        self.assertIn("robolectric sdks: verified=0/2 removed=0\n", out)


class ReportTest(TempDirTest):
    def test_report_nothing_downloaded(self):
        put(self.root, V1, DATA1)
        self.snapshot.write_text(f"{V1}\n")
        code, out = capture(report, self.root, self.snapshot, JARS)
        self.assertEqual((code, out), (0, "robolectric sdks: before=1 downloaded=0\n"))

    def test_report_listed_download(self):
        put(self.root, V1, DATA1)
        put(self.root, V2, DATA2)
        self.snapshot.write_text(f"{V1}\n")
        code, out = capture(report, self.root, self.snapshot, JARS)
        self.assertEqual(code, 0)
        self.assertIn("robolectric sdks: before=1 downloaded=1\n", out)
        self.assertIn(f"robolectric sdks: downloaded {V2}\n", out)

    def test_report_listed_download_with_wrong_hash(self):
        put(self.root, V1, DATA2)
        self.snapshot.write_text("")
        code, out = capture(report, self.root, self.snapshot, JARS)
        self.assertEqual(code, 1)
        self.assertIn(f"이 줄로 고친다: {V1} {HASH2}\n", out)

    def test_report_unlisted_jar(self):
        for name, before in (("테스트 중에 받음", ""), ("전부터 있음", f"{V2}\n")):
            with self.subTest(name):
                put(self.root, V2, DATA2)
                self.snapshot.write_text(before)
                code, out = capture(report, self.root, self.snapshot, {V1: HASH1})
                self.assertEqual(code, 1)
                self.assertIn(f"이 줄을 더한다: {V2} {HASH2}\n", out)

    def test_report_shows_every_error(self):
        put(self.root, V1, b"other")
        put(self.root, V2, DATA2)
        self.snapshot.write_text("")
        code, out = capture(report, self.root, self.snapshot, {V1: HASH1})
        self.assertEqual(code, 1)
        self.assertEqual(out.count("::error file=.github/scripts/robolectric_sdks/jars.txt::"), 2)


class MainTest(TempDirTest):
    def test_main_returns_2(self):
        good = self.tmp / "good.txt"
        good.write_text(f"{V1} {HASH1}\n")
        bad = self.tmp / "bad.txt"
        bad.write_text(f"{V1}\n")
        cases = {
            "잘못된 목록": ("verify", bad, "1"),
            "없는 목록 파일": ("verify", self.tmp / "none.txt", "none.txt"),
            "없는 스냅샷": ("report", good, "snapshot.txt"),
        }
        for name, (command, jar_list, reason) in cases.items():
            with self.subTest(name):
                err = io.StringIO()
                with contextlib.redirect_stderr(err):
                    code, _ = capture(sdks.main, [
                        command, "--dir", str(self.root), "--snapshot", str(self.snapshot), "--list", str(jar_list),
                    ])
                self.assertEqual(code, 2)
                self.assertIn(reason, err.getvalue())


if __name__ == "__main__":
    unittest.main()
