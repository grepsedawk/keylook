package io.github.grepsedawk.keylook

import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import java.lang.reflect.Method
import net.minecraft.resources.Identifier

object Keylook {
    private val controls = Controls()

    // MOD_* are read at runtime: the values changed when 26.3 moved from GLFW to SDL, and Kotlin would inline them.
    private val modifierGate = ModifierGate(
        mapOf("MOD_CONTROL" to "control", "MOD_ALT" to "alt", "MOD_SUPER" to "win").entries.associate { (field, key) ->
            InputConstants::class.java.getField(field).getInt(null) to
                setOf(InputConstants.getKey("key.keyboard.left.$key"), InputConstants.getKey("key.keyboard.right.$key"))
        },
    )
    private val overlay = overlayAccessor()
    private lateinit var mappings: Map<Input, KeyMapping>

    fun register() {
        val category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("keylook", "controls"))
        mappings = Input.entries.associateWith {
            KeyMappingHelper.registerKeyMapping(
                KeyMapping("key.keylook.${it.id}", InputConstants.getKey(it.defaultKey).value, category),
            )
        }
    }

    fun sync(mc: Minecraft) = controls.setActive(
        mc.player != null && mc.level != null && mc.mouseHandler.isMouseGrabbed &&
            !mc.isPaused && mc.isWindowActive && overlay(mc) == null,
    )

    fun onKey(key: InputConstants.Key, down: Boolean, action: Int, modifiers: Int) {
        if (down && action != InputConstants.PRESS) return
        val mc = Minecraft.getInstance()
        sync(mc)
        val now = now()
        actionsOf(mc, key).forEach { controls.vanilla(it, down, now) }
        val modified = down && modifierGate.blocks(key, modifiers, KeyMappingHelper.getBoundKeyOf(mappings.getValue(Input.SNAP)))
        for ((input, mapping) in mappings) {
            if (KeyMappingHelper.getBoundKeyOf(mapping) != key) continue
            if (down) controls.press(input, now, modified) else controls.release(input, now)
        }
    }

    fun onFrame() {
        val mc = Minecraft.getInstance()
        sync(mc)
        val player = mc.player ?: return
        val yaw = player.yRot.toDouble()
        val pitch = player.xRot.toDouble()
        val turn = controls.frame(now(), yaw, pitch)
        if (turn == Turn.NONE) return
        player.turn(turn.yaw / MOUSE_SCALE, turn.pitch / MOUSE_SCALE)
        if (turn.yawSnapped) player.yRot = (yaw + turn.yaw).toFloat()
        if (turn.pitchSnapped) player.xRot = (pitch + turn.pitch).toFloat()
    }

    fun consumeClick(mapping: KeyMapping, original: Operation<Boolean>): Boolean {
        val action = actionOf(mapping) ?: return original.call(mapping)
        sync(Minecraft.getInstance())
        while (original.call(mapping)) Unit
        return controls.consumeClick(action)
    }

    fun isDown(mapping: KeyMapping, original: Operation<Boolean>): Boolean {
        val action = actionOf(mapping) ?: return original.call(mapping)
        sync(Minecraft.getInstance())
        return original.call(mapping) || controls.isDown(action)
    }

    private fun actionOf(mapping: KeyMapping): Action? {
        val options = Minecraft.getInstance().options
        return when {
            mapping === options.keyAttack -> Action.ATTACK
            mapping === options.keyUse -> Action.USE
            else -> null
        }
    }

    private fun actionsOf(mc: Minecraft, key: InputConstants.Key): List<Action> = listOfNotNull(
        Action.ATTACK.takeIf { KeyMappingHelper.getBoundKeyOf(mc.options.keyAttack) == key },
        Action.USE.takeIf { KeyMappingHelper.getBoundKeyOf(mc.options.keyUse) == key },
    )

    // Minecraft.getOverlay() moved to Gui.overlay() in 26.2; one jar has to find whichever exists.
    private fun overlayAccessor(): (Minecraft) -> Any? {
        val legacy: Method? = Minecraft::class.java.methods.firstOrNull { it.name == "getOverlay" && it.parameterCount == 0 }
        if (legacy != null) return { legacy.invoke(it) }
        val gui = Minecraft::class.java.getField("gui")
        val current = gui.type.getMethod("overlay")
        return { current.invoke(gui.get(it)) }
    }

    internal var clock: () -> Double = { System.nanoTime() / 1_000_000.0 }

    private fun now(): Double = clock()

    private const val MOUSE_SCALE = 0.15
}
