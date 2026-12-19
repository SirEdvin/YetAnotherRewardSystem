package site.siredvin.yars.integrations.kubejs

import dev.latvian.mods.kubejs.event.EventGroupRegistry
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin
import dev.latvian.mods.kubejs.registry.BuilderTypeRegistry
import dev.latvian.mods.kubejs.script.ScriptManager
import dev.latvian.mods.kubejs.script.ScriptType
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation

class YarsKubeJSPlugin : KubeJSPlugin {
    override fun registerBuilderTypes(registry: BuilderTypeRegistry) {
        registry.of(Registries.BLOCK) {
            it.add(ResourceLocation.fromNamespaceAndPath("yars", "reward_shop"), RewardShopBlockBuilder::class.java, ::RewardShopBlockBuilder)
            it.add(ResourceLocation.fromNamespaceAndPath("yars", "automatic_reward_box"), AutomaticRewardBoxBlockBuilder::class.java, ::AutomaticRewardBoxBlockBuilder)
        }
    }

    override fun registerEvents(registry: EventGroupRegistry) = registry.register(RewardShopKubeJSEvents.group)

    override fun afterScriptsLoaded(manager: ScriptManager) {
        if (manager.scriptType == ScriptType.SERVER) RewardShopKubeJSEvents.postTrades()
    }
}
