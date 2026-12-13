param(
  [ValidateSet('doctor', 'build', 'install', 'launch', 'shot', 'dump', 'proof', 'cleanup', 'clear-data')]
  [string]$Action = 'doctor',
  [string]$Tag = '',
  [string]$Expect = '',
  [string]$Repo = ''
)

$ErrorActionPreference = 'Stop'

# The skill sits at <repo>\skills\verify-livebetter, so the repo is three levels up.
# -Repo or $env:LIVEBETTER_REPO override it when the skill is copied elsewhere.
$repo = if ($Repo) { (Resolve-Path $Repo).Path }
        elseif ($env:LIVEBETTER_REPO) { (Resolve-Path $env:LIVEBETTER_REPO).Path }
        else { (Resolve-Path (Join-Path $PSScriptRoot '..\..\..')).Path }
if (-not (Test-Path (Join-Path $repo 'settings.gradle.kts'))) {
  throw "Not an Android project root: $repo. Pass -Repo <path> or set `$env:LIVEBETTER_REPO."
}
$evidence = Join-Path $repo 'docs\verification'
$apk = Join-Path $repo 'app\build\outputs\apk\debug\app-debug.apk'
$pkg = 'com.ltf.livebetter'
$activity = 'com.ltf.livebetter/.MainActivity'

# --- resolve adb from local.properties -------------------------------------
$localProps = Join-Path $repo 'local.properties'
if (-not (Test-Path $localProps)) { throw "local.properties not found at $localProps" }
$sdk = $null
if ((Get-Content $localProps -Raw) -match '(?m)^sdk\.dir=(.+)$') {
  $sdk = $Matches[1].Trim() -replace '\\:', ':' -replace '\\\\', '\'
}
$adb = if ($sdk -and (Test-Path (Join-Path $sdk 'platform-tools\adb.exe'))) {
  Join-Path $sdk 'platform-tools\adb.exe'
} else { 'adb' }

function Get-Serial {
  $line = (& $adb devices) | Where-Object { $_ -match '\sdevice$' } | Select-Object -First 1
  if (-not $line) { throw 'No adb device in state "device". Start the emulator (Medium_Phone_API_37.0) or check `adb devices`.' }
  ($line -split '\s+')[0]
}

$serial = $null
if ($Action -notin @('build')) { $serial = Get-Serial }

function A { & $adb -s $serial @args }
function Stamp { if ($Tag) { $Tag } else { Get-Date -Format 'yyyyMMdd-HHmmss' } }

New-Item -ItemType Directory -Force -Path $evidence | Out-Null

switch ($Action) {

  'doctor' {
    $sdkVer = (A shell getprop ro.build.version.sdk).Trim()
    $model = (A shell getprop ro.product.model).Trim()
    $ver = ((A shell dumpsys package $pkg) | Select-String 'versionName=' | Select-Object -First 1) -replace '.*versionName=', ''
    $appPid = (A shell pidof $pkg) -join ''
    $focus = ((A shell dumpsys window) | Select-String 'mCurrentFocus') -join ''
    $crash = ((A logcat -d -b crash -t 300) | Select-String $pkg) -join "`n"

    "device      : $serial ($model, API $sdkVer)"
    "package     : $pkg $(if ($ver) { "v$($ver.Trim())" } else { 'NOT INSTALLED' })"
    "process     : $(if ($appPid) { "running (pid $appPid)" } else { 'not running' })"
    "focus       : $(if ($focus -match [regex]::Escape($pkg)) { 'app is foreground' } else { 'app is NOT foreground' })"
    "crash buffer: $(if ($crash) { 'HAS CRASHES' } else { 'clean' })"
    if ($crash) { $crash }
    if ($sdkVer -ne '37') { 'WARN: expected API 37 (minSdk 34, target 37); UI bounds below assume the 1080x2400 AVD.' }
    if (-not $ver) { exit 2 }
  }

  'build' {
    Push-Location $repo
    try {
      & (Join-Path $repo 'gradlew.bat') :app:assembleDebug --console=plain
      if ($LASTEXITCODE -ne 0) { throw "gradle assembleDebug failed ($LASTEXITCODE)" }
    } finally { Pop-Location }
    "apk: $apk ($([math]::Round((Get-Item $apk).Length / 1MB, 1)) MB)"
  }

  'install' {
    & $adb -s $serial install -r $apk
    if ($LASTEXITCODE -ne 0) { throw "install failed ($LASTEXITCODE)" }
  }

  'launch' {
    A shell am force-stop $pkg | Out-Null
    $out = (A shell am start -W -n $activity) -join "`n"
    $out
    if ($out -notmatch 'Status: ok') { throw 'launch did not report Status: ok' }
    Start-Sleep -Seconds 2
  }

  'shot' {
    $name = "shot-$(Stamp).png"
    A shell screencap -p /sdcard/_verify.png | Out-Null
    & $adb -s $serial pull /sdcard/_verify.png (Join-Path $evidence $name) | Out-Null
    "evidence: $(Join-Path $evidence $name)"
  }

  'dump' {
    $name = "ui-$(Stamp).xml"
    $dest = Join-Path $evidence $name
    A shell uiautomator dump /sdcard/_ui.xml | Out-Null
    & $adb -s $serial pull /sdcard/_ui.xml $dest | Out-Null
    "evidence: $dest"
    if ($Expect) {
      $xml = Get-Content $dest -Raw
      if ($xml -notmatch [regex]::Escape($Expect)) {
        Write-Error "expected text not found on screen: $Expect"
        exit 1
      }
      "assert  : found `"$Expect`""
    }
  }

  'proof' {
    $stamp = Stamp
    A shell am force-stop $pkg | Out-Null
    $launch = (A shell am start -W -n $activity) -join "`n"
    Start-Sleep -Seconds 2
    $png = Join-Path $evidence "proof-$stamp.png"
    $xml = Join-Path $evidence "proof-$stamp.xml"
    $txt = Join-Path $evidence "proof-$stamp.txt"
    A shell screencap -p /sdcard/_verify.png | Out-Null
    & $adb -s $serial pull /sdcard/_verify.png $png | Out-Null
    A shell uiautomator dump /sdcard/_ui.xml | Out-Null
    & $adb -s $serial pull /sdcard/_ui.xml $xml | Out-Null
    $focus = ((A shell dumpsys window) | Select-String 'mCurrentFocus') -join ''
    $appPid = (A shell pidof $pkg) -join ''
    $crash = ((A logcat -d -b crash -t 300) | Select-String $pkg) -join "`n"
    $ok = ($launch -match 'Status: ok') -and ($focus -match ([regex]::Escape($pkg) + '/[^\s]*MainActivity')) -and [bool]$appPid -and (-not $crash)
    @(
      "time    : $(Get-Date -Format o)"
      "device  : $serial"
      "package : $pkg"
      "launch  : $($launch -join ' | ')"
      "pid     : $appPid"
      "focus   : $focus"
      "crash   : $(if ($crash) { $crash } else { 'clean' })"
      "shot    : $png"
      "ui      : $xml"
      "verdict : $(if ($ok) { 'PASS' } else { 'FAIL' })"
    ) | Set-Content -Encoding utf8 $txt
    Get-Content $txt
    "evidence: $txt"
    if (-not $ok) { exit 1 }
  }

  'cleanup' {
    A shell am force-stop $pkg | Out-Null
    A shell rm -f /sdcard/_verify.png /sdcard/_ui.xml | Out-Null
    "stopped $pkg; scratch files removed; evidence left in $evidence"
  }

  'clear-data' {
    # destructive: wipes favourites / answers / settings for this package only
    A shell pm clear $pkg
  }
}