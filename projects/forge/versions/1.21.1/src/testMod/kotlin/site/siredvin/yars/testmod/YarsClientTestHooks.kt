package site.siredvin.yars.testmod

import net.minecraft.client.Minecraft
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.tick.ServerTickEvent
import site.siredvin.yars.testmod.client.ClientTestHooks

object YarsClientTestHooks {
    fun register() {
        NeoForge.EVENT_BUS.addListener { event: ServerTickEvent.Pre -> ClientTestHooks.onServerTick(event.server) }
        NeoForge.EVENT_BUS.addListener { _: ClientTickEvent.Pre ->
            val client = Minecraft.getInstance()
            if (client.overlay == null) client.screen?.let(ClientTestHooks::onOpenScreen)
        }
    }
}
