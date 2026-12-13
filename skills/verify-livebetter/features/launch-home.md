# 启动、引导与首页骨架

冷启动 App，确认它在前台、界面真的画出了内容、崩溃缓冲区干净。这是所有后续验证的地基：这一步不过，后面的路径都不用试。

## Sub-features

- 冷启动：`am force-stop` 之后再 `am start`，进程从零起来。
- 前台归属：当前窗口是 `com.ltf.livebetter/com.ltf.livebetter.MainActivity`。
- 引导页（仅首次）：叶片 Logo + `活得好` + `高性价比人生指南` + 免责声明 + `我知道了，开始用`。
- 首页：标题 `活得好`、副标题含日期、自查卡（未答时 `开始自查`，答过时 `你做到 N%`）。
- 首屏两块内容：`今天先做这三件`（带 `换一批`、`全部加入我的清单`）与 `我的清单` 预览。
- 底部三 Tab：`首页` / `遇事` / `检索`。
- 无崩溃：`logcat -b crash` 里没有本包的行。

## How to get to it (user POV)

桌面点「活得好」图标，或者在已经打开时从最近任务切回来。没有任何前置条件，不需要登录、不需要网络。

首次安装会先看到引导页，点右下角 `我知道了，开始用` 进首页；之后冷启动直接进首页。

## Driving it with adb + uiautomator

```powershell
cd H:\Project\MyProject\AndroidProject\LiveBetter
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action doctor
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action install
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action launch
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "活得好"
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action proof -Tag launch-home
```

首次装机（`pm clear` 后）先断言引导页，再点进首页：

```powershell
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "高性价比人生指南"
# 从 dump 里取「我知道了，开始用」的 bounds，点中心
& $adb shell input tap 540 2165
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "开始自查"
```

预期：
- `launch` 输出里有 `Status: ok`；
- `dump` 输出 `assert  : found "活得好"`；
- `proof` 的 `.txt` 里 `verdict : PASS`，且 `crash   : clean`。

## Gotchas

- Compose 的 `Text` 在 UI 树里是 `android.widget.TextView`，只有 `text` 属性、没有 `resource-id`，只能按文案断言；文案一改断言就挂。
- 首页有两种自查卡：没答过是 `开始自查 · 推荐 20 题`，答过是 `你做到 N%` + `看完整结果`。断言写 `你做到` 或 `开始自查` 会互相打架，按起点状态二选一。
- 底部 Tab 的 bounds 是 `y≈2185–2337`，但状态栏/导航条会因系统版本浮动，始终从 dump 取。
- `am start -W` 返回 `Status: ok` 只代表 Activity 起来了，不代表首帧画完。脚本固定等 2 秒；如果截图是黑的而 UI 树有内容，先怀疑渲染，不要重复点。
- 冷启动瞬间的 `tap` 会丢（窗口还没拿到焦点），先 `dump` 确认首页节点，再点。
- `install -r` 覆盖安装但**保留**应用数据；需要干净状态时用 `-Action clear-data`（会清掉收藏与自查答案，先问用户）。
- 截屏不要用 PowerShell 的 `>` 重定向 `exec-out`，会把 PNG 写坏；一律 `screencap` 到 `/sdcard` 再 `pull`。