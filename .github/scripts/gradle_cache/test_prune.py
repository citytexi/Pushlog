import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from prune import select_gradle, select_job_home, select_superseded  # noqa: E402

DEVELOP = "refs/heads/develop"
SHA1 = "1" * 40
SHA2 = "2" * 40


def cache(id, key, created_at, ref=DEVELOP):
    return {"id": id, "key": key, "ref": ref, "created_at": created_at}


class SelectSupersededTest(unittest.TestCase):
    def test_keeps_newest_per_prefix(self):
        old = cache(1, f"gradle-home-v1|Linux-X64|unit-test[abc]-{SHA1}", "2026-12-01T00:00:00Z")
        new = cache(2, f"gradle-home-v1|Linux-X64|unit-test[abc]-{SHA2}", "2026-12-02T00:00:00Z")
        self.assertEqual(select_superseded([new, old], DEVELOP), [old])

    def test_ignores_keys_without_sha_suffix(self):
        caches = [
            cache(1, "gradle-dependencies-v1-deadbeef", "2026-12-01T00:00:00Z"),
            cache(2, "gradle-dependencies-v1-deadbeef", "2026-12-02T00:00:00Z"),
        ]
        self.assertEqual(select_superseded(caches, DEVELOP), [])

    def test_ignores_md5_suffix_of_extracted_entries(self):
        # dependencies·transforms 같은 추출 항목은 32자리 hex(md5) 내용 해시로 키를 정하고 최신 home 캐시가 가리킨다
        caches = [
            cache(1, "gradle-dependencies-v1-" + "a" * 32, "2026-12-01T00:00:00Z"),
            cache(2, "gradle-dependencies-v1-" + "b" * 32, "2026-12-02T00:00:00Z"),
        ]
        self.assertEqual(select_superseded(caches, DEVELOP), [])

    def test_ignores_sha256_suffix_of_configuration_cache(self):
        # configuration cache 항목은 64자리 hex(sha256) 키다. 40자리 SHA 로 잘못 잡히면 안 된다
        caches = [
            cache(1, "gradle-configuration-cache-v1-" + "a" * 64, "2026-12-01T00:00:00Z"),
            cache(2, "gradle-configuration-cache-v1-" + "b" * 64, "2026-12-02T00:00:00Z"),
        ]
        self.assertEqual(select_superseded(caches, DEVELOP), [])

    def test_ignores_sha256_suffix_of_robolectric_sdks(self):
        caches = [
            cache(1, "gradle-robolectric-sdks-v1-" + "a" * 64, "2026-12-01T00:00:00Z"),
            cache(2, "gradle-robolectric-sdks-v1-" + "b" * 64, "2026-12-02T00:00:00Z"),
        ]
        self.assertEqual(select_superseded(caches, DEVELOP), [])

    def test_ignores_other_refs(self):
        caches = [
            cache(1, f"gradle-home-v1|Linux-X64|unit-test[abc]-{SHA1}", "2026-12-01T00:00:00Z", "refs/pull/5/merge"),
            cache(2, f"gradle-home-v1|Linux-X64|unit-test[abc]-{SHA2}", "2026-12-02T00:00:00Z", "refs/pull/5/merge"),
        ]
        self.assertEqual(select_superseded(caches, DEVELOP), [])

    def test_tie_breaks_by_id(self):
        a = cache(1, f"gradle-home-v1|Linux-X64|unit-test[abc]-{SHA1}", "2026-12-02T00:00:00Z")
        b = cache(2, f"gradle-home-v1|Linux-X64|unit-test[abc]-{SHA2}", "2026-12-02T00:00:00Z")
        self.assertEqual(select_superseded([a, b], DEVELOP), [a])

    def test_groups_are_independent(self):
        caches = [
            cache(1, f"gradle-home-v1|Linux-X64|unit-test[abc]-{SHA1}", "2026-12-01T00:00:00Z"),
            cache(2, f"gradle-home-v1|Linux-X64|build-debug[def]-{SHA2}", "2026-12-02T00:00:00Z"),
        ]
        self.assertEqual(select_superseded(caches, DEVELOP), [])



class SelectGradleTest(unittest.TestCase):
    def test_keeps_only_gradle_keys(self):
        gradle = cache(1, f"gradle-home-v1|Linux-X64|unit-test[abc]-{SHA1}", "2026-12-01T00:00:00Z")
        other = cache(2, "node-modules-Linux-abc", "2026-12-01T00:00:00Z")
        self.assertEqual(select_gradle([gradle, other]), [gradle])

    def test_includes_robolectric_sdks(self):
        sdks = cache(1, "gradle-robolectric-sdks-v1-" + "a" * 64, "2026-12-01T00:00:00Z")
        self.assertEqual(select_gradle([sdks]), [sdks])


class SelectJobHomeTest(unittest.TestCase):
    def test_selects_home_of_job_at_sha(self):
        failed = cache(1, f"gradle-home-v1|Linux-X64|build-debug[def]-{SHA2}", "2026-12-02T00:00:00Z")
        self.assertEqual(select_job_home([failed], DEVELOP, SHA2, "build-debug"), [failed])

    def test_keeps_previous_sha_of_same_job(self):
        healthy = cache(1, f"gradle-home-v1|Linux-X64|build-debug[def]-{SHA1}", "2026-12-01T00:00:00Z")
        self.assertEqual(select_job_home([healthy], DEVELOP, SHA2, "build-debug"), [])

    def test_keeps_other_job_at_same_sha(self):
        # 같은 커밋에서 다른 워크플로의 잡이 성공해 저장한 캐시는 지우지 않는다
        other = cache(1, f"gradle-home-v1|Linux-X64|unit-test[abc]-{SHA2}", "2026-12-02T00:00:00Z")
        self.assertEqual(select_job_home([other], DEVELOP, SHA2, "build-debug"), [])

    def test_keeps_job_name_that_only_shares_prefix(self):
        other = cache(1, f"gradle-home-v1|Linux-X64|build-debug-extra[abc]-{SHA2}", "2026-12-02T00:00:00Z")
        self.assertEqual(select_job_home([other], DEVELOP, SHA2, "build-debug"), [])

    def test_keeps_extracted_entries_and_other_refs(self):
        caches = [
            cache(1, "gradle-dependencies-v1-" + "a" * 32, "2026-12-02T00:00:00Z"),
            cache(2, f"gradle-home-v1|Linux-X64|build-debug[def]-{SHA2}", "2026-12-02T00:00:00Z", "refs/pull/5/merge"),
        ]
        self.assertEqual(select_job_home(caches, DEVELOP, SHA2, "build-debug"), [])


if __name__ == "__main__":
    unittest.main()
