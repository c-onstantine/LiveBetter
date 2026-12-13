# 我的清单、设置与关于

收藏与「已做到」的落脚点，也是这个 App 唯一有「我的数据」的地方。没有打卡、没有连击、没有排行榜。

## Sub-features

- 两个页签：`待办 N`（收藏了但没做到）、`已做到 N`（做过的）。
- 待办按毅力分组：`一次办完就行` / `要改一个习惯` / `要长期坚持`。
- 已做到：绿色对勾 + `不花钱 · 一次办完 · 证据 A` 元信息，点对勾可取消。
- 空态两种：都空时 `清单还是空的` + `去首页看看`；待办空但已做到有内容时 `待办清空了`。
- 右上角 `设置`：
  - `字号` 小 / 中 / 大，`主题` 跟随系统 / 日间 / 夜间。
  - 内容版本（`2026-12-09 · 785 条 · 35 节`、`源提交 2e42ee1`）。
  - `术语表 · 41 条`、`关于与来源`。
  - `我的数据`：`收藏 x 条 · 已做到 y 条 · 自查答案 z 个`，`导出我的数据（JSON）`、`清空我的数据`。
- 关于页：版本、免责、来源与 CC BY 4.0、数字口径、`看术语表`。

## How to get to it (user POV)

首页右上角圆形的 `我的`，或首页 `我的清单` 预览卡。设置只能从清单页右上角进，没有第四个 Tab。

## Driving it with adb + uiautomator

```powershell
$adb = "D:\ProgramSoftware\Android\Sdk\platform-tools\adb.exe"
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action launch

& $adb shell input tap 969 147            # 首页右上角 我的
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "我的清单"
& $adb shell input tap 995 138            # 右上角 设置
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "字号"
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "导出我的数据"
```

预期：清单页两个页签带计数；设置页字号/主题选中态与 `shared_prefs` 一致；改主题后返回首页，背景/文字整体切换，不需要重启。

## Gotchas

- 空态是叶片线稿 + 光晕，垂直居中；断言仍用文字（`清单还是空的` / `待办清空了`）。
- `待办` 的定义是「收藏且未做到」，所以「收藏 1、已做到 1」时待办是 0，这不是丢数据。
- 字号值只认 `0.94 / 1.0 / 1.1` 三档，写入其他值会在下次启动被夹回 `1.0`。
- 夜间模式改的是应用内主题，不动系统深色设置；模拟器系统仍是浅色时，`跟随系统` 就等于日间。
- 导出 JSON 走系统分享/保存面板，驱动时不要断言面板内部文案，断言点击后 app 不崩即可。
- `清空我的数据` 是破坏性操作，驱动脚本里默认不做；要跑先征得用户同意。