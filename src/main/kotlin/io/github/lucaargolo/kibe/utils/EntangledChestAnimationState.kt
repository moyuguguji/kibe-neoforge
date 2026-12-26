package io.github.lucaargolo.kibe.utils

import net.minecraft.util.math.MathHelper

object EntangledChestAnimationState {

    const val MAX = 10

    private class AnimProgress(var prev: Float = 0f, var current: Float = 0f, var opening: Boolean = true)

    private val map = mutableMapOf<Pair<String, String>, AnimProgress>()

    fun clearAll() {
        map.clear()
    }

    fun state(pair: Pair<String, String>): Float {
        return map[pair]?.current ?: 0f
    }

    fun interpolatedState(pair: Pair<String, String>, tickDelta: Float): Float {
        val anim = map[pair] ?: return 0f
        return MathHelper.lerp(tickDelta, anim.prev, anim.current)
    }

    fun update(opened: Set<Pair<String, String>>) {
        map.forEach { (key, anim) ->
            anim.opening = opened.contains(key)
        }
        opened.forEach { code ->
            val existing = map[code]
            if (existing != null) {
                existing.opening = true
            } else {
                map[code] = AnimProgress(0f, 0f, true)
            }
        }
    }

    fun tick() {
        val iterator = map.iterator()
        while (iterator.hasNext()) {
            val anim = iterator.next().value
            anim.prev = anim.current
            if (anim.opening && anim.current < MAX) {
                anim.current = (anim.current + 1f).coerceAtMost(MAX.toFloat())
            } else if (!anim.opening) {
                if (anim.current > 0f) {
                    anim.current = (anim.current - 1f).coerceAtLeast(0f)
                } else {
                    iterator.remove()
                }
            }
        }
    }

}
