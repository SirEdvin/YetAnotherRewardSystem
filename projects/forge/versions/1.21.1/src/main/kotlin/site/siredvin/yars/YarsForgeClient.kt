package site.siredvin.yars

import net.minecraft.client.resources.model.ModelResourceLocation
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.ModelEvent
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent
import site.siredvin.yars.client.AutomaticRewardBoxScreen

@EventBusSubscriber(modid = YarsCore.MOD_ID, value = [Dist.CLIENT])
object YarsForgeClient {
    @SubscribeEvent
    fun registerScreens(event: RegisterMenuScreensEvent) {
        YarsClientCore.onInit()
        event.register(YarsForge.automaticRewardBoxMenu.get(), ::AutomaticRewardBoxScreen)
    }

    @SubscribeEvent
    fun registerModels(event: ModelEvent.RegisterAdditional) {
        YarsClientCore.registerExtraModels { event.register(ModelResourceLocation.standalone(it)) }
    }
}
