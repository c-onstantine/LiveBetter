# verify-livebetter 功能地图

每张卡片对应一条用户能走到的路径。页面改了文案就同步改断言，不要为了让路径通过而放宽断言。

| 文件 | 证明什么 |
| --- | --- |
| [`launch-home.md`](launch-home.md) | 冷启动 / 引导页 / 首页渲染，崩溃日志干净 |
| [`search-filter.md`](search-filter.md) | 三条成本滑轨、计数、0 结果、目录与长文入口 |
| [`entry-detail.md`](entry-detail.md) | 条目详情、引用与术语、收藏与已做到 |
| [`scenarios.md`](scenarios.md) | 遇事 15 张卡与情境三段列表 |
| [`selfcheck.md`](selfcheck.md) | 基本情况、滚动答题、结果页与模块短板 |
| [`my-list.md`](my-list.md) | 待办 / 已做到、空态、设置与数据导出 |

写新文件时照 `launch-home.md` 的四个 H2 来：`Sub-features` / `How to get to it (user POV)` / `Driving it with adb + uiautomator` / `Gotchas`。

**先决定起点状态。** 引导页只在 `onboarded=false` 时出现；`pm clear` 之后必须按引导页断言，否则会误判。反过来，验证首页/检索时不要清数据，否则每次都要重新过引导页。