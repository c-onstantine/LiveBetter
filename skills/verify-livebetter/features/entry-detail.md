# 条目详情、引用与术语

每条建议的正文页，是「看完就能做」的落点：说人话、马上做、成本、常见错误、来源，再加上跨条目的引用跳转和术语解释。

## Sub-features

- 顶部返回条带来源（如 `第 13 节 · 第 1 条` 或 `我的清单`）。
- 标题 + 标签行：性价比（`极高` / `高` / `一般`）、证据（`证据 A`）、`不花钱`、`一次办完`、`1 分钟`。
- 正文分段：`说人话` `马上做` `成本` `容易做错` `为什么` 等小标签 + 段落，段内有两类可点元素：
  - `{{r:sec-n}}` 引用 → 渲染成 `第 s 节第 n 条`，点开跳到那条，顶部出现返回原条的条。
  - 术语 → 浅金底，点开底部弹层（术语名 + 解释 + `全部 41 条术语见「我的 · 设置 · 术语表」`）。
- 底部吸底动作：`收藏` / `已收藏`、`标记已做到` / `已做到`，两处状态与顶部同步。
- 底部 `来源` 区：原始链接列表。

## How to get to it (user POV)

三条路都行：`检索` 结果点一行、`目录` 展开某节点条目、`遇事` 情境卡里点条目。最稳的是遇事第一张卡的第一条（有人倒地）。

## Driving it with adb + uiautomator

```powershell
$adb = "D:\ProgramSoftware\Android\Sdk\platform-tools\adb.exe"
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action launch

# 首页 → 遇事 → 卡 01 → 第一条
& $adb shell input tap 540 2261
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "有人倒地"
& $adb shell input tap 280 480
& $adb shell input tap 400 570
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "收藏"

# 收藏开关：点顶部 收藏，dump 应出现「已收藏」
& $adb shell input tap 995 130
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "已收藏"

# 术语弹层：点正文里的浅金底词（坐标按截图量，弹层出现后 dump 有「术语」）
& $adb shell input tap 884 1148
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "术语"
```

预期：进入后正文按段渲染；点术语出现底部弹层，弹层里能看到该词的解释；点 `收藏` 后顶部与吸底同时变 `已收藏`。

## Gotchas

- 术语没有独立节点，只能点文字坐标；点偏了不会有任何反馈，先截图确认浅金底的位置再点。
- 引用跳转会在栈上多压一层，返回是逐层 pop，不是直接回首页；连按返回键会一路退到桌面。
- 收藏/已做到写 `shared_prefs`，`install -r` 不会清；要空状态得 `clear-data`。
- 顶部 `收藏` 与吸底按钮是两处独立渲染，只看一处可能误判；两个都断言才稳。
- 正文里的引用文案是 `第 13 节第 1 条` 这种中文句式，断言 `第` 字即可，别断言具体节号（内容会重排）。