---
title: Slot picker
group: controls
order: 13
---

# SlotPicker

Time slots, courts or seats, many at once. A selected slot writes a tick and makes room for it. Taken slots are crossed out and cannot be tapped.

<Demo id="slot-picker" :height="340" />

## Usage

```kotlin
SlotPicker(
    labels = slots.map { it.label },
    isSelected = { slots[it] in picked },
    onClick = { toggle(slots[it]) },
    isTaken = { slots[it].full },
)
```

Each slot is as wide as its text and wraps when the row is full. Screen readers announce taken slots.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `labels` | Text of each slot | required |
| `isSelected` | Whether it is selected | required |
| `onClick` | Called with the slot index | required |
| `isTaken` | Whether it is taken | required |
