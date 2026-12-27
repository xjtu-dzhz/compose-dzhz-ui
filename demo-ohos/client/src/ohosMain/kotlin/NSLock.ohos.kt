package platform.Foundation

/** 公式库的苹果版只用它的 lock、unlock 护着字体缓存，这里换成同样用法的锁。 */
internal fun NSLock() = kotlinx.atomicfu.locks.reentrantLock()
