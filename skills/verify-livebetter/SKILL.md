---
name: verify-livebetter
description: Drive the 活得好 Android app (com.ltf.livebetter, single-activity Jetpack Compose) on the local API 37 emulator with adb + uiautomator, capture screenshot/UI-dump proof, and check crash logs. Use when verifying a UI change, reproducing a bug, or proving a feature still works in this repo.
---

# verify-livebetter

**App:** 活得好 (`com.ltf.livebetter`) — Compose, single activity `MainActivity`, no backend, all content bundled in assets.
**Surface:** Android phone UI on the local AVD `Medium_Phone_API_37.0` (`emulator-5554`, 1080×2400, API 37, x86_64).
**Harness:** `adb` + `uiautomator dump` (no Appium, no Espresso for this skill). Compose semantics surface as `android.widget.TextView` nodes with a `text` attribute, which is what we assert on.
**Location:** project-local skill at `<repo>\skills\verify-livebetter` (not `.cursor/`, not the global Doubao skills folder). It resolves the repo three levels up; `-Repo <path>` or `$env:LIVEBETTER_REPO` override that if the folder is copied elsewhere.

> Current state: M1–M5 are built. A cold start shows either the one-time 引导页 (`活得好` + `高性价比人生指南` + `我知道了，开始用`) or, once onboarded, the 首页 (header `活得好` + `12 月 13 日 · 星期日`, then the 自查 hero card / result card). The feature map in `features/README.md` covers 首页、检索筛选、条目详情、遇事、自查、我的清单.
>
> 首次装机（`pm clear` 之后）断言必须用引导页文案；断言首页文案前先确认 `onboarded` 已写入，否则会误判失败。

## Launch

```powershell
cd H:\Project\MyProject\AndroidProject\LiveBetter
.\gradlew.bat :app:assembleDebug --console=plain     # ~4s warm, success prints "BUILD SUCCESSFUL"
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action install
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action launch
```

Ready means all three, not just "the process answers":

1. `am start -W` prints `Status: ok` and `Activity: com.ltf.livebetter/.MainActivity`.
2. `dumpsys window | grep mCurrentFocus` contains `com.ltf.livebetter/com.ltf.livebetter.MainActivity`.
3. A UI dump contains the screen's own copy — `活得好` on 首页, or `高性价比人生指南` on the 引导页.

`launch` in the script already does `am force-stop` first, so every run is a cold start. Teardown is `-Action cleanup`.

Prereq: the emulator must already be running (`adb devices` shows one `device` line). The script refuses to guess a target if none is attached.

## Doctor

```powershell
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action doctor
```

Expected output on a healthy instance:

```
device      : emulator-5554 (sdk_gphone64_x86_64, API 37)
package     : com.ltf.livebetter v1.0
process     : running (pid 9472)            # or "not running" before launch — that is fine
focus       : app is foreground
crash buffer: clean
```

Run it first whenever a drive produces nothing, a screenshot is black, or the UI dump is empty. Exit code 2 means the package is not installed — run `-Action install`.

## Drive

All commands go through one attached device; `$adb` below is `D:\ProgramSoftware\Android\Sdk\platform-tools\adb.exe` (resolved from `local.properties`, which escapes the colon as `D\:\\...`).

```powershell
$adb = "D:\ProgramSoftware\Android\Sdk\platform-tools\adb.exe"

# 1. what is on screen (authoritative, not the screenshot)
& $adb shell uiautomator dump /sdcard/_ui.xml
& $adb pull /sdcard/_ui.xml ui.xml
# read @text / @content-desc / @bounds from ui.xml

# 2. tap the centre of a node's bounds, e.g. bounds="[0,63][281,126]"
& $adb shell input tap 140 94

# 3. type into a focused field (Chinese needs the IME; prefer ASCII test data)
& $adb shell input text "abc"

# 4. scroll a list (Compose LazyColumn responds to swipe)
& $adb shell input swipe 540 1800 540 600 300

# 5. back / home / recents
& $adb shell input keyevent 4
```

Selector policy, in order of preference:

1. **`testTag` exposed as `resource-id`.** Not wired yet. When M1 lands, add once at the Compose root:
   ```kotlin
   Box(Modifier.semantics { testTagsAsResourceId = true }) { /* app content */ }
   ```
   then `Modifier.testTag("home.selfcheck.start")` on each control, and drive with
   `resource-id="home.selfcheck.start"`. Tags are the stable handles; text is not.
2. **`content-desc`** for icon-only buttons (set `contentDescription`).
3. **Exact visible text** (`活得好`, tab labels `首页`/`遇事`/`检索`, section heading `今天先做这三件`). Works today; breaks whenever copy changes — if a text assert fails, dump the UI before assuming a bug. `开始自查` only exists before the first self-check; after that the same card reads `你做到 N%`, so assert `今天先做这三件` for a state-independent home check.

Visual baseline after the 2026-12 restyle (use it to spot regressions in screenshots, not as text asserts):

- Background is a mint gradient (`#E7F8F0 → #F4FAF7`), cards are pure white with 20–24dp corners + soft green shadow; the only dark block is the home Hero / result card (`#2FC79A → #0A8C60`).
- Accent is mint green `#12A06F`; no red, no gold, no paper texture.
- Logo is an abstract white leaf on a mint gradient tile. There is **no mascot or cartoon character** anywhere; empty states are leaf / check-mark geometry.
- Every tappable control scales down while pressed and springs back (`Modifier.pressScale`); if a screenshot shows a card mid-shrink, that is the pressed state, not a layout bug.

Screen geometry: 1080×2400 px. Status bar text sits at y≈63–126. The bottom bar is a **floating pill** (18dp side margins), so the three tab centres are x≈211 / 540 / 869, y≈2190; read bounds from the dump instead of hard-coding. Every secondary page has a 42dp round back chip at x≈96, y≈137 (白底圆形 + 阴影), so `input tap 96 137` backs out one page on 条目/节/长文/清单/设置/术语表/关于/自查/结果.

`uiautomator dump` returns only the nodes currently composed. A `LazyColumn` that has scrolled only exposes the visible window, so answer/scroll-then-dump in a loop instead of expecting 20 questions in one dump.

## Evidence

`docs/verification/` is the proof directory; the script writes `<tag>-<timestamp>.png|.xml|.txt` there and nothing in cleanup deletes it.

```powershell
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action proof -Tag home
# writes proof-home-*.png + .xml + .txt with launch line, pid, focus, crash buffer, PASS/FAIL
```

Proof standards for this app:

- Drive the **real user path** (tap the actual button, not an internal shortcut). Today that path is only "cold start → the screen renders".
- Capture **action and result**: the UI dump or screenshot before the tap and after it, so the state change is visible.
- Assert on the **UI tree**, not only the bitmap: a screenshot can show stale pixels after a failed recomposition.
- Check side effects where they exist: favourites / answers / settings live in `databases/` and `shared_prefs/`; inspect with
  `& $adb shell run-as com.ltf.livebetter ls -R files databases shared_prefs` (debug build only). Content itself lives in assets and should never change at runtime.
- `adb logcat -d -b crash -t 300` must contain no line for `com.ltf.livebetter`. A JS-free Compose app that "works" while the crash buffer has entries is not a pass.
- A blank screenshot with a non-empty UI dump means a rendering problem, not a drive problem — say so instead of retrying.

## Cleanup

```powershell
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action cleanup
```

Stops the app (`am force-stop`), removes `/sdcard/_ui.xml` and `/sdcard/_verify.png`, leaves `docs/verification/` untouched. **Never uninstall the package** — it deletes favourites and self-check answers the user may have entered. Run cleanup after every failed attempt too, so the emulator is never left with a half-driven app.

`-Action clear-data` runs `adb shell pm clear com.ltf.livebetter` — it wipes all user data for the app. Only use it when the user asked for a fresh-state run.

Isolation: there is exactly one emulator and one app package, so **two drives cannot run side by side**. If another run is in progress, wait; do not attach a second `adb` client to the same instance.

## Helpers

`scripts/verify.ps1` (PowerShell 7 or 5.1). Run it from anywhere; it resolves the repo itself (`-Repo` > `$env:LIVEBETTER_REPO` > default). Add `-Repo` only when the checkout moved.

| Action | Does | Notes |
| --- | --- | --- |
| `doctor` | prints device/package/process/focus/crash | read-only; exit 2 if not installed |
| `build` | `gradlew.bat :app:assembleDebug` | prints APK size |
| `install` | `adb install -r` the debug APK | needs the APK built |
| `launch` | force-stop + `am start -W` + 2s wait | fails unless `Status: ok` |
| `shot` | screencap → `docs/verification/shot-*.png` | |
| `dump [-Expect "text"]` | uiautomator dump → `docs/verification/ui-*.xml`, optional assert | exit 1 when text missing |
| `proof [-Tag name]` | launch + screenshot + dump + crash check + `.txt` verdict | the standard proof unit |
| `cleanup` | force-stop + delete device scratch files | keeps evidence |
| `clear-data` | `pm clear` | destructive, ask first |

Do not redirect `adb exec-out screencap` with `>` in PowerShell — it corrupts the PNG. Always `screencap` to `/sdcard` then `adb pull` (the script does this).

## Known gaps

- No `testTag`s yet, so every selector is text-based; add them before the copy starts moving between releases.
- 长文正文是简化 markdown（标题/段落/列表/表格），表格渲染成纵向「定义列表」而非真表格；断言只认文字，不认排版。
- 自查结果页的数字依赖已答题数，`答了 N 题` 会随驱动过程变化，只断言句式不断言具体数字。
- Rows inside 目录/检索 use `1-1` style numbers (section-entry), not a global index; assert on the title, not the number.
- The emulator clock is UTC-ish (status bar 6:26 while local time was 18:26); do not assert on wall-clock text.
- Chinese input via `adb shell input text` is unreliable; use ASCII fixtures (`zzzz` for the 0-result path) or drive with taps only.