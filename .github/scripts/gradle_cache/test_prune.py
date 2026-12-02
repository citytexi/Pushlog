import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from prune import select_superseded  # noqa: E402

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


if __name__ == "__main__":
    unittest.main()
