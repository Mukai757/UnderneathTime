"""Read-only comparison of the local pavilion's NBT, survey and embedded data.

Recognises the four payload types emitted by this project's stellar generator.
Intended for those generated project files, not as a general NBT importer.
"""
from io import BytesIO
import gzip
import json
from pathlib import Path
import struct

HERE = Path(__file__).resolve().parent
NBT = HERE.parents[1] / "src/main/resources/data/underneathtime/structures/star_pavilion.nbt"
SURVEY = HERE.parent / "stellar" / "pavilion.json"
GUIDE = HERE / "星穹观测台搭建图.html"


def need(condition, message):
    if not condition:
        raise ValueError(message)


def structure(raw):
    stream = BytesIO(gzip.decompress(raw))

    def number(fmt):
        return struct.unpack(">" + fmt, stream.read(struct.calcsize(">" + fmt)))[0]

    def payload(kind):
        if kind == 3:
            return number("i")
        if kind == 8:
            return stream.read(number("H")).decode("utf8")
        if kind == 9:
            tag = number("B")
            n = number("i")
            need(0 <= n <= 500000, "无效的列表长度")
            return [payload(tag) for _ in range(n)]
        if kind == 10:
            result = {}
            while tag := number("B"):
                name = payload(8)
                need(name not in result, "重复的 NBT 字段")
                result[name] = payload(tag)
            return result
        raise ValueError(f"不是观测台生成器使用的数据类型 {kind}")

    need(number("B") == 10 and payload(8) == "", "模板根节点异常")
    result = payload(10)
    need(not stream.read(), "根节点之后有额外数据")
    return result


def main():
    nbt = structure(NBT.read_bytes())
    survey = json.loads(SURVEY.read_text("utf-8-sig"))
    page = GUIDE.read_text("utf8")
    tag = '<script type="application/json" id="structure">'
    need(page.count(tag) == 1, "无法定位内嵌结构")
    embedded = json.loads(page.split(tag, 1)[1].split("</script>", 1)[0])
    need(nbt["size"] == survey["size"] == embedded["size"], "尺寸不一致")
    need(survey["anchor"] == embedded["anchor"], "祭坛位置不一致")
    need(nbt["entities"] == [], "异常的额外实体")
    states = [(m["Name"], m.get("Properties", {})) for m in nbt["palette"]]
    source = [(m["id"], m.get("properties", {})) for m in survey["palette"]]
    visible = [(m["id"], m["props"]) for m in embedded["palette"]]
    need(states == source == visible, "方块 ID 或属性不一致")
    entries = [b["pos"] + [b["state"]] for b in nbt["blocks"]]
    need(sorted(entries) == sorted(survey["blocks"]) == sorted(embedded["blocks"]), "三份方块清单不一致")
    occupied = {tuple(cell[:3]): states[cell[3]][0] for cell in entries}
    need(len(occupied) == len(entries), "存在重复格位")
    x, y, z = embedded["anchor"]
    need(occupied[(x, y, z)] == "underneathtime:time_altar", "中心位置错误")
    need(all((x, h, z) not in occupied for h in range(y+1, nbt["size"][1])), "中心上方有遮挡")
    print("NBT ↔ JSON ↔ HTML", nbt["DataVersion"], nbt["size"], len(states), "种状态", len(entries), "个格位")


if __name__ == "__main__":
    main()

