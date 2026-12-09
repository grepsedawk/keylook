package io.github.grepsedawk.keylook.demo

import com.google.gson.GsonBuilder
import com.mojang.blaze3d.platform.InputConstants
import io.github.grepsedawk.keylook.Keylook
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions
import net.minecraft.client.KeyMapping
import net.minecraft.client.KeyboardHandler
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.tutorial.TutorialSteps
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeText

data class Frame(val file: String, val keys: List<String>, val caption: String, val tick: Long = 0)

class KeylookDemo : FabricClientGameTest {
    private val keyNames = mapOf(
        "H" to "key.keyboard.h", "J" to "key.keyboard.j", "K" to "key.keyboard.k", "L" to "key.keyboard.l",
        "C" to "key.keyboard.c", "U" to "key.keyboard.u", "I" to "key.keyboard.i", "Ctrl" to "key.keyboard.left.control",
    )
    private val held = linkedSetOf<String>()
    private val frames = mutableListOf<Frame>()
    private lateinit var context: ClientGameTestContext
    private lateinit var out: Path

    @OptIn(kotlin.io.path.ExperimentalPathApi::class)
    override fun runTest(context: ClientGameTestContext) {
        this.context = context
        out = Path.of(System.getProperty("keylook.demo.frames"))
        out.deleteRecursively()
        out.createDirectories()

        context.input.resizeWindow(WIDTH, HEIGHT)
        context.worldBuilder().create().use { world ->
            buildScene(world.server::runCommand)
            context.runOnClient<RuntimeException> { mc ->
                mc.options.keyMappings.filter { it.name.startsWith("key.keylook.") }.forEach { it.setKey(it.defaultKey) }
                mc.options.keyAdvancements.setKey(InputConstants.UNKNOWN)
                KeyMapping.resetMapping()
                mc.options.hideGui = true
                mc.options.tutorialStep = TutorialSteps.NONE
                mc.tutorial.setStep(TutorialSteps.NONE)
                mc.mouseHandler.grabMouse()
                Keylook.clock = { (mc.level?.gameTime ?: 0L) * TICK_MS }
            }
            context.waitTicks(40)

            frames(12, "Keylook")
            hold("L", 20, "Turn")
            frames(4, "Turn")
            hold("H", 20, "Turn")
            frames(8, "Turn")

            down("C")
            hold("L", 30, "Precision")
            up("C")
            frames(8, "Precision")

            snap("L", "Snap to compass")
            frames(4, "Snap to compass")
            snap("L", "Snap to compass")
            frames(8, "Snap to compass")

            snap("K", "Snap up/down")
            frames(8, "Snap up/down")
            snap("J", "Snap up/down")
            frames(8, "Snap up/down")

            hold("U", 30, "Attack")
            frames(8, "Attack")

            snap("H", "Use")
            frames(4, "Use")
            hold("I", 3, "Use")
            frames(18, "Use")
        }
        Files.writeString(out.resolve("manifest.json"), GsonBuilder().setPrettyPrinting().create().toJson(frames))
    }

    private fun buildScene(run: (String) -> Unit) {
        listOf(
            "gamerule advance_time false",
            "gamerule advance_weather false",
            "gamerule spawn_mobs false",
            "gamerule spawn_monsters false",
            "gamerule block_drops false",
            "gamerule send_command_feedback false",
            "time set 6000",
            "weather clear",
            "gamemode survival @a",
            "kill @e[type=!player]",
            "fill -1 -60 8 1 -55 8 red_concrete",
            "fill -8 -60 -1 -8 -55 1 blue_concrete",
            "fill -1 -60 -8 1 -55 -8 yellow_concrete",
            "fill 8 -60 -1 8 -55 1 lime_concrete",
            "fill -2 -60 5 -2 -57 5 oak_log",
            "fill -3 -56 4 -1 -55 6 oak_leaves",
            "fill 5 -60 -5 5 -58 -5 bookshelf",
            "fill 2 -60 0 2 -59 0 dirt",
            "setblock 0 -60 -3 oak_door[facing=south,half=lower]",
            "setblock 0 -59 -3 oak_door[facing=south,half=upper]",
            "tp @a 0.5 -60 0.5 0 0",
        ).forEach(run)
    }

    private fun hold(key: String, ticks: Int, caption: String) {
        down(key)
        frames(ticks, caption)
        up(key)
    }

    private fun snap(key: String, caption: String) {
        down("Ctrl")
        frames(2, caption)
        hold(key, 8, caption)
        up("Ctrl")
    }

    private fun down(key: String) {
        held += key
        send(key, InputConstants.PRESS)
    }

    private fun up(key: String) {
        held -= key
        send(key, InputConstants.RELEASE)
    }

    private fun send(key: String, action: Int) {
        val modifiers = if ("Ctrl" in held) InputConstants.MOD_CONTROL else 0
        context.runOnClient<RuntimeException> { mc ->
            KeyboardHandler::class.java
                .getDeclaredMethod("keyPress", Long::class.javaPrimitiveType, Int::class.javaPrimitiveType, KeyEvent::class.java)
                .apply { isAccessible = true }
                .invoke(mc.keyboardHandler, mc.window.handle(), action, KeyEvent(InputConstants.getKey(keyNames.getValue(key)).value, 0, modifiers))
        }
    }

    private fun frames(count: Int, caption: String) {
        repeat(count) {
            context.runOnClient<RuntimeException> { it.toastManager.clear() }
            val name = "frame_%04d".format(frames.size)
            context.takeScreenshot(TestScreenshotOptions.of(name).withDestinationDir(out).disableCounterPrefix())
            val tick = context.computeOnClient<Long, RuntimeException> { it.level!!.gameTime }
            frames += Frame("$name.png", held.toList(), caption, tick)
        }
    }

    private companion object {
        const val WIDTH = 1280
        const val HEIGHT = 720
        const val TICK_MS = 50.0
    }
}
