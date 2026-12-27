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

直接拿源码编进来的依赖，坐标和哈希见 demo-ohos/sources.lock：
  miuix 的导航、材质、圆角（Apache-2.0），MaterialKolor（MIT）与 Material Color Utilities（Apache-2.0），
  Compose Material Icons（Apache-2.0），kotlinx-collections-immutable（Apache-2.0），
  Highlights（Apache-2.0），huarangmeng/latex 与 KaTeX 字体（MIT）
  编译前改了几处：computedStateOf 换成 derivedStateOf，取色库的 Poko 换成 data class
