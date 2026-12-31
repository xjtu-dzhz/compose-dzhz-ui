# 盒子自绘组件复用清单（#1）

以 `dzhz@a0df3df4` 对照 `compose-dzhz-ui@d379d90`。在盒子仓库执行下列命令命中 52 个 Kotlin 文件，含测试、平台位图操作及同名函数。以下按场景归类，行号均对应这两个版本。

```sh
git grep -lE 'Canvas\(|\.draw(Behind|WithCache|WithContent)\s*\{' a0df3df4 -- '*.kt'
```

## 值得抽取

除 #1 已列的座位平面图、校园地图和更新题记外，优先考虑以下两项。

| 场景 | 盒子中的依据 | 组件边界 |
| --- | --- | --- |
| 扫码取景框 | `MobileQrLoginScreen.kt:388` 和 `IosScan.kt:234` 都取短边的 62% 作为方框边长，绘制镂空遮罩，圆角为 20 dp | 已加入 `ScanFrame` 和 `scanFrameRect`，盒子两端待换用。相机、权限、识别和登录留在盒子。库里的 `ScanIcon` 只画图标。 |
| 条码与二维码矩阵 | `CodeMatrixView.kt:19` 计算留白和单元格坐标。`MatchScreen.kt:416` 已将其放入库的 `CodePlate` 插槽。支付页也有两处调用（`PaymentCodeScreen.kt:214,223`） | 库中已有 `CodeDots` 和 `CodePicture`，优先评估在 `CodePlate` 插槽中复用，核对行列顺序、模块值和留白。编码、支付数据和刷新策略由调用方提供。迁移前覆盖小尺寸、非方形矩阵和扫码回读。 |

## 已有控件

- 盒子已在 `LibraryScreen.kt:742` 使用 `SeatCell`，在 `PaymentCodeScreen.kt:205` 使用 `CodePlate`，在 `EmptyRoomCharts.kt:47` 使用 `MiniBars`，在 `BoardGameKit.kt:154` 通过别名 `DuelBar` 使用 `VersusBar`。保留这些调用。
- `SportsFitnessStandards.kt:40` 的权重条和 `MatchScreen.kt:1101` 的分数条可评估复用 `ProgressLine.kt:81`。前者需保留权重除以 20 的比例和读屏描述，后者需验证控件内部动画与页面入场动画的叠加效果。

## 留在盒子

- `GoScreen.kt:332`、`GomokuScreen.kt:390`、`XiangqiScreen.kt:389` 的棋盘与棋局规则及落点交互耦合。保留各游戏绘制和判定。
- `Jiaocai1AnnotationPage.kt:322` 的教材批注、`MealReportPoster.kt:171` 的海报导出、`DayPlan.kt:276` 的日程轴均随具体页面内容变化，暂保留在对应功能模块。
- `AndroidLocalPdfStore.kt:175`、`ShortcutIcon.kt:29` 属于平台位图处理。迁移通用绘制时另行核对双方 `THIRD_PARTY_NOTICES.md`，盒子图标中的「交小西」形象不在其 GPL-3.0 授权范围内。
