# 重拍 docs/shots 下的 20 张运行截图（模拟器 emulator-5554，1080x2400）
# 用法： pwsh -File .\tools\capture_shots.ps1
$ErrorActionPreference = 'Stop'
$adb = 'D:\ProgramSoftware\Android\Sdk\platform-tools\adb.exe'
$shots = Join-Path $PSScriptRoot '..\docs\shots' | Resolve-Path
$pkg = 'com.ltf.livebetter'

function A { & $adb -s emulator-5554 @args }
function Tap($x, $y, $wait = 2) { A shell input tap $x $y | Out-Null; Start-Sleep -Seconds $wait }
function Shot($name) {
  & $adb -s emulator-5554 exec-out screencap -p > (Join-Path $shots $name)
  Write-Output "  -> $name"
}

A install -r (Join-Path $PSScriptRoot '..\app\build\outputs\apk\debug\app-debug.apk') | Select-Object -Last 1
A shell pm clear $pkg | Out-Null
A shell am start -n "$pkg/.MainActivity" | Out-Null
Start-Sleep -Seconds 7

# 引导 / 首页
Shot '01-onboarding.png'
Tap 540 2193 3
Shot '02-home.png'

# 遇事 / 检索
Tap 540 2198 2
Shot '03-scenarios.png'
Tap 864 2198 2
Shot '04-browse.png'

# 目录 / 展开 / 节详情 / 长文 / 条目
Tap 925 142 2
Shot '05-directory.png'
Tap 500 960 2
Shot '06-directory-expanded.png'
Tap 330 1070 2
Shot '07-section.png'
Tap 222 1130 3
Shot '09-entry.png'
A shell input keyevent 4 | Out-Null; Start-Sleep 2
A shell input keyevent 4 | Out-Null; Start-Sleep 2
Tap 360 612 3
Shot '08-longform.png'
A shell input keyevent 4 | Out-Null; Start-Sleep 2

# 遇事详情
Tap 540 2198 2
Tap 290 500 3
Shot '10-scenario.png'
A shell input keyevent 4 | Out-Null; Start-Sleep 2

# 自查三步
Tap 216 2198 2
Tap 264 780 3
Shot '11-selfcheck.png'
Tap 894 2180 3
Tap 132 694 1
Tap 322 970 1
Tap 132 1248 1
Shot '12-quiz.png'
Tap 894 2180 3
Shot '13-result.png'
Tap 344 1658 3

# 清单 / 设置 / 术语表 / 关于
Tap 924 162 3
Shot '14-mylist.png'
Tap 984 138 3
Shot '16-settings.png'
Tap 540 808 3
Shot '17-glossary.png'
A shell input keyevent 4 | Out-Null; Start-Sleep 2
Tap 540 966 3
Shot '18-about.png'

# 夜间首页
A shell input keyevent 4 | Out-Null; Start-Sleep 2
Tap 602 587 3
A shell input keyevent 4 | Out-Null; Start-Sleep 2
A shell input keyevent 4 | Out-Null; Start-Sleep 2
Tap 216 2198 3
Shot '19-dark-home.png'

# 回到日间，搜一个不存在的词看空态
Tap 924 162 2
Tap 984 138 2
Tap 432 587 2
A shell input keyevent 4 | Out-Null; Start-Sleep 2
A shell input keyevent 4 | Out-Null; Start-Sleep 2
Tap 864 2198 2
Tap 798 142 2          # 上一轮停在目录，先切回筛选
Tap 540 300 1
A shell input text 'zzzz' | Out-Null
Start-Sleep 2
A shell input keyevent 4 | Out-Null; Start-Sleep 2   # 有键盘时这次 back 只收键盘
Shot '20-empty.png'
Tap 972 286 1          # 清掉关键词，别把查询留在 app 里

Write-Output 'done'