import contextlib
import errno
import hashlib
import http.client
import io
import os
import sys
import tempfile
import unittest
import urllib.error
from datetime import datetime, timezone
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).resolve().parent))

import sdks  # noqa: E402
from sdks import (  # noqa: E402
    ListError,
    fetch,
    installed,
    jar_path,
    parse_list,
    report,
    retry_wait,
    verify,
)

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


class FakeResponse:
    """`read` 는 준비한 바이트를 나눠 주고, `error` 가 있으면 다 읽은 뒤 던진다."""

    def __init__(self, data, headers=None, error=None):
        self.body = io.BytesIO(data)
        self.headers = {"Content-Length": str(len(data))} if headers is None else headers
        self.error = error

    def __enter__(self):
        return self

    def __exit__(self, *exc):
        return False

    def read(self, size):
        chunk = self.body.read(size)
        if not chunk and self.error:
            raise self.error
        return chunk


class FakeNetwork:
    """준비한 결과를 차례로 돌려주거나 던지고, 요청한 URL 과 대기 시간을 기록한다."""

    def __init__(self, *results):
        self.results = list(results)
        self.urls = []
        self.waits = []

    def open(self, url, timeout):
        self.urls.append(url)
        result = self.results.pop(0)
        if isinstance(result, Exception):
            raise result
        return result

    def fetch(self, root, snapshot, jars):
        return capture(fetch, root, snapshot, jars, open_url=self.open, sleep=self.waits.append)


def http_error(code, headers=None):
    return urllib.error.HTTPError("https://example.invalid", code, "error", headers or {}, io.BytesIO())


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
        # 버전은 고정하지 않는다. SDK 를 바꾸는 PR 이 jars.txt 만 고치면 되게 한다
        self.assertTrue(parse_list(sdks.DEFAULT_LIST.read_text(encoding="utf-8")))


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


class FetchTest(TempDirTest):
    def part(self, version):
        path = jar_path(self.root, version)
        return path.with_name(path.name + ".part")

    def test_fetch_downloads_only_missing(self):
        put(self.root, V1, DATA1)
        net = FakeNetwork(FakeResponse(DATA2))
        code, out = net.fetch(self.root, self.snapshot, JARS)
        self.assertEqual(code, 0)
        self.assertEqual(net.urls, [
            "https://repo1.maven.org/maven2/org/robolectric/android-all-instrumented/"
            "16-robolectric-2-i7/android-all-instrumented-16-robolectric-2-i7.jar",
        ])
        self.assertEqual(jar_path(self.root, V2).read_bytes(), DATA2)
        self.assertFalse(self.part(V2).exists())
        self.assertEqual(self.snapshot.read_text(), f"{V1}\n{V2}\n")
        self.assertIn("robolectric sdks: fetched=1 present=2/2\n", out)

    def test_fetch_replaces_corrupted_jar(self):
        path = put(self.root, V1, b"broken")
        code, _ = FakeNetwork(FakeResponse(DATA1)).fetch(self.root, self.snapshot, {V1: HASH1})
        self.assertEqual(code, 0)
        self.assertEqual(path.read_bytes(), DATA1)

    def test_fetch_retries_transient_failures(self):
        cases = {
            "408": (http_error(408), "408"),
            "429": (http_error(429), "429"),
            "503": (http_error(503), "503"),
            "연결 오류": (urllib.error.URLError("refused"), "URLError"),
            "시간 초과": (TimeoutError(), "TimeoutError"),
            "읽다가 시간 초과": (FakeResponse(DATA1[:3], error=TimeoutError()), "TimeoutError"),
            "읽다가 끊김": (FakeResponse(DATA1[:3], error=http.client.IncompleteRead(b"")), "IncompleteRead"),
            "잘린 응답": (FakeResponse(DATA1[:3], {"Content-Length": str(len(DATA1))}), "IncompleteRead"),
        }
        for index, (name, (failure, reason)) in enumerate(cases.items()):
            with self.subTest(name):
                root = self.tmp / str(index)
                net = FakeNetwork(failure, FakeResponse(DATA1))
                code, out = net.fetch(root, self.snapshot, {V1: HASH1})
                self.assertEqual(code, 0)
                self.assertEqual(net.waits, [5])
                self.assertIn(f"robolectric sdks: retry {V1} attempt=2/5 wait=5s reason={reason}\n", out)
                self.assertEqual(jar_path(root, V1).read_bytes(), DATA1)

    def test_fetch_honors_retry_after(self):
        net = FakeNetwork(http_error(429, {"Retry-After": "30"}), FakeResponse(DATA1))
        code, _ = net.fetch(self.root, self.snapshot, {V1: HASH1})
        self.assertEqual((code, net.waits), (0, [30]))

    def test_fetch_stops_when_retry_after_exceeds_limit(self):
        # Maven Central 은 많이 받은 IP 에 하루 가까운 Retry-After 를 준다
        net = FakeNetwork(http_error(429, {"Retry-After": "86216"}))
        code, out = net.fetch(self.root, self.snapshot, {V1: HASH1})
        self.assertEqual((code, len(net.urls), net.waits), (1, 1, []))
        self.assertIn(f"{V1} reason=429\n", out)
        self.assertNotIn("::error", out)

    def test_fetch_gives_up_after_five_attempts(self):
        net = FakeNetwork(*(http_error(429) for _ in range(5)))
        code, out = net.fetch(self.root, self.snapshot, {V1: HASH1})
        self.assertEqual(code, 1)
        self.assertEqual(len(net.urls), 5)
        self.assertEqual(net.waits, [5, 10, 20, 40])
        self.assertIn(f"::warning::Robolectric SDK jar를 받지 못했다. 다음 develop 런이 다시 시도한다: {V1} reason=429\n", out)
        self.assertNotIn("::error", out)

    def test_fetch_stops_on_permanent_failure(self):
        cases = {
            "404": (http_error(404), "404"),
            "410": (http_error(410), "410"),
            "해시 불일치": (FakeResponse(DATA2), "sha512-mismatch"),
        }
        for name, (failure, reason) in cases.items():
            with self.subTest(name):
                net = FakeNetwork(failure)
                code, out = net.fetch(self.root, self.snapshot, {V1: HASH1})
                self.assertEqual(code, 1)
                self.assertEqual(len(net.urls), 1)
                self.assertEqual(net.waits, [])
                self.assertIn("::error file=.github/scripts/robolectric_sdks/jars.txt::", out)
                self.assertIn(f"{V1} reason={reason}\n", out)
                self.assertFalse(jar_path(self.root, V1).exists())
                self.assertFalse(self.part(V1).exists())

    def test_fetch_does_not_blame_list_for_other_failures(self):
        blocked = self.tmp / "blocked"
        path = jar_path(blocked, V1)
        path.with_name(path.name + ".part").mkdir(parents=True)
        cases = {
            "403": (self.root, http_error(403), "403"),
            "로컬 파일 오류": (blocked, FakeResponse(DATA1), "IsADirectoryError"),
        }
        for name, (root, result, reason) in cases.items():
            with self.subTest(name):
                net = FakeNetwork(result)
                code, out = net.fetch(root, self.snapshot, {V1: HASH1})
                self.assertEqual(code, 1)
                self.assertLessEqual(len(net.urls), 1)
                self.assertEqual(net.waits, [])
                self.assertIn("::warning::", out)
                self.assertIn(f"reason={reason}\n", out)
                self.assertNotIn("::error", out)

    def test_fetch_keeps_earlier_jar_on_failure(self):
        net = FakeNetwork(FakeResponse(DATA1), http_error(404))
        code, out = net.fetch(self.root, self.snapshot, JARS)
        self.assertEqual(code, 1)
        self.assertTrue(jar_path(self.root, V1).exists())
        self.assertEqual(self.snapshot.read_text(), f"{V1}\n")
        self.assertIn("robolectric sdks: fetched=1 present=1/2\n", out)

    def test_fetch_does_not_retry_when_disk_is_full(self):
        real_open = Path.open

        def open_with_full_disk(path, *args, **kwargs):
            f = real_open(path, *args, **kwargs)
            if path.name.endswith(".part"):
                self.addCleanup(f.close)
                f = mock.MagicMock(wraps=f)
                f.__enter__.return_value = f
                f.write.side_effect = OSError(errno.ENOSPC, "No space left on device")
            return f

        net = FakeNetwork(FakeResponse(DATA1))
        with mock.patch.object(Path, "open", open_with_full_disk):
            code, out = net.fetch(self.root, self.snapshot, {V1: HASH1})
        self.assertEqual((code, len(net.urls), net.waits), (1, 1, []))
        self.assertIn("reason=OSError\n", out)
        self.assertFalse(self.part(V1).exists())

    def test_interrupted_fetch_keeps_snapshot_of_finished_jars(self):
        net = FakeNetwork(FakeResponse(DATA1), FakeResponse(b"jar", error=KeyboardInterrupt()))
        with self.assertRaises(KeyboardInterrupt):
            net.fetch(self.root, self.snapshot, JARS)
        self.assertEqual(self.snapshot.read_text(), f"{V1}\n")
        self.assertFalse(self.part(V2).exists())

    def test_fetch_without_content_length(self):
        code, _ = FakeNetwork(FakeResponse(DATA1, {})).fetch(self.root, self.snapshot, {V1: HASH1})
        self.assertEqual(code, 0)

    def test_fetch_overwrites_stale_part(self):
        self.part(V1).parent.mkdir(parents=True)
        self.part(V1).write_bytes(b"stale content longer than the jar")
        code, _ = FakeNetwork(FakeResponse(DATA1)).fetch(self.root, self.snapshot, {V1: HASH1})
        self.assertEqual(code, 0)
        self.assertEqual(jar_path(self.root, V1).read_bytes(), DATA1)

    def test_retry_wait(self):
        now = datetime(2026, 12, 24, 12, 0, 0, tzinfo=timezone.utc)
        cases = [
            (1, None, 5),
            (4, None, 40),
            (1, "30", 30),
            (3, "7", 20),
            (1, "60", 60),
            (1, "61", None),
            (1, "Fri, 25 Dec 2026 12:00:00 GMT", None),
            (1, "Thu, 24 Dec 2026 12:00:45 GMT", 45),
            (1, "Thu, 24 Dec 2026 11:00:00 GMT", 5),
            (1, "-3", 5),
            (1, "abc", 5),
        ]
        for attempt, retry_after, expected in cases:
            with self.subTest(attempt=attempt, retry_after=retry_after):
                self.assertEqual(retry_wait(attempt, retry_after, now), expected)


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
    def run_main(self, command, folder):
        jar_list = self.tmp / "list.txt"
        jar_list.write_text(f"{V1} {HASH1}\n")
        return capture(sdks.main, [
            command, "--dir", folder, "--snapshot", str(self.snapshot), "--list", str(jar_list),
        ])

    def test_main_expands_home(self):
        # 워크플로는 ~ 를 셸이 풀지 않는 환경변수로 넘긴다
        put(self.root, V1, DATA1)
        with mock.patch.dict(os.environ, {"HOME": str(self.tmp)}):
            code, out = self.run_main("verify", "~/jars")
        self.assertEqual((code, out), (0, "robolectric sdks: verified=1/1 removed=0\n"))

    def test_main_returns_report_failure(self):
        put(self.root, V2, DATA2)
        self.snapshot.write_text("")
        code, _ = self.run_main("report", str(self.root))
        self.assertEqual(code, 1)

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
