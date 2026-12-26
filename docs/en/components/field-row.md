---
title: Field row
group: lists
order: 4
---

# FieldRow

One field: a label on the left and its value on the right, aligned across rows.

<Demo id="field-row" :height="420" />

## Usage

```kotlin
FieldRow("地点", place.name)
FieldRow("电话", phone, copy = { clipboard.set(it) })
FieldRow("地址", address, stacked = true, selectable = true)
```

With `copy`, a long press copies the value; on a computer, right-click. `selectable` lets people select part of it. If both are set, only `copy` applies. `masked` is shown first, and a tap reveals the full value.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `label` / `value` | Label and value | required |
| `stacked` | Label above the value | `false` |
| `copy` | How to copy | `null` |
| `selectable` | Text can be selected | `false` |
| `masked` | Masked form | `null` |
| `veil` | Which privacy group hides it; see [privacy veil](/en/components/privacy-veil) | `null` |
| `labelWidth` | Width of the label | five wide characters |
| `valueColor` | Colour of the value | ink |
