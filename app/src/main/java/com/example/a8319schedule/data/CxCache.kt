package com.example.a8319schedule.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 会话内内存缓存。
 *
 * 学习通接口大多需要实时性，但用户在几分钟内反复进出同一页面时
 * 没必要重复请求。这里给一个 4 分钟 TTL 的内存缓存：
 * - 只活在本进程内，App 被杀即失效
 * - 按 key 命中，过期后自动重新拉
 * - 同一 key 并发请求用 Mutex 串行，避免同时打多次网络
 */
object CxCache {

    /** 缓存有效期：4 分钟 */
    const val TTL_MS = 4 * 60 * 1000L

    private data class Entry(val at: Long, val value: Any)

    private val store = HashMap<String, Entry>()
    private val keyLocks = HashMap<String, Mutex>()
    private val storeLock = Mutex()

    /** 命中则直接返回，否则执行 loader 并写入 */
    suspend fun <T : Any> get(key: String, loader: suspend () -> T): T {
        peek<T>(key)?.let { return it }

        val lock = keyLocks.getOrPut(key) { Mutex() }
        return lock.withLock {
            // 双检：等锁期间可能已有别的协程填好了
            peek<T>(key)?.let { return@withLock it }

            val v = loader()
            // 空列表/空字符串当作拉取失败，不写缓存，避免一次失败堵住后续 4 分钟
            val cacheable = when (v) {
                is Collection<*> -> v.isNotEmpty()
                is String -> v.isNotBlank()
                else -> true
            }
            if (cacheable) {
                storeLock.withLock {
                    store[key] = Entry(System.currentTimeMillis(), v)
                    Unit
                }
            }
            v
        }
    }

    /** 只取缓存，不触发加载；过期即视为未命中 */
    fun <T : Any> peek(key: String): T? {
        val e = store[key] ?: return null
        if (System.currentTimeMillis() - e.at >= TTL_MS) {
            store.remove(key)
            return null
        }
        @Suppress("UNCHECKED_CAST")
        return e.value as T
    }

    fun invalidate(key: String) {
        store.remove(key)
        keyLocks.remove(key)
    }

    /** 清空（退出登录、切换账号时用） */
    fun clear() {
        store.clear()
        keyLocks.clear()
    }
}
