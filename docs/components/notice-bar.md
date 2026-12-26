---
title: 提示条
group: feedback
order: 7
---

# 提示条 NoticeBar

页面里一直摆着的一句说明。

<Demo id="notice-bar" :height="420" />

## 用法

```kotlin
NoticeBar("没有网络，显示的是昨天的内容", tone = NoticeTone.Warning) {
    TextLink("重试", ::reload)
}
```

颜色和图标跟着 `tone` 走：`Plain`、`Info`、`Success`、`Warning`、`Danger`。换一句话时由糊变清。

说完就走的用[消息条](/components/banner)。看过关掉就不再出现的说明，给 `onClose`；整条能点的给 `onClick`。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 说明 | 必填 |
| `tone` | 语气 | `NoticeTone.Plain` |
| `trailing` | 右边的动作 | `null` |
