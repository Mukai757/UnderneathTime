"""Fast project checks with optional generated assets and reobfuscated JAR inspection."""
from __future__ import annotations
import argparse
import gzip
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
JAV = ROOT / "src/main/java/cn/mukai/underneathtime/gear"
PY = sys.executable


def run(*cmd):
    print("+", *cmd, flush=True)
    subprocess.run(cmd, cwd=ROOT, check=True)


def contract():
    for p in RES.rglob("*"):
        if p.suffix in (".json", ".mcmeta"):
            json.loads(p.read_text(encoding="utf8"))
    story = [s.split("|") for s in (RES/"underneathtime/chronicle.txt").read_text("utf8").splitlines()
             if s and not s.startswith("#")]
    assert all(len(s) == 8 and int(s[5]) >= 0 and int(s[7]) > 0 for s in story)
    keys = [s[1] for s in story]
    assert len(set(keys)) == len(keys) == 61 and len({s[0] for s in story}) == 7
    assert keys[0] == "sign" and keys[-1] == "ending"
    baseline = json.loads((ROOT/"tools/story-ids.json").read_text("utf8"))
    assert keys == baseline, "Story flags or order changed. Check save migrations and TomorrowLoop first."
    lang = RES/"assets/underneathtime/lang"
    zh, en = [json.loads((lang/f"{n}.json").read_text("utf8")) for n in ("zh_cn","en_us")]
    assert set(zh) == set(en), sorted(set(zh) ^ set(en))
    city = RES/"data/underneathtime/structures/heritage/cities.utc"
    assert gzip.decompress(city.read_bytes()).startswith(b"UTC3")
    print(f"7 chapters / {len(keys)} stable story IDs / {len(zh)} bilingual keys / UTC3", flush=True)


def jar(path):
    with zipfile.ZipFile(path) as z:
        assert z.testzip() is None
        entries = z.namelist()
        assert len(entries) == len(set(entries))
        for name in ("META-INF/mods.toml", "underneathtime/chronicle.txt",
                     "cn/mukai/underneathtime/UnderneathTime.class", "cn/mukai/underneathtime/EmptyVessel.class",
                     "cn/mukai/underneathtime/compat/AbyssJei.class", "data/underneathtime/structures/heritage/cities.utc"):
            assert name in entries, name
        for name in entries:
            assert not any(token in name for token in ("/test/", "/preview/", "/utprobe/", "/utline/", "structures/empty.nbt")), name
        assert z.read("underneathtime/chronicle.txt") == (RES/"underneathtime/chronicle.txt").read_bytes()
    print("Core jar OK", path, flush=True)


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--assets", action="store_true", help="requires requirements-dev.txt")
    ap.add_argument("--jar", type=Path, help="also inspect an assembled production JAR")
    opt = ap.parse_args()
    if not __debug__:
        raise SystemExit("Run Python without -O.")
    contract()
    with tempfile.TemporaryDirectory() as tmp:
        run("javac","--release","17","-encoding","UTF-8","-d",tmp,
            *(str(JAV/(s+".java")) for s in ["Mount","Rune","Circuit"]), "parts/gear/CircuitTest.java")
        run("java","-cp",tmp,"cn.mukai.underneathtime.gear.CircuitTest")
    run("node","parts/gear/verify-art.mjs")
    run("node","tools/bench/check.mjs","200")
    run(PY,"-B","tools/stellar/build.py","--check")
    run(PY,"-B","tools/pavilion/audit.py")
    if opt.assets:
        run(PY,"-B","tools/lunarblocks/build.py","--check")
        run(PY,"-B","tools/gallery/build.py","--check")
        run(PY,"-B","tools/pavilion/build.py","--require-views","--check")
        run(PY,"-B","heritage/tools/generate.py","--check")
    if opt.jar:
        jar(opt.jar)
    print("UnderneathTime checks passed.")


if __name__ == "__main__":
    main()
