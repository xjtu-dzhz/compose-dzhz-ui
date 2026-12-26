package io.github.dzhz.ui.board

/** 入口过滤后再补位。按格计算，单列与双列共用，实际像素尺寸由看板随窗口宽度换算。 */
internal fun BoardLayout.fitVisibleGroups(): BoardLayout = copy(groups = groups.map { group ->
    if (group.tiles.isEmpty()) group else group.copy(tiles = fitTiles(group.tiles))
})

private fun fitTiles(tiles: List<BoardTile>): List<BoardTile> {
    // 自由摆放的坐标可以是小数，不能按整格重新解释。
    if (tiles.any { it != BoardGrid.clampToBoard(it, grid = true) }) return tiles
    val columns = BoardGrid.COLUMNS
    val fitted = BoardGrid.compactEmptyRows(tiles).toMutableList()
    val bottom = BoardGrid.contentBottom(fitted)
    fun full() = fitted.sumOf { it.area.toInt() } == columns * bottom.toInt()
    if (full()) return fitted

    // 先补同一行，再向下延伸。这样大卡旁边的窄卡可以同时补宽、补高，
    // 学业进度两侧的窄卡则只会长高，不会挤走已有卡片。
    for (horizontal in listOf(true, false)) {
        for (i in fitted.indices) {
            var tile = fitted[i]
            while (true) {
                val next = if (horizontal) tile.copy(w = tile.w + 1) else tile.copy(h = tile.h + 1)
                if (next.x + next.w > columns || next.y + next.h > bottom ||
                    next.h > BoardGrid.MAX_SPAN || !BoardGrid.isFree(next, fitted)
                ) break
                tile = next
            }
            fitted[i] = tile
        }
    }
    if (full()) return fitted

    // 左侧缺块或有不规则空洞时，按阅读顺序换行。保留每张卡的最小宽高，
    // 避免把显示二维码这类的大卡压成一格。
    val ordered = tiles.sortedWith(compareBy({ it.y }, { it.x }))
    val result = mutableListOf<BoardTile>()
    var y = 0f
    var start = 0
    while (start < ordered.size) {
        var end = start
        var remaining = columns
        while (end < ordered.size && ordered[end].w <= remaining) {
            remaining -= ordered[end++].w.toInt()
        }
        val row = ordered.subList(start, end)
        val height = row.maxOf { it.h }
        var x = 0f
        row.forEachIndexed { i, tile ->
            val extra = remaining / row.size + if (i < remaining % row.size) 1 else 0
            result += tile.copy(x = x, y = y, w = tile.w + extra, h = height)
            x += tile.w + extra
        }
        y += height
        start = end
    }
    return result
}
