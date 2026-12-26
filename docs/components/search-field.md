---
title: 搜索框
group: fields
order: 3
---

# 搜索框 SearchField

页面里的一条胶囊搜索框，点进去时轻轻浮起。放在列表上方，边输入边筛选。

<Demo id="search-field" :height="400" />

## 用法

```kotlin
var query by remember { mutableStateOf("") }

SearchField(query, { query = it }, label = "搜索行程")
```

宽度占满，高 48dp。有内容时右侧出现清除按钮，清除后仍留在输入状态。

## 按下键盘上的搜索

`onSearch` 在按下键盘的搜索键时调用，键盘会先收起。边输入边筛选的页面不需要它，要发请求的页面用它。

```kotlin
SearchField(query, { query = it }, onSearch = { search(it) })
```

## 相近的控件

- 顶栏位置不够，平时只想放一颗圆钮时，用 [SearchMorph](/components/search-morph)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `query` / `onQueryChange` | 内容和修改 | 必填 |
| `modifier` | 修饰 | `Modifier` |
| `label` | 没有内容时的提示，读屏也念它 | 跟随 `LocalUiWords` |
| `onSearch` | 按下键盘的搜索键 | 不做事 |
