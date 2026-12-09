package io.github.grepsedawk.keylook.mixin

import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import com.mojang.blaze3d.platform.InputConstants
import com.llamalad7.mixinextras.sugar.Local
import io.github.grepsedawk.keylook.Keylook
import net.minecraft.client.KeyboardHandler
import net.minecraft.client.input.KeyEvent
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

@Mixin(KeyboardHandler::class)
abstract class KeyboardHandlerMixin {
    @WrapOperation(
        method = ["keyPress"],
        at = [At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;set(Lcom/mojang/blaze3d/platform/InputConstants\$Key;Z)V")],
    )
    private fun keylookSet(
        key: InputConstants.Key,
        down: Boolean,
        original: Operation<Void>,
        @Local(argsOnly = true) event: KeyEvent,
        @Local(argsOnly = true) action: Int,
    ) {
        Keylook.onKey(key, down, action, event.modifiers())
        original.call(key, down)
    }
}
