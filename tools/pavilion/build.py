"""Generate the offline pavilion field guide from the project-owned structure manifest."""
from __future__ import annotations

import argparse
import base64
from hashlib import sha256
from io import BytesIO
import json
from pathlib import Path
import re

from PIL import Image

HERE = Path(__file__).resolve().parent
MOD = HERE.parent.parent
MANIFEST = HERE.parent / "stellar" / "pavilion.json"
SCREENS = MOD / "docs" / "screens"
OUT = HERE / "星穹观测台搭建图.html"
ALTAR = "underneathtime:time_altar"
BASE = "underneathtime:pedestal"
INLAY = "underneathtime:star_inlay"
VIEWS = [
    ("70_pavilion.png", "日景", "白石与金边", "从南门拾阶而上，沿中线寻找露天的时流祭坛。"),
    ("71_observatory.png", "夜景", "星穹下的灯火", "在夜色中查看环形星盘与柱廊的照明。"),
    ("72_orbit.png", "天球", "靠近时流祭坛", "四方基座和四块星砂嵌板到位后，靠近祭坛查看金色天球。")
]
TARGETS = [
    (0, 0, 0, "中心", ALTAR),
    (0, 0, -2, "北", BASE), (2, 0, 0, "东", BASE),
    (0, 0, 2, "南", BASE), (-2, 0, 0, "西", BASE),
    (0, -1, -6, "北", INLAY), (6, 5, 0, "东", INLAY),
    (0, -1, 6, "南", INLAY), (-6, 5, 0, "西", INLAY)
]


def check(condition, message):
    if not condition:
        raise ValueError(message)


def compact(value):
    return json.dumps(value, ensure_ascii=False, separators=(",", ":"))


def load(source):
    data = json.loads(Path(source).read_text("utf-8-sig"))
    size, anchor, palette, blocks = (data[key] for key in ("size", "anchor", "palette", "blocks"))
    check(len(size) == 3 and all(type(n) is int and 1 <= n <= 128 for n in size), "结构尺寸无效")
    check(len(anchor) == 3 and all(type(n) is int for n in anchor), "中心坐标无效")
    check(palette and blocks, "空结构")
    definitions = []
    labels = {}
    for i, item in enumerate(palette):
        key, label = item["id"], item["label"]
        check(re.fullmatch(r"[a-z0-9_.-]+:[a-z0-9_./-]+", key) and not key.endswith(":air"), f"未知方块 ID {key}")
        check(re.fullmatch("#[A-Fa-f0-9]{6}", item["color"]), f"颜色格式错误 {key}")
        check(isinstance(label, str) and label.strip(), f"缺少材料名 {key}")
        props = item.get("properties", {})
        check(isinstance(props, dict), f"属性格式错误 {key}")
        props = {str(k): str(v).lower() for k, v in props.items()}
        # Keep a record of each block state for the layer map. Inventory rows
        # combine states of the same item. A double slab takes two slabs.
        amount = 2 if key.endswith("_slab") and props.get("type") == "double" else 1
        definitions.append(dict(id=key, label=label, color=item["color"], props=props,
                                family=item.get("family", ""), amount=amount))
        labels.setdefault(key, label)
    cells = {}
    for b in blocks:
        check(isinstance(b, list) and len(b) == 4 and all(type(n) is int for n in b), f"错误格位 {b}")
        x, y, z, p = b
        check(all(0 <= value < limit for value, limit in zip(b[:3], size)), f"超出范围 {b}")
        check(0 <= p < len(palette), f"未知方块序号 {p}")
        check((x, y, z) not in cells, f"重复格位 {b}")
        cells[(x, y, z)] = p
    targets = []
    for dx, dy, dz, name, key in TARGETS:
        pos = tuple(a + b for a, b in zip(anchor, (dx, dy, dz)))
        check(pos in cells and definitions[cells[pos]]["id"] == key, f"{name} {key} 未在约定位置 {pos}")
        targets.append([*pos, name])
    for y in range(anchor[1] + 1, size[1]):
        check((anchor[0], y, anchor[2]) not in cells, f"祭坛正上方第 {y+1} 层有遮挡")
    # Include only data actually used by the viewer. The digest identifies the
    # physical layout, so a rebuilt guide with new photographs keeps its marks.
    layout = [[*pos, definitions[p]["id"], definitions[p]["props"]] for pos, p in sorted(cells.items())]
    fingerprint = sha256(compact([size, anchor, layout]).encode()).hexdigest()[:16]
    return dict(size=size, anchor=anchor, palette=definitions, blocks=blocks, targets=targets, key=fingerprint)


def photos(folder):
    views = []
    for file, title, heading, caption in VIEWS:
        f = folder / file
        if not f.is_file():
            continue
        with Image.open(f) as im:
            im = im.convert("RGB")
            im.thumbnail((1920, 1280), Image.Resampling.LANCZOS)
            stream = BytesIO()
            im.save(stream, "WEBP", quality=91, method=6)
            src = "data:image/webp;base64," + base64.b64encode(stream.getvalue()).decode("ascii")
            views.append(dict(title=title, heading=heading, caption=caption, src=src))
    return views


def page(data):
    text = (HERE / "template.html").read_text("utf8")
    for token, file in [("@@STYLES@@", "folio.css"), ("@@SHAPES@@", "tiles.js"),
                        ("@@LENS@@", "studio.js"), ("@@MAIN@@", "guide.js")]:
        check(text.count(token) == 1, f"模板中找不到 {token}")
        text = text.replace(token, (HERE / file).read_text("utf8"))
    check(text.count("@@STRUCTURE@@") == 1, "缺少数据位置")
    return text.replace("@@STRUCTURE@@", compact(data).replace("<", "\\u003c")
                        .replace("\u2028", "\\u2028").replace("\u2029", "\\u2029"))


def main():
    parser = argparse.ArgumentParser(description="重建星穹观测台搭建图")
    parser.add_argument("--source", type=Path, default=MANIFEST)
    parser.add_argument("--screens", type=Path, default=SCREENS)
    parser.add_argument("--output", type=Path, default=OUT)
    parser.add_argument("--check", action="store_true", help="从结构和图像重建，逐字节核对已有成品")
    parser.add_argument("--require-views", action="store_true", help="要求三张实机照片齐全")
    opts = parser.parse_args()
    data = load(opts.source)
    data["views"] = photos(opts.screens)
    if opts.require_views:
        check(len(data["views"]) == len(VIEWS), "实景图片仍有缺失")
    body = page(data).encode("utf8")
    if opts.check:
        check(opts.output.read_bytes() == body, "搭建图与当前结构、实景或版式有差异")
    else:
        opts.output.write_bytes(body)
    n = sum(data["palette"][i]["amount"] for x, y, z, i in data["blocks"])
    items = {data["palette"][i]["id"] for x, y, z, i in data["blocks"]}
    print("通过核对" if opts.check else "已生成", opts.output.name, len(body), "bytes")
    print(data["key"], data["size"], "祭坛", data["anchor"], "方块", len(data["blocks"]),
          "用料", n, "材料种类", len(items), "实景", len(data["views"]))


if __name__ == "__main__":
    main()

