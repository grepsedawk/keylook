package io.github.grepsedawk.keylook

import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents

object KeylookClient : ClientModInitializer {
    override fun onInitializeClient() {
        Keylook.register()
        ClientTickEvents.END_CLIENT_TICK.register(Keylook::sync)
    }
}
