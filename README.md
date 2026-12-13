# 活得好 · LiveBetter

把开源书 **[HowToLiveBetter](https://github.com/eternity4719/HowToLiveBetter)**（高性价比人生指南）做成一个**完全离线**的 Android App：能按「花钱 / 时间 / 毅力」三条成本滑轨筛选 785 条建议，能做一次自查看自己漏了哪块，也能在出事时直接翻到该干什么。

不是把网页塞进 WebView，也不是纯阅读器 —— 书里每条建议本来就有成本、收益、证据等级和出处，App 用这些结构化字段做筛选、体检、排序和清单。

<p>
  <img src="docs/shots/02-home.png" width="240" alt="首页：自查结果与今天先做这三件">
  <img src="docs/shots/04-browse.png" width="240" alt="检索：三条成本滑轨">
  <img src="docs/shots/03-scenarios.png" width="240" alt="遇事：情境卡">
</p>

`Kotlin` · `Jetpack Compose` · `Material 3` · `minSdk 34` · `无网络权限` · 内容 `CC BY 4.0`

---

## 这本书是哪来的

| 项 | 值 |
| --- | --- |
| 上游项目 | [eternity4719/HowToLiveBetter](https://github.com/eternity4719/HowToLiveBetter) — 高性价比人生指南 |
| 上游许可 | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)（Creative Commons Attribution 4.0） |
| 使用的内容版本 | `2026-12-09`，对应上游提交 [`2e42ee1`](https://github.com/eternity4719/HowToLiveBetter/commit/2e42ee1) |
| 内容来源 | 上游仓库的 `book/`、`README.md`、`selfcheck.html`、`docs/` 里的 Markdown / HTML，**不是**从 PDF 里抠的文字 |
| 关系 | 非官方 App，与上游作者无隶属关系；内容版权归原作者，本仓库只做结构化与呈现 |

上游那本是「每条建议都写明成本、收益、证据等级、原始出处」的书，引用只取期刊论文与官方文件。这个 App 把书拆成 7 份 JSON 随包发布：**785 条建议 / 35 节 / 9 篇长文 / 41 条术语 / 79 道自查题 / 15 张情境卡 / 638 处跨条引用**，全程不联网。

### 相对上游做了什么

- 解析上游 Markdown/HTML 里的条目结构（成本、收益、证据、出处、分组），落成 `app/src/main/assets/content/*.json`；
- 给每条补三种成本档位与性价比分档，支撑滑轨筛选和「性价比」排序；
- 把书里的自查问卷改写成 79 道可交互题目，按五个体检模块出分；
- 保留每条正文底部的来源与链接，App 里「关于与来源」页可查上游仓库与内容版本。

内容管线是 `tools/build_content.py`，可复现：

```powershell
python tools\build_content.py --src C:\path\to\HowToLiveBetter --out app\src\main\assets\content
```

脚本会校验条数、等级分布、断链、未映射题目与术语数量，最后一行必须是 `RESULT: PASS` 才算通过。

---

## 三种用法

| 入口 | 解决的问题 | 形态 |
| --- | --- | --- |
| **首页 · 自查** | 我到底漏了哪块 | 选模块和题量 → 答题 → 「你做到 N%」、五模块短板、先做这三件 |
| **遇事** | 现在出事了，先干什么 | 15 张情境卡，按「马上做 / 接着做 / 容易做错」分段 |
| **检索** | 预算有限，先做哪件 | 三条成本滑轨 + 证据等级 + 人群 chips + 性价比排序，另附目录与长文 |

收藏与「已做到」进「我的清单」，按毅力分组。**没有**打卡、连击、排行榜、账号、推送。

<p>
  <img src="docs/shots/11-selfcheck.png" width="200" alt="自查：选模块和题量">
  <img src="docs/shots/12-quiz.png" width="200" alt="答题：做到了 / 没做到 / 跳过">
  <img src="docs/shots/13-result.png" width="200" alt="结果：你做到 67%">
  <img src="docs/shots/10-scenario.png" width="200" alt="遇事情境详情">
</p>

<details>
<summary>其余截图（检索目录 / 节详情 / 条目 / 清单 / 设置 / 深色）</summary>

<p>
  <img src="docs/shots/05-directory.png" width="200" alt="检索目录">
  <img src="docs/shots/07-section.png" width="200" alt="节详情">
  <img src="docs/shots/09-entry.png" width="200" alt="条目详情">
  <img src="docs/shots/08-longform.png" width="200" alt="长文">
</p>
<p>
  <img src="docs/shots/14-mylist.png" width="200" alt="我的清单空态">
  <img src="docs/shots/16-settings.png" width="200" alt="设置">
  <img src="docs/shots/20-empty.png" width="200" alt="检索无结果">
  <img src="docs/shots/19-dark-home.png" width="200" alt="深色模式首页">
</p>

</details>

---

## 下载安装

到 [Releases](https://github.com/c-onstantine/LiveBetter/releases) 下载最新 `LiveBetter-v1.0.apk`，传到手机上安装（需要允许安装未知来源应用）。

- 系统要求：Android 14（API 34）及以上；
- 首次启动是 3 屏引导，之后直接进首页；
- 应用不申请网络权限，装完断网也能用。

> Release 里的 APK 是 debug 签名，用于自用与试用；要上架或长期分发请用自己的 keystore 重新签名。

## 自己构建

要求：JDK 17+、Android SDK Platform 37、一台 API 34+ 的设备或模拟器。

```powershell
git clone https://github.com/c-onstantine/LiveBetter.git
cd LiveBetter

# 指向本机 SDK
echo "sdk.dir=D\:\\path\\to\\Android\\Sdk" > local.properties

.\gradlew.bat :app:assembleDebug --console=plain
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.ltf.livebetter/.MainActivity
```

技术栈：Kotlin 2.2 + Jetpack Compose（Material 3），单 Activity；导航是手写返回栈，内容用 `org.json` 解析，偏好用 `SharedPreferences`，**没有** Room / DataStore / navigation-compose / 网络库。

| 组件 | 版本 |
| --- | --- |
| Gradle / AGP | 9.6.0 / 9.5.3 |
| Kotlin | 2.2.10 |
| Compose BOM | 2026.02.01 |
| compileSdk / targetSdk / minSdk | 37 / 37 / 34 |

## 内容产物

```
app/src/main/assets/content/
  meta.json        版本、统计、模块定义
  sections.json    35 节（标题、导语、分组、条目序号）
  entries.json     785 条（成本、收益、证据、出处、成本档位、性价比）
  longform.json    9 篇长文
  glossary.json    41 条术语
  selfcheck.json   79 道题（模块、权重、关联条目）
  scenarios.json   15 张情境卡（时间线分段 + 关联条目）
```

## 目录

```
app/src/main/java/com/ltf/livebetter/
  MainActivity.kt            单 Activity、主题、底部 Tab、转场
  data/Content.kt            内容模型、org.json 解析、索引
  data/AppState.kt           全局状态、偏好、筛选、自查、清单
  ui/Common.kt               卡片、标签、滑轨、富文本、空态、返回键、按压缩放
  ui/HomeScreen.kt           首页（自查卡 / 结果卡 / 今天三件）
  ui/BrowseScreen.kt         检索（筛选 / 目录 / 长文横滑）
  ui/ScenarioScreens.kt      遇事网格与情境详情
  ui/EntryScreen.kt          条目详情、引用跳转、术语弹层
  ui/SelfCheckScreens.kt     基本情况、答题、结果
  ui/ListSettingsScreens.kt  清单、设置、关于、术语表、引导
  ui/LongformScreens.kt      长文、节详情、简化 markdown
  ui/theme/                  调色、字体、主题
tools/build_content.py       内容管线（Python 标准库）
tools/capture_shots.ps1      模拟器批量重拍截图
docs/设计文档.md              设计定稿与取舍
docs/实现记录.md              实现与设计的差异、踩坑记录
docs/shots/                 模拟器实拍（20 张）
skills/verify-livebetter/   项目内验证技能（adb + uiautomator 驱动与留证）
```

## 视觉与交互

- 淡薄荷渐变打底（`#E7F8F0 → #F4FAF7`）+ 纯白卡面 + 深绿墨 `#0F231B` + 主色 `#12A06F`；卡片 20dp 圆角、1dp 细边、柔绿阴影；整套深色模式。
- 所有可点控件都有按压反馈：`Modifier.pressScale()` 按下缩到 0.94–0.99，松手用 spring 回弹过冲；返回键还会在按下时把箭头向左挪一点。
- Logo 是抽象叶片，没有拟人形象；图标全部自绘，线宽统一。

## 验证

仓库内带一个可复跑的验证技能（adb + uiautomator，真机/模拟器都行）：

```powershell
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action doctor
pwsh -File .\skills\verify-livebetter\scripts\verify.ps1 -Action proof -Tag launch-home
```

最近一次记录：`docs/verification/proof-launch-home.txt` → `verdict : PASS`、`crash : clean`。

## 隐私

- 没有 `INTERNET` 权限，没有统计 SDK、没有账号体系；
- 自查答案、收藏、字号、主题只写在本机 `SharedPreferences`；
- 设置里可一键清空全部本地数据。

## 许可与免责

- **App 代码**：© 2026 c-onstantine，保留所有权利（如需转载或商用请先联系）。
- **书籍内容**：版权归 [HowToLiveBetter](https://github.com/eternity4719/HowToLiveBetter) 原作者所有，按 **CC BY 4.0** 许可使用；本仓库保留署名、原始链接与内容版本，未改动原文事实与出处。若上游更新或要求下架，会同步处理。
- **免责**：App 内的医疗、法律、理财内容是对公开资料的整理，不构成医嘱、法律意见或投资建议；具体情况请咨询专业人士或查阅原始文件。

## 致谢

- [eternity4719/HowToLiveBetter](https://github.com/eternity4719/HowToLiveBetter)：全部内容与引用来源；
- 书中引用的期刊论文、WHO / NHTSA / 国家统计局等官方文件：每条正文底部保留出处。