# SPDX-License-Identifier: MIT
"""Exercise the public demo from a directory outside the repository."""
from pathlib import Path
import struct
import subprocess
import sys
import tempfile
import unittest

LAB = Path(__file__).resolve().parent
ROOT = LAB.parents[1]


class DemoTests(unittest.TestCase):
    def invoke(self, cwd, *args, success=True):
        result = subprocess.run(
            [sys.executable, str(LAB / "try_public.py"), str(ROOT), "--demo", *args],
            cwd=cwd, text=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
        )
        self.assertEqual(result.returncode == 0, success, result.stdout)
        return result.stdout

    def test_round_trip_and_output_safety(self):
        with tempfile.TemporaryDirectory() as folder:
            first = Path(folder) / "first pass"
            log = self.invoke(folder, "--out", first, "--size", "240")
            self.assertIn("median", log)
            for file in ("area.png", "lanczos3.png"):
                data = (first / file).read_bytes()
                self.assertEqual(data[:8], b"\x89PNG\r\n\x1a\n")
                self.assertEqual(struct.unpack(">II", data[16:24]), (240, 160))
            source = first / "area.png"
            before = source.read_bytes()
            second = Path(folder) / "round trip"
            self.invoke(folder, "--input", source, "--out", second, "--size", "120")
            self.assertEqual(struct.unpack(">II", (second / "area.png").read_bytes()[16:24]), (120, 80))
            self.invoke(folder, "--out", first, success=False)
            self.assertEqual(source.read_bytes(), before)

    def test_bad_arguments(self):
        with tempfile.TemporaryDirectory() as folder:
            for args in ([], ["--out", "bad", "--size", "0"],
                         ["--out", "bad", "--input", "missing.png"]):
                self.invoke(folder, *args, success=False)
            self.assertFalse((Path(folder) / "bad").exists())


if __name__ == "__main__":
    unittest.main()
