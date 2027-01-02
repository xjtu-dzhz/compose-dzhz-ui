---
title: 消息条
group: overlay
order: 7
---

# 消息条 BannerHost

做完一件事以后告诉一声。说完就算的从顶部出现，过一会儿自己走；还来得及做点什么的从底部出现，边上的线是剩下的时间。

<Demo id="banner" :height="560" />

## 用法

`BannerHost` 放在界面最上面一层，整个应用共用一份 `BannerState`。

```kotlin
val banner = remember { BannerState() }

Box {
    Page()
    BannerHost(banner)
}

banner.show("照片已同步", detail = "新增 24 张", icon = SoftIcons.Done.outline)
```

没有消息时不占触摸。底部面板和对话框打开时，消息仍显示在它们上面，前提是最外层有 `GlassWindow`。

## 失败

没办成的事用 `fail`，带红色图标，多停一会儿。

```kotlin
banner.fail("上传失败，请检查网络")
```

## 撤销

先把事情做完，再调 `undoable`，在回调里恢复。

```kotlin
remove(photo)
banner.undoable("已删除") { restore(photo) }
```

连着做几次、文字相同，会并成一条并显示数量，点撤销时从后往前全部恢复。胶囊边上的线表示还剩多少时间，一共 5 秒。没有点撤销就消失时不会另外通知。

## 倒计时

「再按一次退出」这类限时再做一次才算数的，用 `countdown`。它没有按钮，线走完就收起；窗口失去焦点时立刻消失，不留在退场的画面上。

```kotlin
banner.countdown("再按一次退出", millis = 2000)
```

## 停留和关掉

普通消息停留 2.2 到 5 秒，字越多越久，失败的再长一半。按住时停止计时，松手继续；顶部的往上甩掉，底部的往下甩掉。新消息直接换掉旧的，不排队。

需要用户回答的问题用[对话框](/components/round-dialog)，一直要看到的说明用[提示条](/components/notice-bar)。

## 参数

`BannerHost`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `state` | 消息从哪来 | 必填 |
| `bottomPadding` | 底部那条离屏幕底边多高，已包含系统导航条 | 导航条上方 20dp |

`BannerState`：

| 方法 | 说明 |
| --- | --- |
| `show(text, detail, icon)` | 普通消息；`detail` 和 `icon` 可以不给 |
| `fail(text, detail)` | 没办成的消息 |
| `undoable(done, action, onUndo)` | 可以撤销的消息；`done` 是做完了什么，`action` 是按钮上的字，默认「撤销」 |
| `countdown(text, millis)` | 限时的提示，没有按钮 |
