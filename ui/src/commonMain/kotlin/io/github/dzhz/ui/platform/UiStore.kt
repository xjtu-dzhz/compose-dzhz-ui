package io.github.dzhz.ui.platform

/** 库自己要记住的几个开关（触感、隐藏数字）存在哪。应用启动时接上自己的存储；没接就只记在内存里。 */
interface UiStore {
    fun getBoolean(key: String, default: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)

    companion object {
        /** 按名字打开一份存储。在用到任何控件之前设好。 */
        var open: (name: String) -> UiStore = { name -> memory.getOrPut(name) { MemoryStore() } }
        private val memory = HashMap<String, MemoryStore>()
    }
}

private class MemoryStore : UiStore {
    private val values = HashMap<String, Boolean>()
    override fun getBoolean(key: String, default: Boolean) = values[key] ?: default
    override fun putBoolean(key: String, value: Boolean) { values[key] = value }
}

internal fun keyValueStore(name: String): UiStore = UiStore.open(name)
