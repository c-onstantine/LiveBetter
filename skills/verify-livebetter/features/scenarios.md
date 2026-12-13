# 遇事

出事时才会打开的页面。按「已经在发生」和「到了某个阶段」分组，每张卡是一段时间线，不是文章。

## Sub-features

- 两组：`出事了`（01–08）、`到阶段了`（09–15），共 15 张卡。
- 卡片：朱红编号 + 标题（两行内）+ 一句副标题；同排卡片等高，行高按内容自适应。
- 情境详情：按自定义分段（如 `马上做` / `接着做` / `容易做错`，或 `头一天` / `一周内` / `钱和债`）列条目，每段带条数。

## How to get to it (user POV)

底部第二个 Tab `遇事`。不需要先搜，也不需要先自查——出事了才打开，打开就有顺序。

## Driving it with adb + uiautomator

```powershell
$adb = "D:\ProgramSoftware\Android\Sdk\platform-tools\adb.exe"
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action launch

& $adb shell input tap 540 2261
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "出事了"
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "先保命，再求救"

# 打开第一张卡
& $adb shell input tap 280 480
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "马上做"
```

预期：网格双列、编号 `01`…`15`；点开第一张卡能看到分段标题与该段条目，条目可点进正文。

## Gotchas

- 卡片标题最多两行，超长会省略号；断言用前半句（`有人倒地`），不要断言整句。
- 分段标题是数据里的自定义文案，不同卡不一样（`马上做` 只出现在急救卡），断言时选当前卡真实的分段。
- 网格是纵向 `Column` + 手写 `chunked(2)`，不是 `LazyVerticalGrid`；整页在一个滚动容器里，滑动一次可能跨过一整行。
- 卡片高度按内容自适应但同排等高，标题一行/两行会让整排高度变化，不要用固定 y 坐标点第二排。