package io.github.grepsedawk.keylook.mixin

import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import io.github.grepsedawk.keylook.Keylook
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

@Mixin(Minecraft::class)
abstract class MinecraftMixin {
    @WrapOperation(
        method = ["handleKeybinds"],
        at = [At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;consumeClick()Z")],
    )
    private fun keylookConsumeClick(mapping: KeyMapping, original: Operation<Boolean>): Boolean =
        Keylook.consumeClick(mapping, original)

    @WrapOperation(
        method = ["handleKeybinds"],
        at = [At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDown()Z")],
    )
    private fun keylookIsDown(mapping: KeyMapping, original: Operation<Boolean>): Boolean =
        Keylook.isDown(mapping, original)
}
