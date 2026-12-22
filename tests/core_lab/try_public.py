# SPDX-License-Identifier: MIT
"""Run the public Java probes or compare area and Lanczos3 scaling on the desktop."""
import argparse
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile

LAB = Path(__file__).resolve().parent


def run_java(work, name, sources, main, *params):
    classes = work / name
    classes.mkdir()
    subprocess.run(["javac", "-encoding", "UTF-8", "-proc:none", "--release", "8",
                    "-Xlint:-options", "-d", classes, *sources], check=True)
    subprocess.run(["java", "-Djava.awt.headless=true", "-cp", classes, main, *params],
                   check=True, cwd=work)


def probes(root, work):
    src = root / "src/com/alensw/jni"
    tests = root / "tests"
    fixture = tests / "scan_priority_host/com/alensw/jni"
    print("Image scaling", flush=True)
    run_java(work, "scale", [src / "EinkResample.java",
             tests / "eink_resample_host/ResampleProbe.java"], "ResampleProbe", work / "generated")
    print("Folder order", flush=True)
    run_java(work, "order", [src / "ScanPriority.java", fixture / "MediaDates.java",
             fixture / "ScanPriorityProbe.java"], "com.alensw.jni.ScanPriorityProbe")
    print("Date journal", flush=True)
    subprocess.run([sys.executable, "-B", tests / "media_dates_host/run.py"], cwd=work, check=True)
    print("PASS: all three Java host probes")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("root", nargs="?", type=Path, default=LAB.parents[1],
                        help="trusted public checkout (defaults to this repository)")
    parser.add_argument("--demo", action="store_true", help="run only the image comparison")
    parser.add_argument("--out", type=Path, help="new output directory for the demo")
    parser.add_argument("--input", type=Path, help="PNG or JPEG (default: generated pattern)")
    parser.add_argument("--size", type=int, help="maximum long edge in pixels (default: 480)")
    args = parser.parse_args()
    root = args.root.resolve()
    if not args.demo and any(x is not None for x in (args.out, args.input, args.size)):
        parser.error("--out, --input and --size require --demo")
    if args.demo:
        if args.out is None or args.out.exists() or args.out.is_symlink():
            parser.error("--out must specify a new directory")
        if args.input and not args.input.is_file():
            parser.error("--input must be a readable image file")
        if args.size is not None and not 1 <= args.size <= 4096:
            parser.error("--size must be between 1 and 4096")
    for tool in ("java", "javac"):
        if not shutil.which(tool):
            parser.error("Install a full JDK and put java and javac on PATH")
    try:
        with tempfile.TemporaryDirectory(prefix="quickpic-lab-") as tmp:
            work = Path(tmp)
            if not args.demo:
                probes(root, work)
                return
            params = [str(args.size or 480)]
            if args.input:
                params.append(args.input.resolve())
            run_java(work, "demo", [root / "src/com/alensw/jni/EinkResample.java",
                     LAB / "ResizeDemo.java"], "ResizeDemo", *params)
            # Publish only after successful decoding and rendering. Never reuse a directory.
            args.out.mkdir(parents=True, exist_ok=False)
            for name in ("area.png", "lanczos3.png"):
                with (work / name).open("rb") as src, (args.out / name).open("xb") as dst:
                    shutil.copyfileobj(src, dst)
            print("Saved area.png and lanczos3.png in", args.out)
    except subprocess.CalledProcessError as error:
        sys.exit(error.returncode)
    except OSError as error:
        sys.exit(str(error))


if __name__ == "__main__":
    main()
