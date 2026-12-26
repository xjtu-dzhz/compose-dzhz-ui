# 写一页控件说明

一个控件三样东西，缺一不可，`id` 三处相同（小写加连字符）：

1. 演示：`demo/src/commonMain/kotlin/io/github/dzhz/ui/demo/<组>Demos.kt` 里加一条 `Demo("id", "中文名", "English name", DemoGroup.组) { …Demo() }`，内容写成同文件里的 `private` 函数。
2. 中文页 `docs/components/<id>.md`。
3. 英文页 `docs/en/components/<id>.md`。

照 `button` 那一套写：`ControlDemos.kt`、`docs/components/button.md`、`docs/en/components/button.md`。

## 演示

- 只用公开接口，参数名和类型以源码为准，别凭印象写。包名看源码第一行。
- 里面的字一律 `tr("中文", "English")`，内容用普通生活里的例子（待办、照片、行程、账单），不提任何具体应用。
- 要能玩：至少有一处能点、能拖或会变。状态用 `remember`，不联网、不读文件。
- `full = false` 时外面已经限宽居中、能滚动，直接写 `DemoColumn { … }`。要占满整屏的（面板、底栏、页面、全屏背景、自己带滚动的列表）给 `full = true`，自己铺底色 `DzhzTheme.colors.page`，不要假设上面有顶栏。
- 图标用 `androidx.compose.material.icons` 的 `Icons.Default.*` / `Icons.AutoMirrored.*`，`implementation` 里有 extended。
- 不写讲改动历史或自言自语的注释。没用到的 import 不留。

## 说明页

- 开头三行：`title`、`group`（controls fields feedback lists overlay page glass board motion media）、`order`（组内第几，从 1 起）。
- 依次写：一级标题（中文名加代码里的名字）、一两句它是什么和什么时候用、`<Demo id="…" :height="…" />`、`## 用法`（能直接抄的最短例子）、一到三节真正需要讲的行为、`## 参数` 表。参数表只列用得上的，默认值照源码。
- 有相近控件时用一句话说清该选哪个，并链过去：中文 `/components/xxx`，英文 `/en/components/xxx`。
- 句子短、正式、讲事实。不写营销话，不写「我们」，不夸自己，不用表情符号，不讲开发经过，不提别家系统。英文自己写通顺，不逐字翻译。
- 高度按演示内容给：小控件 200–380，整屏的 560–640。
