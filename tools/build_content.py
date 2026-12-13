#!/usr/bin/env python3
"""Build the app's offline content from the HowToLiveBetter markdown source.

Usage:
    python tools/build_content.py --src C:\\path\\to\\HowToLiveBetter

Writes app/src/main/assets/content/*.json and prints a validation report.
Standard library only; no third-party packages.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

MARK = "{{r:%d-%d}}"
REF_FULL = re.compile(r"第\s*(\d+)\s*节第\s*(\d+)\s*条")
# short refs only when they follow 见 — otherwise 《行政程序法》第 705 条 is a law, not the book
REF_SHORT = re.compile(r"见第\s*(\d+)\s*条")
SRC_URL = re.compile(r"<(https?://[^>]+)>")

GRADE_ORDER = ["A", "B", "C"]
MONEY = {"0": 0, "少": 1, "多": 2}
TIME = {"少": 0, "中": 1, "多": 2}
WILL = {"否": 0, "些": 1, "是": 2}


def ratio_of(level: str, money: str, time: str, will: str) -> str:
    cs = MONEY.get(money, 2) + TIME.get(time, 2) + WILL.get(will, 2)
    if level == "大":
        return "极高" if cs == 0 else ("高" if cs <= 2 else "一般")
    if level == "中":
        return "高" if cs == 0 else "一般"
    return "一般"


def split_refs(text: str, sec: int):
    """Replace '第 X 节第 Y 条' / '第 Y 条' with {{r:x-y}} markers."""
    refs = []

    def full(m):
        s, n = int(m.group(1)), int(m.group(2))
        refs.append({"sec": s, "n": n})
        return MARK % (s, n)

    def short(m):
        n = int(m.group(1))
        refs.append({"sec": sec, "n": n})
        return "见" + (MARK % (sec, n))

    out = REF_FULL.sub(full, text)
    out = REF_SHORT.sub(short, out)
    # de-duplicate by (sec, n), keep order
    seen, uniq = set(), []
    for r in refs:
        key = (r["sec"], r["n"])
        if key not in seen:
            seen.add(key)
            uniq.append(r)
    return out, uniq


def parse_sources(line: str):
    parts = re.split(r"\s*[；;]\s*", line.strip())
    out = []
    for p in parts:
        if not p.strip():
            continue
        urls = SRC_URL.findall(p)
        text = SRC_URL.sub("", p).strip().strip("：: ").strip()
        out.append({"text": text, "urls": urls})
    return out


def parse_tag(comment: str):
    tags = {}
    for kv in comment.split():
        if "=" in kv:
            k, v = kv.split("=", 1)
            tags[k] = v
    who = []
    raw = tags.get("人群", "")
    if raw:
        for group in raw.split(","):
            conjunct = [w for w in group.split("+") if w]
            if conjunct:
                who.append(conjunct)
    return {
        "money": tags.get("钱", "多"),
        "time": tags.get("时间", "多"),
        "will": tags.get("毅力", "是"),
        "level": tags.get("收益", "小"),
        "lens": tags.get("口径", ""),
        "who": who,
    }


def parse_section(path: Path):
    text = path.read_text(encoding="utf-8")
    text = text.replace("[← 回总目录](../README.md)", "")
    m = re.search(r"(?m)^# (.+)$", text)
    title = m.group(1).strip() if m else path.stem
    sec_n = int(re.match(r"(\d+)", path.name).group(1))

    heads = list(re.finditer(r"(?m)^### (\d+)\. (.+)$", text))
    head_start = heads[0].start() if heads else len(text)
    preamble = text[:head_start]
    preamble = re.sub(r"(?m)^# .+$", "", preamble)
    paragraphs = [p.strip() for p in re.split(r"\n\s*\n", preamble) if p.strip()]

    intro, guide = [], []
    for p in paragraphs:
        gm = re.match(r"^\*\*(.+?)\*\*：(.+)$", p, re.S)
        if gm and "（第 " in gm.group(2):
            items = []
            for tm in re.finditer(r"(.+?)（第\s*(\d+)\s*条）", gm.group(2).replace("\n", "")):
                items.append({"n": int(tm.group(2)), "title": tm.group(1).strip("，、 ")})
            if items:
                guide.append({"name": gm.group(1).strip(), "items": items})
                continue
        intro.append({"text": p.replace("\n", " ").strip()})

    entries = []
    for i, h in enumerate(heads):
        n = int(h.group(1))
        entry_title = h.group(2).strip()
        end = heads[i + 1].start() if i + 1 < len(heads) else len(text)
        body = text[h.end():end]

        tm = re.search(r"<!--\s*成本标签:(.*?)-->", body)
        tags = parse_tag(tm.group(1) if tm else "")

        fields = {}
        for line in body.splitlines():
            fm = re.match(r"^- (成本|说人话|收益|证据等级|来源|备注)：(.*)$", line.strip())
            if fm:
                fields[fm.group(1)] = fm.group(2).strip()

        grade = fields.get("证据等级", "C").strip()[:1]
        note_raw = fields.get("备注", "")
        dispute = note_raw.startswith("争议")
        todo = "待核实" in note_raw

        rec = {"id": f"{sec_n}-{n}", "sec": sec_n, "n": n, "title": entry_title}
        for key, fld in (("cost", "成本"), ("human", "说人话"), ("gain", "收益"), ("note", "备注")):
            val, refs = split_refs(fields.get(fld, ""), sec_n)
            rec[key] = val
            rec.setdefault("refs", [])
            for r in refs:
                if r not in rec["refs"]:
                    rec["refs"].append(r)
        rec["grade"] = grade
        rec["sources"] = parse_sources(fields.get("来源", ""))
        rec["tags"] = tags
        rec["ratio"] = ratio_of(tags["level"], tags["money"], tags["time"], tags["will"])
        rec["dispute"] = dispute
        rec["todo"] = todo
        entries.append(rec)

    return {
        "n": sec_n,
        "title": title,
        "intro": intro,
        "guide": guide,
        "count": len(entries),
        "entries": entries,
    }


def parse_glossary(readme: str):
    m = re.search(r"^## 读懂数字（术语表）\s*$(.*?)(?=^## )", readme, re.M | re.S)
    if not m:
        return []
    terms = []
    for line in m.group(1).splitlines():
        if not line.startswith("|"):
            continue
        cells = [c.strip() for c in line.strip().strip("|").split("|")]
        if len(cells) < 2:
            continue
        if cells[0] in ("术语", "") or set(cells[0]) <= {"-", " "}:
            continue
        # README 的术语表表格末尾粘进了一条问答（"一审按规定 6 个月内审完"），它不是术语。
        # 真术语最长 9 字，这条 13 字。
        if len(cells[0]) > 12:
            continue
        terms.append({"term": cells[0], "def": cells[1]})
    return terms


def parse_longform(docs: Path, entries_by_id: dict):
    items = []
    for p in sorted(docs.glob("*.md")):
        if p.name in ("引用对照.md",):
            continue
        raw = p.read_text(encoding="utf-8")
        raw = raw.replace("[← 回总目录](../README.md)", "")
        tm = re.search(r"(?m)^# (.+)$", raw)
        title = tm.group(1).strip() if tm else p.stem
        body = re.sub(r"(?m)^# .+$", "", raw, count=1).strip()
        body, refs = split_refs(body, 0)
        body = re.sub(r"\]\(\.\./book/(\d+)-[^)]*\)", r"]", body)
        first_para = next((x.strip() for x in body.split("\n") if x.strip()), "")
        first_para = re.sub(r"[#>*`\[\]]", "", first_para).strip()
        items.append({
            "id": p.stem,
            "title": title,
            "lead": first_para[:90],
            "markdown": body,
            "refs": refs,
        })
    return items


# ------------------------------- self check -------------------------------

def balanced(text: str, start: int) -> str:
    """Return the substring of a balanced [ ... ] or { ... } starting at start."""
    open_ch = text[start]
    close_ch = "]" if open_ch == "[" else "}"
    depth, i, in_str, quote = 0, start, False, ""
    while i < len(text):
        ch = text[i]
        if in_str:
            if ch == "\\":
                i += 2
                continue
            if ch == quote:
                in_str = False
        else:
            if ch in "'\"":
                in_str, quote = True, ch
            elif ch == open_ch:
                depth += 1
            elif ch == close_ch:
                depth -= 1
                if depth == 0:
                    return text[start:i + 1]
        i += 1
    raise ValueError("unbalanced at %d" % start)


def top_level_objects(array_src: str):
    """Split '[{...},{...}]' into its top-level object strings."""
    out, i = [], 1
    while i < len(array_src):
        ch = array_src[i]
        if ch == "{":
            obj = balanced(array_src, i)
            out.append(obj)
            i += len(obj)
            continue
        i += 1
    return out


def parse_selfcheck(html: str, entries):
    by_sec = {}
    for e in entries:
        by_sec.setdefault(e["sec"], []).append(e)

    starts = [m.start() for m in re.finditer(r"\{name:'", html)]
    groups = []
    for s in starts:
        block = balanced(html, s)
        name = re.search(r"name:'([^']*)'", block).group(1)
        mod = re.search(r"mod:'([^']*)'", block).group(1)
        qm = re.search(r"qs:\[", block)
        if not qm:
            continue
        qs_src = balanced(block, qm.end() - 1)
        questions = []
        for obj in top_level_objects(qs_src):
            q = {}
            for f in ("sec", "key", "text", "hint", "rev"):
                mm = re.search(rf"{f}:\s*(?:'((?:[^'\\]|\\.)*)'|(\d+))", obj)
                if mm:
                    q[f] = mm.group(1) if mm.group(1) is not None else int(mm.group(2))
            if "sec" not in q or "key" not in q or "text" not in q:
                continue
            when = ""
            wm = re.search(r"when:p => ([^}]+)", obj)
            if wm:
                when = wm.group(1).strip()
            cond = {}
            age = re.search(r"ageAtLeast\(p,(\d+)\)", when)
            if age:
                cond["ageMin"] = int(age.group(1))
            if "p.sex === 'f'" in when:
                cond["sex"] = "f"
            if "p.sex === 'm'" in when:
                cond["sex"] = "m"
            if "p.kid === 'y'" in when:
                cond["kid"] = True

            cands = [e for e in by_sec.get(int(q["sec"]), []) if q["key"] in e["title"]]
            entry = None
            if cands:
                idx = min(int(q.get("rev", 1)) - 1, len(cands) - 1)
                entry = cands[idx]
            questions.append({
                "id": f"{int(q['sec'])}-{q['key']}",
                "sec": int(q["sec"]),
                "key": q["key"],
                "text": q.get("text", ""),
                "hint": q.get("hint", ""),
                "when": cond,
                "entryId": entry["id"] if entry else None,
            })
        groups.append({"name": name, "module": mod, "questions": questions})
    return groups


# ------------------------------- scenarios --------------------------------

def build_scenarios(entries):
    """Scenarios are curated by explicit entry id: keyword matching was too brittle.

    Each scenario has 2-3 sections with its own labels, because "先做什么 / 一次办完 /
    长期怎么做" only fits procedural cases; a birth or a death reads better as
    "头一天 / 一周内 / 别忘".
    """
    by_id = {e["id"]: e for e in entries}
    missing = []

    def refs(ids):
        out = []
        for i in ids:
            if i not in by_id:
                missing.append(i)
            elif i not in out:
                out.append(i)
        return out

    S = [
        dict(id="emergency", group="urgent", title="有人倒地 · 大出血 · 噎住",
             sub="几分钟内要做的动作", sections=[
                 ("马上做", refs(["13-1", "13-12", "13-26", "13-43", "13-16"])),
                 ("接着做", refs(["13-3", "13-7", "13-15", "13-22"])),
                 ("容易做错", refs(["13-2", "13-40", "13-47", "13-48"])),
             ]),
        dict(id="disaster", group="urgent", title="火灾 · 地震 · 野外迷路",
             sub="先保命，再求救", sections=[
                 ("现场", refs(["13-24", "13-30", "13-27", "13-22", "13-19"])),
                 ("野外", refs(["13-28", "13-29", "13-31", "13-32", "13-35"])),
                 ("提前准备", refs(["35-1", "35-2", "35-3", "35-4"])),
             ]),
        dict(id="account", group="urgent", title="账号被盗 · 手机丢了",
             sub="先挂失、改密码、留证据", sections=[
                 ("先做", refs(["14-3", "14-4", "14-5", "14-12"])),
                 ("再加固", refs(["14-1", "14-2", "14-6", "14-11"])),
                 ("你的权利", refs(["14-7", "14-8", "14-9"])),
             ]),
        dict(id="police", group="urgent", title="被传唤 · 被起诉",
             sub="先找律师，别自己解释", sections=[
                 ("先做", refs(["8-5", "8-41", "8-42", "8-39"])),
                 ("别做", refs(["8-20", "8-21", "8-17"])),
                 ("后面", refs(["8-33", "8-34", "8-35"])),
             ]),
        dict(id="death", group="urgent", title="亲人去世",
             sub="头三天要办的手续", sections=[
                 ("头一天", refs(["25-1", "25-2", "25-3"])),
                 ("一周内", refs(["25-5", "25-9", "25-10", "25-4"])),
                 ("钱和债", refs(["25-11", "25-12", "25-7"])),
             ]),
        dict(id="layoff", group="urgent", title="被裁 · 欠薪 · 工伤",
             sub="签字之前先算清", longform="被裁了之后先做什么", sections=[
                 ("签字前", refs(["19-7", "19-8", "19-4", "19-5"])),
                 ("头一周", refs(["19-6", "19-17", "19-1", "19-2"])),
                 ("别忘了", refs(["19-11", "19-14", "19-18", "19-21"])),
             ]),
        dict(id="rent", group="urgent", title="押金被扣 · 房东赶人",
             sub="留证据，别硬扛", sections=[
                 ("签约时", refs(["15-1", "15-6", "15-8"])),
                 ("被赶", refs(["15-2", "15-3", "15-17", "15-4"])),
                 ("买卖房", refs(["15-5", "15-10", "15-11"])),
             ]),
        dict(id="crash", group="urgent", title="车祸 · 保险理赔",
             sub="先救人，再定责", sections=[
                 ("现场", refs(["8-1", "13-12", "13-41", "8-42"])),
                 ("定责理赔", refs(["5-26", "5-47", "8-19"])),
                 ("别做", refs(["8-7", "8-20"])),
             ]),

        dict(id="marriage", group="stage", title="结婚领证",
             sub="钱、房、债先说清", longform="结婚划不划算", sections=[
                 ("领证前", refs(["10-13", "10-14", "10-21", "10-11"])),
                 ("钱和债", refs(["10-10", "10-12", "10-15"])),
                 ("想清楚", refs(["10-7", "10-8", "10-9"])),
             ]),
        dict(id="pregnancy", group="stage", title="怀孕到出院",
             sub="产检、报销、办证", longform="孩子出生前后要办的事", sections=[
                 ("孕早期", refs(["27-1", "27-2", "27-3", "27-4"])),
                 ("产检", refs(["27-6", "27-7", "27-11", "27-18"])),
                 ("出院前", refs(["27-12", "27-13", "27-14", "27-15"])),
             ]),
        dict(id="newborn", group="stage", title="孩子刚出生",
             sub="头一个月最要紧的几件", longform="孩子出生前后要办的事", sections=[
                 ("头一个月", refs(["20-1", "20-2", "20-4", "20-8", "20-13"])),
                 ("钱", refs(["18-1", "18-2", "18-5"])),
                 ("安全", refs(["20-9", "20-15", "20-17"])),
             ]),
        dict(id="chronic", group="stage", title="确诊慢性病",
             sub="长期怎么管、怎么省钱", longform="刚确诊慢性病之后", sections=[
                 ("头一周", refs(["16-1", "16-2", "16-3"])),
                 ("长期", refs(["16-5", "16-7", "16-11", "16-13"])),
                 ("省钱", refs(["16-6", "16-4", "5-12", "5-13"])),
             ]),
        dict(id="elderly", group="stage", title="家里有老人",
             sub="监护、遗嘱、防骗", sections=[
                 ("先办", refs(["17-1", "17-2", "17-3"])),
                 ("防骗", refs(["17-4", "17-5", "17-6"])),
                 ("照护", refs(["17-7", "17-8", "17-13"])),
             ]),
        dict(id="abroad", group="stage", title="出国旅行",
             sub="使领馆管到哪一步", sections=[
                 ("出发前", refs(["21-1", "21-2", "21-4", "21-7"])),
                 ("到了", refs(["21-11", "21-12", "21-13"])),
                 ("出事", refs(["21-3", "21-5", "21-9"])),
             ]),
        dict(id="business", group="stage", title="开店 · 做平台",
             sub="先办证，再投钱", longform="做平台要办哪些证", sections=[
                 ("开张前", refs(["12-3", "12-6", "12-7", "12-28"])),
                 ("合规", refs(["12-12", "12-13", "12-16", "12-25"])),
                 ("做平台", refs(["26-1", "26-2", "26-4", "26-5"])),
             ]),
    ]

    if missing:
        print("  ! scenario entry ids missing:", sorted(set(missing)))
    return S

# --------------------------------- main -----------------------------------

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--src", required=True, help="checkout of eternity4719/HowToLiveBetter")
    ap.add_argument("--out", default="app/src/main/assets/content")
    args = ap.parse_args()

    src = Path(args.src)
    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)

    readme = (src / "README.md").read_text(encoding="utf-8")
    ver = re.search(r"生成于\s*(\d{4}-\d{2}-\d{2})", readme)
    commit = re.search(r"正文提交\s*(\d+)", readme)
    # README 里没有版本号，就用内容源那次提交的日期和短哈希，让「内容版本」有真话可说
    git_date = git_hash = ""
    try:
        import subprocess
        git_date = subprocess.run(["git", "-C", str(src), "log", "-1", "--format=%cs"],
                                  capture_output=True, text=True).stdout.strip()
        git_hash = subprocess.run(["git", "-C", str(src), "log", "-1", "--format=%h"],
                                  capture_output=True, text=True).stdout.strip()
    except Exception as e:
        print("  ! git meta unavailable:", e)

    sections, entries = [], []
    for p in sorted((src / "book").glob("*.md")):
        sec = parse_section(p)
        sections.append({k: sec[k] for k in ("n", "title", "intro", "guide", "count")})
        entries.extend(sec["entries"])

    entries.sort(key=lambda e: (e["sec"], e["n"]))
    by_id = {e["id"]: e for e in entries}

    # validate references
    bad_refs = []
    for e in entries:
        for r in e["refs"]:
            if f"{r['sec']}-{r['n']}" not in by_id:
                bad_refs.append((e["id"], r))
    grades = {g: sum(1 for e in entries if e["grade"] == g) for g in GRADE_ORDER}
    ratios = {r: sum(1 for e in entries if e["ratio"] == r) for r in ("极高", "高", "一般")}

    longform = parse_longform(src / "docs", by_id)
    glossary = parse_glossary(readme)
    groups = parse_selfcheck((src / "selfcheck.html").read_text(encoding="utf-8"), entries)
    unmapped = [(g["name"], q["text"]) for g in groups for q in g["questions"] if not q["entryId"]]
    scenarios = build_scenarios(entries)

    meta = {
        "version": ver.group(1) if ver else git_date,
        "commit": commit.group(1) if commit else git_hash,
        "sections": len(sections),
        "entries": len(entries),
        "grades": grades,
        "ratios": ratios,
        "refs": sum(len(e["refs"]) for e in entries),
        "longforms": len(longform),
        "glossary": len(glossary),
        "questions": sum(len(g["questions"]) for g in groups),
        "scenarios": len(scenarios),
    }

    def dump(name, obj):
        p = out / name
        p.write_text(json.dumps(obj, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
        print(f"  {name:16} {p.stat().st_size/1024:8.1f} KB")

    print("writing content:")
    dump("meta.json", meta)
    dump("sections.json", sections)
    dump("entries.json", entries)
    dump("longform.json", longform)
    dump("glossary.json", glossary)
    dump("selfcheck.json", {"groups": groups, "modules": ["身体", "急救常识", "精力", "钱", "账号与防骗"]})
    dump("scenarios.json", scenarios)

    print("\nvalidation")
    print("  entries      :", len(entries), "(expect 785)")
    print("  grades       :", grades, "(expect A 498 / B 232 / C 55)")
    print("  ratios       :", ratios, "(expect 极高 123 / 高 348 / 一般 314)")
    print("  broken refs  :", len(bad_refs))
    for b in bad_refs[:5]:
        print("    ", b)
    print("  unmapped qs  :", len(unmapped))
    for u in unmapped[:5]:
        print("    ", u)
    print("  longforms    :", len(longform), "(expect 9)")
    print("  glossary     :", len(glossary), "(expect 41)")
    print("  questions    :", meta["questions"], "(expect 79)")

    ok = (len(entries) == 785 and grades == {"A": 498, "B": 232, "C": 55}
          and ratios == {"极高": 123, "高": 348, "一般": 314}
          and not bad_refs and not unmapped and len(longform) == 9)
    print("\nRESULT:", "PASS" if ok else "CHECK ABOVE")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())