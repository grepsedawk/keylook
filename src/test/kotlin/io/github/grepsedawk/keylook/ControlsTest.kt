package io.github.grepsedawk.keylook

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ControlsTest {
    private fun started(): Controls = Controls().apply {
        setActive(true)
        frame(0.0, 0.0, 0.0)
    }

    private fun assertNear(expected: Double, actual: Double) = assertEquals(expected, actual, 1e-9)

    private fun turnFor(input: Input, vararg with: Input): Turn {
        val c = started()
        with.forEach { c.press(it, 0.0) }
        c.press(input, 0.0)
        return c.frame(100.0, 0.0, 0.0)
    }

    private fun snap(yaw: Double, pitch: Double, vararg inputs: Input): Turn {
        val c = started()
        c.press(Input.SNAP, 0.0)
        inputs.forEach { c.press(it, 0.0) }
        return c.frame(10.0, yaw, pitch)
    }

    @Test
    fun `held keys turn at fixed rates`() {
        assertNear(19.3, turnFor(Input.LOOK_RIGHT).yaw)
        assertNear(-19.3, turnFor(Input.LOOK_LEFT).yaw)
        assertNear(15.1, turnFor(Input.LOOK_DOWN).pitch)
        assertNear(-15.1, turnFor(Input.LOOK_UP).pitch)
        assertNear(4.0, turnFor(Input.LOOK_DOWN, Input.PRECISE).pitch)
        assertNear(-4.0, turnFor(Input.LOOK_LEFT, Input.PRECISE).yaw)
    }

    @Test
    fun `precision toggled mid-hold integrates both rates`() {
        val c = started()
        c.press(Input.LOOK_RIGHT, 0.0)
        c.press(Input.PRECISE, 50.0)
        assertNear(9.65 + 2.0, c.frame(100.0, 0.0, 0.0).yaw)
        c.release(Input.PRECISE, 150.0)
        assertNear(2.0 + 9.65, c.frame(200.0, 0.0, 0.0).yaw)
    }

    @Test
    fun `turning is independent of frame rate`() {
        for (fps in listOf(30, 144)) {
            val c = started()
            c.press(Input.LOOK_RIGHT, 0.0)
            var yaw = 0.0
            for (i in 1..fps) yaw += c.frame(i * 1000.0 / fps, yaw, 0.0).yaw
            assertEquals(193.0, yaw, 1e-6)
        }
    }

    @Test
    fun `opposite keys cancel`() {
        val c = started()
        c.press(Input.LOOK_LEFT, 0.0)
        c.press(Input.LOOK_RIGHT, 0.0)
        c.press(Input.LOOK_UP, 0.0)
        c.press(Input.LOOK_DOWN, 0.0)
        assertEquals(Turn.NONE, c.frame(100.0, 0.0, 0.0))
    }

    @Test
    fun `a stall counts as at most 250 ms`() {
        val c = started()
        c.press(Input.LOOK_RIGHT, 0.0)
        assertNear(48.25, c.frame(1000.0, 0.0, 0.0).yaw)
    }

    @Test
    fun `smooth turning is capped per frame`() {
        val c = started()
        c.press(Input.LOOK_RIGHT, 0.0)
        c.press(Input.LOOK_DOWN, 0.0)
        for (t in listOf(250.0, 500.0, 750.0)) c.press(Input.LOOK_RIGHT, t)
        val turn = c.frame(1000.0, 0.0, 0.0)
        assertNear(180.0, turn.yaw)
        assertNear(45.0, turn.pitch)
    }

    @Test
    fun `pitch stops at the poles`() {
        val c = started()
        c.press(Input.LOOK_DOWN, 0.0)
        assertNear(5.0, c.frame(100.0, 0.0, 85.0).pitch)
        assertNear(0.0, c.frame(200.0, 0.0, 90.0).pitch)
        c.release(Input.LOOK_DOWN, 200.0)
        c.press(Input.LOOK_UP, 200.0)
        assertNear(-2.0, c.frame(300.0, 0.0, -88.0).pitch)
    }

    @Test
    fun `snap modifier with a new H or L press snaps one cardinal past the nearest`() {
        val c = started()
        c.press(Input.SNAP, 0.0)
        c.press(Input.LOOK_RIGHT, 0.0)
        val turn = c.frame(10.0, 100.0, 0.0)
        assertNear(80.0, turn.yaw)
        assertTrue(turn.yawSnapped)
        c.press(Input.LOOK_RIGHT, 20.0)
        assertEquals(Turn.NONE, c.frame(500.0, 180.0, 0.0))
    }

    @Test
    fun `snap modifier after H suppresses smooth yaw without snapping`() {
        val c = started()
        c.press(Input.LOOK_LEFT, 0.0)
        c.press(Input.SNAP, 50.0)
        val turn = c.frame(100.0, 0.0, 0.0)
        assertNear(-9.65, turn.yaw)
        assertFalse(turn.yawSnapped)
        assertEquals(Turn.NONE, c.frame(200.0, 0.0, 0.0))
        c.release(Input.SNAP, 200.0)
        assertNear(-19.3, c.frame(300.0, 0.0, 0.0).yaw)
    }

    @Test
    fun `the snap modifier bit snaps without a press of the bound key`() {
        val c = started()
        c.modifiers(snapHeld = true, now = 0.0)
        c.press(Input.LOOK_RIGHT, 0.0)
        val turn = c.frame(10.0, 100.0, 0.0)
        assertNear(80.0, turn.yaw)
        assertTrue(turn.yawSnapped)
        c.modifiers(snapHeld = true, now = 20.0)
        assertEquals(Turn.NONE, c.frame(500.0, 180.0, 0.0))
    }

    @Test
    fun `clearing the snap modifier bit releases it`() {
        val c = started()
        c.modifiers(snapHeld = true, now = 0.0)
        c.press(Input.LOOK_RIGHT, 0.0)
        c.frame(10.0, 100.0, 0.0)
        c.modifiers(snapHeld = false, now = 10.0)
        val turn = c.frame(110.0, 180.0, 0.0)
        assertNear(19.3, turn.yaw)
        assertFalse(turn.yawSnapped)
    }

    @Test
    fun `the snap modifier bit after H pauses smooth yaw without snapping`() {
        val c = started()
        c.press(Input.LOOK_LEFT, 0.0)
        c.modifiers(snapHeld = true, now = 50.0)
        val turn = c.frame(100.0, 0.0, 0.0)
        assertNear(-9.65, turn.yaw)
        assertFalse(turn.yawSnapped)
        assertEquals(Turn.NONE, c.frame(200.0, 0.0, 0.0))
        c.modifiers(snapHeld = false, now = 200.0)
        assertNear(-19.3, c.frame(300.0, 0.0, 0.0).yaw)
    }

    @Test
    fun `the bound key and the bit hold snap until both let go`() {
        val c = started()
        c.press(Input.LOOK_LEFT, 0.0)
        c.press(Input.SNAP, 0.0)
        c.modifiers(snapHeld = true, now = 0.0)
        c.release(Input.SNAP, 0.0)
        assertEquals(Turn.NONE, c.frame(100.0, 0.0, 0.0))
        c.modifiers(snapHeld = false, now = 100.0)
        assertNear(-19.3, c.frame(200.0, 0.0, 0.0).yaw)
    }

    @Test
    fun `precision does not scale snaps`() {
        assertNear(80.0, snap(100.0, 0.0, Input.PRECISE, Input.LOOK_RIGHT).yaw)
        assertNear(-120.0, snap(0.0, 30.0, Input.PRECISE, Input.LOOK_UP).pitch)
    }

    @Test
    fun `yaw snaps handle negatives, ties and wraparound`() {
        assertNear(-80.0, snap(-100.0, 0.0, Input.LOOK_LEFT).yaw)
        assertNear(100.0, snap(-100.0, 0.0, Input.LOOK_RIGHT).yaw)
        assertNear(135.0, snap(45.0, 0.0, Input.LOOK_RIGHT).yaw)
        assertNear(-45.0, snap(45.0, 0.0, Input.LOOK_LEFT).yaw)
        assertNear(135.0, snap(-45.0, 0.0, Input.LOOK_RIGHT).yaw)
        assertNear(-45.0, snap(-45.0, 0.0, Input.LOOK_LEFT).yaw)
        assertNear(100.0, snap(350.0, 0.0, Input.LOOK_RIGHT).yaw)
        assertNear(-80.0, snap(710.0, 0.0, Input.LOOK_LEFT).yaw)
    }

    @Test
    fun `left control is the default snap key`() {
        assertEquals("key.keyboard.left.control", Input.SNAP.defaultKey)
        assertTrue(Input.entries.none { it.defaultKey.contains("shift") })
    }

    @Test
    fun `snap modifier with J or K snaps between straight up, level and straight down`() {
        assertNear(-120.0, snap(0.0, 30.0, Input.LOOK_UP).pitch)
        assertNear(60.0, snap(0.0, 30.0, Input.LOOK_DOWN).pitch)
        assertNear(110.0, snap(0.0, -20.0, Input.LOOK_DOWN).pitch)
        assertNear(-90.0, snap(0.0, 0.0, Input.LOOK_UP).pitch)
        assertNear(0.0, snap(0.0, -90.0, Input.LOOK_UP).pitch)
        assertNear(0.0, snap(0.0, 90.0, Input.LOOK_DOWN).pitch)
        assertNear(45.0, snap(0.0, 45.0, Input.LOOK_DOWN).pitch)
        assertNear(-45.0, snap(0.0, 45.0, Input.LOOK_UP).pitch)
        assertNear(135.0, snap(0.0, -45.0, Input.LOOK_DOWN).pitch)
        assertNear(-45.0, snap(0.0, -45.0, Input.LOOK_UP).pitch)
        assertTrue(snap(0.0, 30.0, Input.LOOK_UP).pitchSnapped)
    }

    @Test
    fun `snap modifier after J suppresses smooth pitch without snapping`() {
        val c = started()
        c.press(Input.LOOK_DOWN, 0.0)
        c.press(Input.SNAP, 50.0)
        val turn = c.frame(100.0, 0.0, 0.0)
        assertNear(7.55, turn.pitch)
        assertFalse(turn.pitchSnapped)
        assertEquals(Turn.NONE, c.frame(200.0, 0.0, 0.0))
    }

    @Test
    fun `yaw and pitch snap together`() {
        val turn = snap(100.0, 30.0, Input.LOOK_RIGHT, Input.LOOK_DOWN)
        assertNear(80.0, turn.yaw)
        assertNear(60.0, turn.pitch)
        assertTrue(turn.yawSnapped && turn.pitchSnapped)
    }

    @Test
    fun `pitch snaps within one frame clamp in press order`() {
        val c = started()
        c.press(Input.SNAP, 0.0)
        c.press(Input.LOOK_DOWN, 1.0)
        c.release(Input.LOOK_DOWN, 2.0)
        c.press(Input.LOOK_UP, 3.0)
        val turn = c.frame(10.0, 0.0, 90.0)
        assertNear(-90.0, turn.pitch)
        assertTrue(turn.pitchSnapped)
    }

    @Test
    fun `opposite yaw snaps within one frame still land on a cardinal`() {
        val c = started()
        c.press(Input.SNAP, 0.0)
        c.press(Input.LOOK_RIGHT, 1.0)
        c.press(Input.LOOK_LEFT, 2.0)
        val turn = c.frame(10.0, 100.0, 0.0)
        assertNear(-10.0, turn.yaw)
        assertTrue(turn.yawSnapped)
    }

    @Test
    fun `blocked presses are ignored but releases still apply`() {
        val c = started()
        c.press(Input.LOOK_RIGHT, 0.0, modified = true)
        c.press(Input.ATTACK, 0.0, modified = true)
        assertEquals(Turn.NONE, c.frame(100.0, 0.0, 0.0))
        assertFalse(c.consumeClick(Action.ATTACK))
        c.press(Input.LOOK_RIGHT, 100.0)
        c.release(Input.LOOK_RIGHT, 150.0)
        assertNear(9.65, c.frame(200.0, 0.0, 0.0).yaw)
    }

    private val gate = ModifierGate(
        mapOf(CTRL to setOf("lctrl", "rctrl"), ALT to setOf("lalt", "ralt"), SUPER to setOf("lsuper", "rsuper")),
    )

    @Test
    fun `alt and super block presses whatever snap is bound to`() {
        assertTrue(gate.blocks("l", ALT, snapKey = "lctrl"))
        assertTrue(gate.blocks("l", SUPER, snapKey = "lctrl"))
        assertTrue(gate.blocks("l", CTRL or ALT, snapKey = "lctrl"))
        assertFalse(gate.blocks("l", SHIFT, snapKey = "lctrl"))
        assertFalse(gate.blocks("l", 0, snapKey = "lctrl"))
    }

    @Test
    fun `ctrl blocks presses only when snap is bound elsewhere`() {
        assertFalse(gate.blocks("l", CTRL, snapKey = "lctrl"))
        assertFalse(gate.blocks("l", CTRL, snapKey = "rctrl"))
        assertTrue(gate.blocks("l", CTRL, snapKey = "v"))
        assertTrue(gate.blocks("l", CTRL, snapKey = "lalt"))
    }

    @Test
    fun `a snap rebound to alt is not blocked by alt`() {
        assertFalse(gate.blocks("l", ALT, snapKey = "lalt"))
        assertTrue(gate.blocks("l", CTRL, snapKey = "lalt"))
    }

    @Test
    fun `a modifier key is not blocked by its own bit`() {
        assertFalse(gate.blocks("lctrl", CTRL, snapKey = "v"))
        assertFalse(gate.blocks("ralt", ALT, snapKey = "v"))
        assertFalse(gate.blocks("lctrl", CTRL or SHIFT, snapKey = "lctrl"))
    }

    @Test
    fun `a key carrying the snap key's bit is not blocked`() {
        assertFalse(gate.blocks("caps", CTRL, snapKey = "lctrl"))
        assertFalse(gate.blocks("caps", CTRL, snapKey = "rctrl"))
    }

    private val snapGroups = mapOf(
        CTRL to setOf("lctrl", "rctrl"), ALT to setOf("lalt", "ralt"),
        SUPER to setOf("lsuper", "rsuper"), SHIFT to setOf("lshift", "rshift"),
    )

    @Test
    fun `any key carrying the snap key's modifier bit holds snap`() {
        assertTrue(snapModifierHeld("caps", true, CTRL, snapKey = "lctrl", groups = snapGroups))
        assertTrue(snapModifierHeld("l", true, CTRL or SHIFT, snapKey = "lctrl", groups = snapGroups))
        assertTrue(snapModifierHeld("l", true, SHIFT, snapKey = "rshift", groups = snapGroups))
        assertFalse(snapModifierHeld("caps", false, 0, snapKey = "lctrl", groups = snapGroups))
        assertFalse(snapModifierHeld("l", true, ALT, snapKey = "lctrl", groups = snapGroups))
    }

    @Test
    fun `a snap group key's own event goes by its down state, not stale mods`() {
        assertTrue(snapModifierHeld("rctrl", true, 0, snapKey = "lctrl", groups = snapGroups))
        assertFalse(snapModifierHeld("rctrl", false, CTRL, snapKey = "lctrl", groups = snapGroups))
        assertFalse(snapModifierHeld("lctrl", false, CTRL, snapKey = "lctrl", groups = snapGroups))
    }

    @Test
    fun `a non-modifier snap key is never held by mods`() {
        assertFalse(snapModifierHeld("l", true, CTRL, snapKey = "v", groups = snapGroups))
        assertFalse(snapModifierHeld("lctrl", true, CTRL, snapKey = "v", groups = snapGroups))
    }

    @Test
    fun `a modifier key is still blocked by other held modifiers`() {
        assertTrue(gate.blocks("lctrl", CTRL or ALT, snapKey = "lctrl"))
        assertTrue(gate.blocks("lctrl", SUPER, snapKey = "lctrl"))
        assertTrue(gate.blocks("ralt", CTRL or ALT, snapKey = "v"))
    }

    @Test
    fun `a sub-tick tap is one click`() {
        val c = started()
        c.press(Input.ATTACK, 0.0)
        c.release(Input.ATTACK, 1.0)
        assertFalse(c.isDown(Action.ATTACK))
        assertTrue(c.consumeClick(Action.ATTACK))
        assertFalse(c.consumeClick(Action.ATTACK))
    }

    @Test
    fun `holding does not repeat clicks`() {
        val c = started()
        c.press(Input.USE, 0.0)
        c.press(Input.USE, 500.0)
        assertTrue(c.isDown(Action.USE))
        assertTrue(c.consumeClick(Action.USE))
        c.frame(1000.0, 0.0, 0.0)
        assertFalse(c.consumeClick(Action.USE))
        assertTrue(c.isDown(Action.USE))
        assertFalse(c.isDown(Action.ATTACK))
    }

    @Test
    fun `mouse and key share one action until both release`() {
        for (keyFirst in listOf(true, false)) {
            for (keyReleasedFirst in listOf(true, false)) {
                val c = started()
                if (keyFirst) c.press(Input.ATTACK, 0.0) else c.vanilla(Action.ATTACK, true, 0.0)
                if (keyFirst) c.vanilla(Action.ATTACK, true, 1.0) else c.press(Input.ATTACK, 1.0)
                if (keyReleasedFirst) c.release(Input.ATTACK, 2.0) else c.vanilla(Action.ATTACK, false, 2.0)
                assertTrue(c.isDown(Action.ATTACK))
                if (keyReleasedFirst) c.vanilla(Action.ATTACK, false, 3.0) else c.release(Input.ATTACK, 3.0)
                assertFalse(c.isDown(Action.ATTACK))
                assertTrue(c.consumeClick(Action.ATTACK))
                assertFalse(c.consumeClick(Action.ATTACK))
            }
        }
    }

    @Test
    fun `separate mouse and key presses each click`() {
        val c = started()
        c.vanilla(Action.USE, true, 0.0)
        c.vanilla(Action.USE, false, 1.0)
        c.press(Input.USE, 2.0)
        assertTrue(c.consumeClick(Action.USE))
        assertTrue(c.consumeClick(Action.USE))
        assertFalse(c.consumeClick(Action.USE))
    }

    @Test
    fun `leaving play drops held keys, clicks, snaps and elapsed time`() {
        val c = started()
        c.press(Input.LOOK_RIGHT, 0.0)
        c.press(Input.ATTACK, 0.0)
        c.press(Input.SNAP, 0.0)
        c.press(Input.LOOK_DOWN, 0.0)
        c.setActive(false)
        assertFalse(c.isDown(Action.ATTACK))
        assertFalse(c.consumeClick(Action.ATTACK))
        assertEquals(Turn.NONE, c.frame(100.0, 0.0, 0.0))
        c.press(Input.LOOK_RIGHT, 200.0)
        c.setActive(true)
        assertEquals(Turn.NONE, c.frame(5000.0, 0.0, 0.0))
        assertFalse(c.isDown(Action.ATTACK))
        assertFalse(c.consumeClick(Action.ATTACK))
        c.press(Input.LOOK_RIGHT, 5000.0)
        assertNear(19.3, c.frame(5100.0, 0.0, 0.0).yaw)
    }

    @Test
    fun `reset clears pending input while staying active`() {
        val c = started()
        c.press(Input.USE, 0.0)
        c.press(Input.SNAP, 0.0)
        c.press(Input.LOOK_LEFT, 0.0)
        c.reset()
        assertTrue(c.active)
        assertFalse(c.consumeClick(Action.USE))
        assertEquals(Turn.NONE, c.frame(100.0, 0.0, 0.0))
    }

    private companion object {
        const val SHIFT = 1
        const val CTRL = 2
        const val ALT = 4
        const val SUPER = 8
    }
}
