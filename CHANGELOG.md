# 更新日志

发版时，发布页的说明取自这里同名的一节。

## 0.1.0-alpha01

第一个公开版本，接口还会调整。

- 按钮、滑杆、输入框、列表、弹窗、菜单、图表、周表、卡片板和页面转场，安卓、iOS、鸿蒙、桌面和网页用同一份代码。
- 玻璃、光效和整套换肤，画不动的设备自动换成实底。
- `markdown` 单独引用，支持公式、代码高亮和边写边显示。
- 各平台的展示应用，可以直接安装试用。

还没有发布到 Maven，接入方法见[开始使用](https://xjtu-dzhz.github.io/compose-dzhz-ui/guide/getting-started)。

### 安装展示应用

| 文件 | 平台 | 说明 |
| --- | --- | --- |
| `android.apk` | 安卓 12 起 | 直接安装 |
| `windows.msi` | Windows 10 起，64 位 | 没有签名，系统提示时选「仍要运行」 |
| `macos-arm64.dmg` | Apple 芯片的 Mac | 没有签名，第一次打开要在「隐私与安全性」里允许 |
| `linux.deb` | Debian、Ubuntu，64 位 | `sudo apt install ./文件名` |
| `ios-unsigned.ipa` | iOS 16 起 | 编译较慢，比其他包晚一些上传；需要自己签名，没有在真机上验证过；是调试版，运行会慢一些 |
| `ohos-arm64-unsigned.hap` | HarmonyOS 5.0.5 起 | 需要自己签名，没有在设备上运行过 |
