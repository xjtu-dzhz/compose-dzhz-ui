# 接下来

- 类名里的 `App` 前缀换掉，对外的接口收窄：`glass/live`、`glass/menu`、转场的内部零件改成 `internal`。
- 同一件事只留一套：下拉菜单、左滑、取色器、圆角曲线。
- `PillButton` 的四个样式开关换成一个枚举；面板、对话框的开关统一叫 `visible`、`onDismissRequest`、`onClosed`。
- 公共依赖换成有鸿蒙版本的：`miuix-nav`、`material-color-utilities`、`graphics-shapes`。
- 控件和演示里的 Material 图标换成自绘的 `SoftIcons`。
- iOS 在真机上走一遍。
- 发布到 Maven。
