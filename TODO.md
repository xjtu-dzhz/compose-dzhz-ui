# 接下来

- 类名里的 `App` 前缀换掉，对外的接口收窄：`glass/live`、`glass/menu`、转场的内部零件改成 `internal`。
- 同一件事只留一套：下拉菜单、左滑、取色器、圆角曲线。
- `PillButton` 的四个样式开关换成一个枚举；面板、对话框的开关统一叫 `visible`、`onDismissRequest`、`onClosed`。
- `miuix-nav` 和 `material-color-utilities` 发布兼容的鸿蒙产物后，替换 `ui/ohos` 里的源码编译步骤。
- 控件和演示里的 Material 图标换成自绘的 `SoftIcons`。
- iOS 和鸿蒙在真机上走一遍。鸿蒙重点检查触感开关、深色头图返回后的状态栏图标、常亮页面进出后台。
- 发布到 Maven。
