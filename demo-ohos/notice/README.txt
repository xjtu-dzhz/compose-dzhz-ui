鸿蒙安装包里随原生库带上的第三方组件

控件和演示本身的许可见 LICENSE 与 THIRD_PARTY_NOTICES.md，这里只补充鸿蒙构建多出来的部分。

Kotlin、kotlinx、Compose Multiplatform、AndroidX、Skiko 及 CPF-KMP-CMP 的鸿蒙移植：Apache-2.0
  JetBrains、The Android Open Source Project、CPF-KMP-CMP 及各项目贡献者
  https://gitcode.com/CPF-KMP-CMP
  Kotlin 的原始声明见 Kotlin.txt；libc++ 来自 LLVM，附加例外见 LLVM-exceptions.txt

Skia，见 Skia.txt。随它带的组件：
  FreeType（FreeType.txt）、HarfBuzz（HarfBuzz.txt）、ICU（ICU.txt）、Expat（Expat.txt）、
  libjpeg-turbo（libjpeg-turbo.txt）、libpng（libpng.txt）、libwebp（libwebp.txt）、Wuffs（Apache-2.0）
  Portions of this software are copyright © 2026 The FreeType Project (www.freetype.org). All rights reserved.
  This software is based in part on the work of the FreeType Team.
  This software is based in part on the work of the Independent JPEG Group.

由 CPF-KMP-CMP 发布的鸿蒙依赖，坐标见 demo-ohos/client/build.gradle.kts
  JetBrains Markdown、kotlinx-collections-immutable、Highlights（Apache-2.0）
  huarangmeng/latex 与 KaTeX 字体（MIT，见 LaTeX.txt 和 KaTeX.txt）
  Latin Modern Math 字体（见 GUST-FONT-LICENSE.txt 和 README-Latin-Modern-Math.txt）

由团队仓库提供的鸿蒙依赖，固定提交见 demo-ohos/tools/team-libs.py
  miuix 核心、导航、材质和圆角（Apache-2.0）
  https://github.com/xjtu-dzhz/miuix-ohos
  MaterialKolor（MIT，见 MaterialKolor.txt）与 Material Color Utilities（Apache-2.0）
  https://github.com/xjtu-dzhz/material-color-utilities-ohos

随展示应用直接编译的图标
  Compose Material Icons（Apache-2.0），哈希见 demo-ohos/sources.lock
