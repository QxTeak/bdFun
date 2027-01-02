package com.aritxonly.bdfun.core.domain

/**
 * 同一窗口只允许一个刷新率所有者，避免两套 Compose 轮询轮流向窗口写入不同请求。
 *
 * - 全屏播放器持有租约期间，页面智能刷新率让位，不写窗口。
 * - 播放器退出时若页面智能刷新率仍在，不先写 0 让页面下一拍接管；否则两者会因协程调度顺序
 *   互相覆盖，静止页面可能一直停在 0。
 * - 没有其他所有者时，最后离开的人负责把请求清零，恢复系统默认。
 *
 * 纯 Kotlin 状态机，不依赖 Android；实际写 Window 的适配在 app 层。
 */
class WindowRefreshRateArbiter {
    private var requested = Float.NaN
    private val smartOwners = mutableSetOf<Any>()
    private val smartTargets = mutableMapOf<Any, Float>()
    private val players = linkedMapOf<Any, Float>()

    fun registerSmart(owner: Any) {
        smartOwners += owner
    }

    /** 返回需要写入的帧率；null 表示播放器正在独占或其余持有者的需求没有变化。 */
    fun unregisterSmart(owner: Any): Float? {
        if (!smartOwners.remove(owner)) return null
        smartTargets.remove(owner)
        if (players.isNotEmpty()) return null
        return update(smartTarget())
    }

    /**
     * 同一窗口可能有多个页面消费者（例如宽屏设置的左右栏）。任何一个消费者还在交互
     * （0 = 不限制帧率）时优先；否则取最高需求，避免闲置页面把正在播放的 60Hz 锁成 1Hz。
     */
    fun requestSmart(owner: Any, hz: Float): Float? {
        if (owner !in smartOwners) return null
        smartTargets[owner] = hz
        if (players.isNotEmpty()) return null
        return update(smartTarget())
    }

    /**
     * 播放器进入或保持全屏时取得租约；半屏时不会调用。
     * 页面切换时新旧播放器可能短暂重叠，此时由最新进入全屏的播放器接管，旧播放器之后的
     * 释放不会清掉新租约。
     */
    fun requestPlayer(owner: Any, hz: Float): Float? {
        // 更新已有项不改变插入顺序，旧播放器的延时降帧不能抢回窗口。
        players[owner] = hz
        if (players.keys.last() !== owner) return null
        return update(hz)
    }

    /**
     * 播放器退出全屏或销毁。返回需要写入的帧率；null 表示无人持有时的无事发生，
     * 或仍有智能刷新率负责下一拍接管。
     */
    fun releasePlayer(owner: Any): Float? {
        if (players.remove(owner) == null) return null
        players.values.lastOrNull()?.let { return update(it) }
        if (smartTargets.isNotEmpty()) return null
        return update(0f)
    }

    private fun smartTarget(): Float =
        if (smartTargets.values.any { it == 0f }) 0f else smartTargets.values.maxOrNull() ?: 0f

    private fun update(hz: Float): Float? {
        if (requested == hz) return null
        requested = hz
        return hz
    }
}
