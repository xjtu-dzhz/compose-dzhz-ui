---
title: 隐私遮罩
group: motion
order: 7
---

# 隐私遮罩 PrivateContent

余额、证件号这类内容，先用飘动的颗粒盖住，点一下从手指处散开。离开这一页或切到别的应用时会重新遮住。

<Demo id="privacy-veil" :height="480" />

## 用法

```kotlin
val Amounts = PrivacyKind("amounts")

PrivateContent(Amounts, label = "余额") { Text("¥9,113.70") }
```

内容按类分，由应用决定分几类。每一类有一个开关，默认是关的，这时显示的就是原内容。在设置里给用户打开：

```kotlin
SwitchPreference(
    "隐藏金额",
    checked = PrivacyVeilPrefs.hides(Amounts),
    onCheckedChange = { PrivacyVeilPrefs.setHides(Amounts, it) },
)
```

开关存在哪由 `UiStore.open` 决定；没有接上存储时只记在内存里，下次启动会回到关闭。

应用绕过 `setHides` 直接改了存储时（导入备份、同步），再调一次 `PrivacyVeilPrefs.reload()`：各开关改用存储里的值，已经打开的页面随之遮住或显示。它不写存储。用户已经揭开的内容不会因此重新遮住，离开页面或窗口失去焦点时才会。

## 一起揭开

一页有很多数字时，用 `PrivacyGroup` 包起来，点其中一处全部揭开：

```kotlin
PrivacyGroup {
    for (bill in bills) PrivateContent(Amounts, bill.name) { Text(bill.amount) }
}
```

## 遮住时

原内容完全不绘制，截图里没有和它有关的像素。文字选不中，读屏念「余额，已隐藏」。`label` 要写清楚这是什么，不要写进具体的数字。

遮罩和原内容一样大，位数多少仍然看得出来。需要连长度也藏住时，给它一个固定宽度。

点按只揭开内容，不会触发外层那一行；长按照常交给外层。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `kind` | 属于哪一类，对应哪个开关 | 必填 |
| `label` | 读屏念的名字 | 必填 |
| `color` | 颗粒的颜色，传文字的颜色 | 正文色 |
| `soften` | 散开时内容由糊变清 | `true` |
