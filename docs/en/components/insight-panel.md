---
title: Insight panel
group: lists
order: 9
---

# InsightPanel

A layout for content that is generated from a few conditions: a title and status at the top, conditions and input in the middle, results below. Waiting and regenerating are built in.

<Demo id="insight-panel" :height="640" />

## Usage

```kotlin
InsightPanel(
    title = "Weekend ideas",
    status = if (busy) "Working on it…" else "3 places found",
    busy = busy,
    onRefresh = { generate() },
    controls = {
        InsightComposer(question, { question = it }, placeholder = "For example: no driving", onSubmit = { generate() }, busy = busy)
    },
    content = if (result == null) null else ({
        InsightSummary(result.summary)
        InsightList(result.places) { ListRow(it.name, note = it.reason) }
    }),
)
```

It has no background or padding of its own, so it fits on a page or in a sheet.

## Three states

- No result yet: pass `null` as `content`. Only the header and conditions are shown.
- First run: `busy` is true and `content` is still `null`. A skeleton appears.
- Regenerating: `busy` is true and `content` is present. The old result fades and ignores touches until it is replaced.

While `busy`, the regenerate and primary buttons are hidden.

## Building blocks

| Name | Purpose |
| --- | --- |
| `InsightContextLine` | States the current conditions. With `filters`, it adds an Adjust button that expands them in place |
| `InsightChipFlow` | A wrapping group of filters |
| `InsightComposer` | Text field with a send button. `suggestions` offers examples while it is empty |
| `InsightToken` | A token for the composer's `leading` slot, such as a date |
| `InsightSummary` | A one-sentence summary |
| `InsightList` | The results; use [list rows](/en/components/grouped-list) inside |
| `InsightIconAction` | An icon action at the end of a row. Turns into a check mark when `done` |
| `InsightTip` / `InsightHint` | A reminder / a line of gray text |

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `title` | The title | required |
| `status` | A small line below the title | `""` |
| `busy` | Generating | `false` |
| `onRefresh` | Regenerate. `null` hides the button | `null` |
| `trailing` | Content at the end of the header | `null` |
| `controls` | Conditions and input | `null` |
| `primary` | The primary button below the result | `null` |
| `content` | The result, or `null` if there is none yet | required |
