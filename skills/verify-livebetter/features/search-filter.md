# 检索与筛选

检索页是「按成本挑」的入口：三条滑轨决定花多少钱、多少时间、多少毅力，chips 叠加证据/人群，结果实时收缩；目录视图给另一条路（35 节 + 9 篇长文）。

## Sub-features

- 视图切换：`筛选` / `目录` 两个 segment，默认筛选。
- 三条滑轨：`花钱`（0 元 / 几十 / 几百+）、`时间`（顺手 / 几小时 / 每天）、`毅力`（不用 / 一点 / 很多）。拖到右端是「不限」，不是「更贵」。
- 计数：无筛选时 `全部 785 条`；有筛选时 `785 条 → N 条` 并出现 `清空`。
- chips：`证据 A/B/C`、`金钱` `死亡率` `自由`、`怀孕` `婴幼儿` `孩子` `老人` `35岁` `60岁` `女性`，可多选。
- 排序：`性价比` / `证据` / `书内顺序`。
- 0 结果：叶片空态 + 一句放宽建议，`清空` 仍可用。可用高度不足 340dp 时空态自动切紧凑版（84dp 图），标题与说明不能被裁掉。
- 目录：`长文 · 9 篇` 横向卡片 + `35 节` 手风琴；展开某节出现 `本节导语与分组` 与条目列表。

## How to get to it (user POV)

底部第三个 Tab `检索`。不需要从别处进，也不需要先答自查。

## Driving it with adb + uiautomator

```powershell
$adb = "D:\ProgramSoftware\Android\Sdk\platform-tools\adb.exe"
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action launch

# 进检索
& $adb shell input tap 900 2261
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "全部 785 条"

# 0 结果：点搜索框、输入 ASCII、收起键盘
& $adb shell input tap 540 282
& $adb shell input text "zzzz"
& $adb shell input keyevent 4
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "清空"
```

预期：进页时计数是 `全部 785 条`，右上角是 `极高 123 · 高 348`；输入 `zzzz` 后计数行变成 `785 条 → 0 条`，列表换成空态，`清空` 把搜索词与滑轨一起复位。

拖滑轨：从 dump 取轨道 bounds，横向 `input swipe` 到右端三分之一处，再 dump 看计数是否变化。不要断言具体数字（筛选规则会随内容版本变），只断言「计数变成了 `→` 形态」。

## Gotchas

- 滑轨是 Canvas 自绘，UI 树里没有节点，只能按几何坐标拖；拖动后要松手（`input swipe` 自带），`input tap` 不会改值。
- 计数行的文案有两种形态，断言 `全部 785 条` 只在「无筛选」时成立；有筛选后要断言 `→`。
- 中文搜索没法用 `input text` 可靠输入，0 结果路径统一用 `zzzz`。
- 目录里的长文卡片是横向 `LazyRow`，第二张会被屏幕右缘裁掉一截，这是可滑动的提示，不是布局 bug。
- 展开某节后条目编号是 `节-条`（如 `1-35`），不是全局序号；断言标题，不要断言编号。
- 0 结果时不要断言空态的具体文案，它在「建议放宽哪个条件」时会随状态变化；断言 `清空` 或计数行更稳。