package io.github.dzhz.ui.nav

/**
 * 可选的内容版本原子交接闸门（关联 #97）。
 *
 * 按 `(routeKey, transitionEpoch, version)` 执行 compare-and-commit：
 * - 新版本异步延迟期间保留同一 `routeKey` 的上一份有效内容（不闪空）。
 * - 切卡（`routeKey` 不同）时严格隔离，绝不把上一张卡的内容露给新卡。
 * - 反向或新转场导致 `transitionEpoch` 变更，或版本号过期时，直接拒绝陈旧结果。
 */
internal class VersionedContentGate<T> {
    var activeRouteKey: String? = null
        private set
    var activeEpoch: Long = 0L
        private set
    var committedVersion: Long = -1L
        private set
    var currentValue: T? = null
        private set
    var acceptedCount: Int = 0
        private set
    var rejectedStaleCount: Int = 0
        private set

    fun bind(routeKey: String, transitionEpoch: Long) {
        if (activeRouteKey != routeKey) {
            // 不同卡片之间严格清空旧值，避免跨卡串内容。
            activeRouteKey = routeKey
            committedVersion = -1L
            currentValue = null
        }
        activeEpoch = transitionEpoch
    }

    /** 原子提交异步产出的内容；仅在路由、转场代次一致且版本严格更新时生效。 */
    fun tryCommit(routeKey: String, transitionEpoch: Long, version: Long, value: T): Boolean {
        if (routeKey != activeRouteKey || transitionEpoch != activeEpoch || version <= committedVersion) {
            rejectedStaleCount++
            return false
        }
        committedVersion = version
        currentValue = value
        acceptedCount++
        return true
    }

    fun clear() {
        activeRouteKey = null
        activeEpoch = 0L
        committedVersion = -1L
        currentValue = null
    }
}
