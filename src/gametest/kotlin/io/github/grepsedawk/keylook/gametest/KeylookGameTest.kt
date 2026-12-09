package io.github.grepsedawk.keylook.gametest

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.minecraft.client.KeyMapping
import net.minecraft.client.KeyboardHandler
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.client.input.KeyEvent

class KeylookGameTest : FabricClientGameTest {
    override fun runTest(context: ClientGameTestContext) {
        context.worldBuilder().create().use {
            context.runOnClient<RuntimeException> {
                it.options.keyAdvancements.setKey(InputConstants.UNKNOWN)
                KeyMapping.resetMapping()
                it.mouseHandler.grabMouse()
            }
            context.waitTicks(5)
            val input = context.input
            val h = key("h")
            val l = key("l")
            val j = key("j")
            val k = key("k")
            val u = key("u")

            fun look(yaw: Float, pitch: Float) {
                context.runOnClient<RuntimeException> {
                    it.player!!.yRot = yaw
                    it.player!!.xRot = pitch
                }
                context.waitTicks(2)
                check(context, rotation(context) == yaw to pitch) { "lookAt did not apply" }
            }

            look(100f, 0f)
            val started = System.nanoTime()
            input.holdKey(l)
            context.waitTicks(10)
            input.releaseKey(l)
            val expected = 193.0 * (System.nanoTime() - started) / 1e9
            context.waitTicks(2)
            val turned = rotation(context).first - 100f
            check(context, turned in expected * 0.5..expected * 1.5) { "holding L turned $turned, expected about $expected" }

            look(100f, 0f)
            input.holdKey(h)
            context.waitTicks(10)
            input.releaseKey(h)
            context.waitTicks(2)
            check(context, rotation(context).first < 99f) { "holding H did not turn left" }

            val ctrl = key("left.control")
            val alt = key("left.alt")
            val modControl = modifier("MOD_CONTROL")
            val modAlt = modifier("MOD_ALT")

            fun chord(modifierKey: InputConstants.Key, mask: Int, target: InputConstants.Key) {
                sendKey(context, modifierKey, InputConstants.PRESS, mask)
                sendKey(context, target, InputConstants.PRESS, mask)
                context.waitTicks(3)
                sendKey(context, target, InputConstants.RELEASE, mask)
                sendKey(context, modifierKey, InputConstants.RELEASE, 0)
                context.waitTicks(2)
            }

            look(100f, 0f)
            chord(ctrl, modControl, l)
            check(context, rotation(context).first == 180f) { "Ctrl+L did not snap to 180: ${rotation(context)}" }

            look(0f, 30f)
            chord(ctrl, modControl, k)
            check(context, rotation(context).second == -90f) { "Ctrl+K did not snap up: ${rotation(context)}" }

            look(0f, 30f)
            chord(ctrl, modControl, j)
            check(context, rotation(context).second == 90f) { "Ctrl+J did not snap down: ${rotation(context)}" }

            look(0f, 0f)
            sendKey(context, alt, InputConstants.PRESS, modAlt)
            sendKey(context, l, InputConstants.PRESS, modAlt)
            context.waitTicks(5)
            sendKey(context, l, InputConstants.REPEAT, 0)
            context.waitTicks(5)
            sendKey(context, l, InputConstants.RELEASE, modAlt)
            sendKey(context, alt, InputConstants.RELEASE, 0)
            context.waitTicks(2)
            check(context, rotation(context).first == 0f) { "Alt+L should be ignored: ${rotation(context)}" }

            rebindSnap(context, alt)
            look(100f, 0f)
            chord(alt, modAlt, l)
            check(context, rotation(context).first == 180f) { "Alt+L did not snap with snap rebound to Alt: ${rotation(context)}" }
            rebindSnap(context, ctrl)

            val capsLock = key("caps.lock")
            look(100f, 0f)
            chord(capsLock, modControl, l)
            check(context, rotation(context).first == 180f) { "Caps Lock as Control + L did not snap to 180: ${rotation(context)}" }

            look(100f, 0f)
            sendKey(context, l, InputConstants.PRESS, modControl)
            context.waitTicks(3)
            sendKey(context, l, InputConstants.RELEASE, modControl)
            context.waitTicks(2)
            check(context, rotation(context).first == 180f) { "L carrying only the Control bit did not snap: ${rotation(context)}" }
            sendKey(context, capsLock, InputConstants.RELEASE, 0)

            look(100f, 0f)
            sendKey(context, capsLock, InputConstants.PRESS, modControl)
            sendKey(context, l, InputConstants.PRESS, modControl)
            context.waitTicks(5)
            check(context, rotation(context).first == 180f) { "held L kept turning after a Caps Lock snap: ${rotation(context)}" }
            sendKey(context, capsLock, InputConstants.RELEASE, 0)
            context.waitTicks(5)
            check(context, rotation(context).first > 180f) { "releasing Caps Lock did not resume turning: ${rotation(context)}" }
            sendKey(context, l, InputConstants.RELEASE, 0)
            context.waitTicks(2)

            look(100f, 0f)
            sendKey(context, h, InputConstants.PRESS, 0)
            context.waitTicks(3)
            sendKey(context, capsLock, InputConstants.PRESS, modControl)
            context.waitTicks(2)
            val paused = rotation(context).first
            context.waitTicks(5)
            check(context, paused < 100f && paused != 0f && rotation(context).first == paused) {
                "Caps Lock after H should pause without snapping: $paused then ${rotation(context)}"
            }
            sendKey(context, capsLock, InputConstants.RELEASE, 0)
            context.waitTicks(5)
            check(context, rotation(context).first < paused) { "releasing Caps Lock after H did not resume turning: ${rotation(context)}" }
            sendKey(context, h, InputConstants.RELEASE, 0)
            context.waitTicks(2)

            look(100f, 0f)
            chord(key("right.control"), modControl, l)
            check(context, rotation(context).first == 180f) { "Right Ctrl+L did not snap to 180: ${rotation(context)}" }

            look(0f, -90f)
            context.waitTicks(30)
            input.pressKey(u)
            context.waitTicks(1)
            val strength = context.computeOnClient<Float, RuntimeException> { it.player!!.getAttackStrengthScale(0f) }
            check(context, strength < 0.5f) { "U did not attack: attack strength $strength" }

            look(0f, 0f)
            input.holdKey(l)
            context.waitTicks(2)
            context.setScreen { InventoryScreen(Minecraft.getInstance().player!!) }
            context.waitTicks(2)
            val frozen = rotation(context).first
            context.waitTicks(10)
            check(context, rotation(context).first == frozen) { "turning continued with a screen open" }
            context.setScreen { null }
            context.runOnClient<RuntimeException> { it.mouseHandler.grabMouse() }
            sendKey(context, l, InputConstants.REPEAT, 0)
            context.waitTicks(10)
            check(context, rotation(context).first == frozen) { "held L resumed after closing a screen without a new press" }
            input.releaseKey(l)
        }
    }

    // TestInput always sends modifiers = 0, so modified presses go straight to the private handler.
    private fun sendKey(context: ClientGameTestContext, key: InputConstants.Key, action: Int, modifiers: Int) {
        context.runOnClient<RuntimeException> { mc ->
            KeyboardHandler::class.java
                .getDeclaredMethod("keyPress", Long::class.javaPrimitiveType, Int::class.javaPrimitiveType, KeyEvent::class.java)
                .apply { isAccessible = true }
                .invoke(mc.keyboardHandler, mc.window.handle(), action, keyEvent(key.value, modifiers, action == InputConstants.REPEAT))
        }
    }

    // Read at runtime: MOD_* values differ between the GLFW and SDL versions, and Kotlin would inline them.
    private fun modifier(name: String): Int = InputConstants::class.java.getField(name).getInt(null)

    private fun rebindSnap(context: ClientGameTestContext, key: InputConstants.Key) {
        context.runOnClient<RuntimeException> { mc ->
            mc.options.keyMappings.single { it.name == "key.keylook.snap" }.setKey(key)
            KeyMapping.resetMapping()
        }
    }

    // KeyEvent gained a repeat flag in 26.4.
    private fun keyEvent(key: Int, modifiers: Int, repeat: Boolean): KeyEvent {
        val constructor = KeyEvent::class.java.constructors.single()
        val args = listOf<Any>(key, 0, modifiers, repeat).take(constructor.parameterCount)
        return constructor.newInstance(*args.toTypedArray()) as KeyEvent
    }

    private fun key(name: String): InputConstants.Key = InputConstants.getKey("key.keyboard.$name")

    private fun rotation(context: ClientGameTestContext): Pair<Float, Float> =
        context.computeOnClient<Pair<Float, Float>, RuntimeException> { it.player!!.yRot to it.player!!.xRot }

    private fun check(context: ClientGameTestContext, ok: Boolean, message: () -> String) {
        if (!ok) {
            context.takeScreenshot("keylook-failure")
            val state = context.computeOnClient<String, RuntimeException> {
                "grabbed=${it.mouseHandler.isMouseGrabbed} focused=${it.isWindowActive} paused=${it.isPaused}"
            }
            throw AssertionError("${message()} ($state)")
        }
    }
}
