# 自查

首页的主入口。不是考试，是体检：答 20 题左右就能出结果，答一半也能看，退出不丢。

## Sub-features

- 第一步「基本情况」：年龄输入（可不填）、性别（`男` / `女` / `不想说`）、有没有孩子（`有` / `没有` / `不想说`），以及 `查哪几块` 的模块多选（默认全选）。
- 底部按钮 `开始答题`，右上角显示预计题数（`推荐 20 题`）。
- 第二步答题：分组标题 + 每题三态 `做到了` / `没做到` / `跳过`，顶部进度条与 `已答 N · 可以随时退出，回来接着答`。
- 底部按钮先显示 `先答一题`（跳到下一道未答），答到阈值后变 `看结果`。
- 结果页：`你做到 N%`、`做到 x 项，没做到 y 项`、四个统计块、`哪一块漏得最多` 的模块条、`先做这三件`、`全部加入我的清单`、`已经做到的（N）展开`。

## How to get to it (user POV)

首页最上面的自查卡 → `开始自查`。结果出来以后再进首页，卡片会变成结果摘要，点 `看完整结果 →` 回到结果页，`重新答` 重开。

## Driving it with adb + uiautomator

```powershell
$adb = "D:\ProgramSoftware\Android\Sdk\platform-tools\adb.exe"
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action launch

& $adb shell input tap 316 672          # 开始自查（坐标从 dump 取）
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "查哪几块"
& $adb shell input tap 908 2184          # 开始答题
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action dump -Expect "没做到"
```

答题循环（可见窗口只有 3–5 题，必须滚动 + dump）：

```powershell
for ($i=0; $i -lt 8; $i++) {
  & $adb shell uiautomator dump /sdcard/_ui.xml | Out-Null
  & $adb pull /sdcard/_ui.xml ui.xml | Out-Null
  [xml]$x = Get-Content ui.xml
  foreach ($n in $x.SelectNodes("//node[@text='没做到']")) {
    if ($n.bounds -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
      $cx=[int](([int]$matches[1]+[int]$matches[3])/2); $cy=[int](([int]$matches[2]+[int]$matches[4])/2)
      if ($cy -lt 2100) { & $adb shell input tap $cx $cy }
    }
  }
  & $adb shell input swipe 540 1800 540 900 250
}
```

预期：`已答` 的数字随点击增长；答够后底部按钮变 `看结果`，点开出现 `你做到` 与 `漏得最多的是`。

## Gotchas

- 题目在 `Column(verticalScroll)` 里，UI 树只暴露可见窗口；一次 dump 最多 3–5 题，必须循环。
- `做到了` / `没做到` 是同一题的两个 chip，点了会换选中态但两个文本都还在；重复点会反复翻转答案，不会累加题数。
- 底部按钮文案会从 `先答一题` 变 `看结果`，断言按钮前先看当前状态。
- 结果数字依赖已答集合，`答了 N 题` 会随驱动路径变，断言句式（`你做到`、`漏得最多的是`）不要断言百分比。
- 答题进度写 `shared_prefs`，中途退出再进会接着答；要重置用设置里的 `清空我的数据`。