# 第三方来源

许可证全文在 `licenses/`，鸿蒙安装包附带的组件和字体声明见 [demo-ohos/notice](demo-ohos/notice/README.txt)。

| 来源 | 许可证 | 用在哪 |
| --- | --- | --- |
| [ItosEO/COUI-Kit](https://github.com/ItosEO/COUI-Kit) | MPL 2.0 | `ui/glass/live`、`ui/glass/menu` 两个目录：材质、投影、跟手形变、指尖光、菜单、切换条、滚轮、月历，均有修改 |
| [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) | Apache 2.0 | 鸿蒙使用 [miuix-ohos](https://github.com/xjtu-dzhz/miuix-ohos) 的导航、核心、材质和圆角模块。其他平台使用上游导航依赖。默认的蓝和深浅灰、到头回弹的曲线、页面骨架的排法、平滑圆角的曲线、滑杆参数和刘海屏的让位照它的源码改写。`SoftIcons` 里部分图标参考它的图标构图，线条重新画过 |
| [jordond/MaterialKolor](https://github.com/jordond/MaterialKolor) | MIT、Apache 2.0 | 从一个颜色推出整套配色的算法。鸿蒙使用 [material-color-utilities-ohos](https://github.com/xjtu-dzhz/material-color-utilities-ohos) 的配色核心库 |
| [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) | Apache 2.0（Copyright 2025 Kyant） | `ui/glass/base`（录背景层、跨平台着色器）取自它的 2.0.1 版并修改；玻璃底栏最初改自它的示例 |
| [NEORUAA/Glasmio](https://github.com/NEORUAA/Glasmio) | Apache 2.0 | 圆角面板的几何、连续圆角的曲线、左滑操作 |
| [feice11/mochi-compose](https://github.com/feice11/mochi-compose) | Apache 2.0（Copyright 2026 mochi-compose contributors） | 返回手势的缩放、底栏换页的曲线、内容由糊变清、顶部消息条的交互、图表选点手势、头图上滑的视差；数字滚轮、模糊转场、快滑时的运动模糊和隐藏敏感内容的颗粒是照它的源码改的 |
| [suqi8/coui](https://github.com/suqi8/coui) | Apache 2.0 | 按钮边缘和菜单的数值参考、卡片输入框的结构、字母索引的规则、单选圆点的尺寸与动效、浮动工具栏的弹簧 |
| [huarangmeng/latex](https://github.com/huarangmeng/latex) | MIT | `markdown` 模块的公式排版，作为依赖使用 |
| [岱宗盒子](https://github.com/JimmyWang0417/dzhz/tree/1afd96ed4b53eff11e0f60716a4e8f08c0a1f5ba) | 原为 GPL-3.0，经作者同意在本库以 MPL 2.0 提供 | 可选模块 `rive` 的平台播放器、输入和纹理管理改自 `feature/agent-rive` 和 `harmony`，不包含角色素材 |
| [rive-android](https://github.com/rive-app/rive-android)、[rive-wasm](https://github.com/rive-app/rive-wasm)、[rive-runtime](https://github.com/rive-app/rive-runtime)、[@ohos/rive](https://ohpm.openharmony.cn/#/cn/detail/@ohos%2Frive) | MIT，Copyright 2020–2024 Rive | 可选的 Android、网页、桌面 C++ 运行时和鸿蒙播放器，分发时请保留对应许可 |
| [muazkadan/Rive-CMP](https://github.com/muazkadan/Rive-CMP) | Apache 2.0，Muaz KADAN | 桌面端的 Rive-CMP JVM 绑定和当前架构的运行时 |
| [SnipMeDev/Highlights](https://github.com/SnipMeDev/Highlights) | Apache 2.0 | `markdown` 模块的代码高亮，作为依赖使用 |
| [CPF-KMP-CMP](https://gitcode.com/CPF-KMP-CMP) | Apache 2.0、MIT | 鸿蒙工程使用社区发布的 graphics-shapes、LaTeX 和 Highlights。公式字体的许可见鸿蒙组件声明 |
| [Noto Sans SC](https://fonts.google.com/noto/specimen/Noto+Sans+SC) | OFL 1.1 | 网页演示里的中文字体，只留用到的字 |
| [岱宗盒子](https://github.com/JimmyWang0417/dzhz/tree/a0df3df45f22fa528792af85e529660a853f343b) | 原为 GPL-3.0，经作者同意在本库以 MPL 2.0 提供 | 全览画布、路线图和题记参考了 `LibrarySeatPlan`、`CampusMapView`、`ChangelogEpigraph` 的交互和排版，见[自绘组件复用清单](DRAWING_AUDIT.md) |
| xjtu-dzhz/dzhz [#312](https://github.com/xjtu-dzhz/dzhz/pull/312)、[#342](https://github.com/xjtu-dzhz/dzhz/pull/342)、[#362](https://github.com/xjtu-dzhz/dzhz/pull/362)、[#381](https://github.com/xjtu-dzhz/dzhz/pull/381)，小心超人（Ckarefulon） | 原为 GPL-3.0，经作者同意在本库以 MPL 2.0 提供 | 卡片板 `board` 的前身：可以自由摆放、拖动时实时预览落点的首页卡片组，以及卡片上的液态玻璃；取色器「色相条加方块」的形式 |
| [xjtu-dzhz/dzhz#1318](https://github.com/xjtu-dzhz/dzhz/pull/1318)，guoqiang-sourse | 原为 GPL-3.0，经作者同意在本库以 MPL 2.0 提供 | 宽屏竖向玻璃导航 `GlassSideBar`、`SideDock` 避开折痕的规则 |
| [JimmyWang0417/dzhz](https://github.com/JimmyWang0417/dzhz/tree/feat/harmonyos) | 原为 GPL-3.0，经作者同意在本库以 MPL 2.0 提供 | 鸿蒙工程 `demo-ohos`：依赖的移植办法、外壳和打包脚本改自它的 `harmony` 目录 |
| [xjtu-dzhz/dzhz#1314](https://github.com/xjtu-dzhz/dzhz/pull/1314)，JimmyWang0417 | 原为 GPL-3.0，经作者同意在本库以 MPL 2.0 提供 | 玻璃卡片透出头图：问题的起因和像素测试 |

ColorOS、COUI 及相关名称归 OPPO 所有，HyperOS 归小米所有。本项目与它们没有隶属或合作关系。
