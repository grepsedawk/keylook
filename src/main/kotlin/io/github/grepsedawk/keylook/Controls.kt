package io.github.grepsedawk.keylook

import java.util.EnumSet
import kotlin.math.floor

enum class Input(val id: String, val defaultKey: String) {
    LOOK_LEFT("look_left", "key.keyboard.h"),
    LOOK_DOWN("look_down", "key.keyboard.j"),
    LOOK_UP("look_up", "key.keyboard.k"),
    LOOK_RIGHT("look_right", "key.keyboard.l"),
    PRECISE("precise", "key.keyboard.c"),
    SNAP("snap", "key.keyboard.left.control"),
    ATTACK("attack", "key.keyboard.u"),
    USE("use", "key.keyboard.i"),
}

enum class Action(val extra: Input) {
    ATTACK(Input.ATTACK),
    USE(Input.USE),
}

class ModifierGate<K>(private val groups: Map<Int, Set<K>>) {
    fun blocks(key: K, modifiers: Int, snapKey: K): Boolean =
        groups.any { (bit, keys) -> modifiers and bit != 0 && snapKey !in keys && key !in keys }
}

// GLFW on X11 reports mods from before the event, so a key in the snap group goes by its own down state.
fun <K> snapModifierHeld(key: K, down: Boolean, modifiers: Int, snapKey: K, groups: Map<Int, Set<K>>): Boolean {
    val (bit, keys) = groups.entries.firstOrNull { snapKey in it.value } ?: return false
    return if (key in keys) down else modifiers and bit != 0
}

data class Turn(val yaw: Double, val pitch: Double, val yawSnapped: Boolean, val pitchSnapped: Boolean) {
    companion object {
        val NONE = Turn(0.0, 0.0, false, false)
    }
}

class Controls {
    private val held = EnumSet.noneOf(Input::class.java)
    private val vanillaHeld = EnumSet.noneOf(Action::class.java)
    private val clicks = IntArray(Action.entries.size)
    private var yaw = 0.0
    private var pitch = 0.0
    private val yawSnaps = mutableListOf<Int>()
    private val pitchSnaps = mutableListOf<Int>()
    private var last: Double? = null
    private var snapByModifier = false
    private val snapping get() = snapByModifier || Input.SNAP in held

    var active = false
        private set

    fun setActive(active: Boolean) {
        if (active == this.active) return
        this.active = active
        reset()
    }

    fun reset() {
        held.clear()
        vanillaHeld.clear()
        clicks.fill(0)
        yaw = 0.0
        pitch = 0.0
        yawSnaps.clear()
        pitchSnaps.clear()
        last = null
        snapByModifier = false
    }

    fun press(input: Input, now: Double, modified: Boolean = false) {
        if (!active) return
        advance(now)
        if (modified || input in held) return
        val action = Action.entries.firstOrNull { it.extra == input }
        val wasDown = action != null && isDown(action)
        held += input
        when (input) {
            Input.LOOK_LEFT -> if (snapping) yawSnaps += -1
            Input.LOOK_RIGHT -> if (snapping) yawSnaps += 1
            Input.LOOK_DOWN -> if (snapping) pitchSnaps += 1
            Input.LOOK_UP -> if (snapping) pitchSnaps += -1
            else -> if (action != null && !wasDown) clicks[action.ordinal]++
        }
    }

    fun modifiers(snapHeld: Boolean, now: Double) {
        if (!active) return
        advance(now)
        snapByModifier = snapHeld
    }

    fun release(input: Input, now: Double) {
        if (!active) return
        advance(now)
        held -= input
    }

    fun vanilla(action: Action, down: Boolean, now: Double) {
        if (!active) return
        advance(now)
        if (!down) {
            vanillaHeld -= action
            return
        }
        if (!isDown(action)) clicks[action.ordinal]++
        vanillaHeld += action
    }

    fun isDown(action: Action): Boolean = active && (action in vanillaHeld || action.extra in held)

    fun consumeClick(action: Action): Boolean {
        if (!active || clicks[action.ordinal] == 0) return false
        clicks[action.ordinal]--
        return true
    }

    fun frame(now: Double, currentYaw: Double, currentPitch: Double): Turn {
        advance(now)
        if (!active) return Turn.NONE
        val yawSnapped = yawSnaps.isNotEmpty()
        val pitchSnapped = pitchSnaps.isNotEmpty()
        val dYaw = if (yawSnapped) {
            (nearestStop(currentYaw) + yawSnaps.sum()) * 90.0 - currentYaw
        } else {
            yaw.coerceIn(-MAX_FRAME_YAW, MAX_FRAME_YAW)
        }
        val targetPitch = if (pitchSnapped) {
            pitchSnaps.fold(nearestStop(currentPitch)) { stop, step -> (stop + step).coerceIn(-1.0, 1.0) } * 90.0
        } else {
            (currentPitch + pitch.coerceIn(-MAX_FRAME_PITCH, MAX_FRAME_PITCH)).coerceIn(-90.0, 90.0)
        }
        yaw = 0.0
        pitch = 0.0
        yawSnaps.clear()
        pitchSnaps.clear()
        return Turn(dYaw, targetPitch - currentPitch, yawSnapped, pitchSnapped)
    }

    private fun advance(now: Double) {
        val previous = last
        last = now
        if (previous == null || snapping) return
        val seconds = (now - previous).coerceIn(0.0, MAX_STEP_MS) / 1000.0
        val precise = Input.PRECISE in held
        yaw += axis(Input.LOOK_RIGHT, Input.LOOK_LEFT) * (if (precise) PRECISE_RATE else YAW_RATE) * seconds
        pitch += axis(Input.LOOK_DOWN, Input.LOOK_UP) * (if (precise) PRECISE_RATE else PITCH_RATE) * seconds
    }

    private fun axis(positive: Input, negative: Input): Int =
        (if (positive in held) 1 else 0) - (if (negative in held) 1 else 0)

    private fun nearestStop(degrees: Double): Double = floor(degrees / 90.0 + 0.5)

    companion object {
        const val YAW_RATE = 193.0
        const val PITCH_RATE = 151.0
        const val PRECISE_RATE = 40.0
        const val MAX_STEP_MS = 250.0
        const val MAX_FRAME_YAW = 180.0
        const val MAX_FRAME_PITCH = 45.0
    }
}
