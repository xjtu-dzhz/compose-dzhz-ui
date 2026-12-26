---
title: 按住说话
group: fields
order: 9
---

# 按住说话 HoldKey

按住开始，松手结束；往上滑到够远，松手就取消。

<Demo id="hold-key" :height="360" finger />

## 用法

```kotlin
var cancel by remember { mutableStateOf(false) }

HoldKey(
    phase, onStart = { record() },
    onEnd = { if (cancel) discard() else send(); cancel = false },
    onArm = { cancel = it },
)
```

`onEnd` 在松手或被打断时叫一次。`phase` 由外面改：听的时候是 `Listening`，处理时是 `Working`。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `phase` | 到哪一步 | 必填 |
| `onStart` / `onEnd` | 按住、结束 | 必填 |
| `onArm` | 滑进、滑出取消区 | `{}` |
| `onTap` | 只点了一下 | `{}` |
| `icon` / `label` | 图标、读屏的名字 | 麦克风 |
