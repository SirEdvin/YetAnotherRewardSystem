package site.siredvin.yars

import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.world.flag.FeatureFlags
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.inventory.MerchantMenu
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.CreativeModeTabs
import net.minecraft.world.item.Item
import net.minecraft.world.level.block.entity.BlockEntityType
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.fml.common.Mod
import net.neoforged.fml.config.ModConfig
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent
import net.neoforged.neoforge.event.server.ServerStoppedEvent
import net.neoforged.neoforge.registries.DeferredRegister
import site.siredvin.broccolium.ForgeBroccolium
import site.siredvin.yars.common.block.AutomaticRewardBoxBlock
import site.siredvin.yars.common.block.AutomaticRewardBoxBlockEntity
import site.siredvin.yars.common.block.AutomaticRewardBoxMenu
import site.siredvin.yars.common.block.AutomaticRewardBoxMenus
import site.siredvin.yars.common.block.DebugShops
import site.siredvin.yars.common.configuration.ConfigHolder
import site.siredvin.yars.common.rewardshop.RewardShopTrades
import site.siredvin.yars.forge.AutomaticRewardBoxHandler
import site.siredvin.yars.forge.ForgeModRecipeIngredients
import site.siredvin.yars.forge.YarsForgePlatform
import java.util.function.Supplier

@Mod(YarsCore.MOD_ID)
class YarsForge(bus: IEventBus, container: ModContainer) {
    companion object {
        val blocksRegistry = DeferredRegister.create(Registries.BLOCK, YarsCore.MOD_ID)
        val itemsRegistry = DeferredRegister.create(Registries.ITEM, YarsCore.MOD_ID)
        val creativeTabRegistry = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, YarsCore.MOD_ID)
        val menusRegistry = DeferredRegister.create(Registries.MENU, YarsCore.MOD_ID)
        val blockEntitiesRegistry = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, YarsCore.MOD_ID)
        val debugManual = blocksRegistry.register(DebugShops.MANUAL_ID.path, Supplier(DebugShops::manual))
        val debugAutomatic = blocksRegistry.register(DebugShops.AUTOMATIC_ID.path, Supplier { DebugShops.automatic { debugAutomaticType.get() } })
        val debugAutomaticType: Supplier<BlockEntityType<AutomaticRewardBoxBlockEntity>> = blockEntitiesRegistry.register(
            DebugShops.AUTOMATIC_ID.path,
            Supplier {
                BlockEntityType.Builder.of({ pos, state -> AutomaticRewardBoxBlockEntity(debugAutomaticType.get(), pos, state, DebugShops.AUTOMATIC_ID) }, debugAutomatic.get()).build(com.mojang.datafixers.DSL.remainderType())
            },
        )
        val debugManualItem = itemsRegistry.register(DebugShops.MANUAL_ID.path, Supplier { BlockItem(debugManual.get(), Item.Properties()) })
        val debugAutomaticItem = itemsRegistry.register(DebugShops.AUTOMATIC_ID.path, Supplier { BlockItem(debugAutomatic.get(), Item.Properties()) })
        val automaticRewardBoxMenu = menusRegistry.register("automatic_reward_box", Supplier { MenuType<MerchantMenu>({ id, inventory -> AutomaticRewardBoxMenu(id, inventory) }, FeatureFlags.DEFAULT_FLAGS) })
    }

    init {
        ForgeBroccolium.sayHi()
        container.registerConfig(ModConfig.Type.COMMON, ConfigHolder.commonSpec, "${YarsCore.MOD_ID}.toml")
        YarsCore.configure(YarsForgePlatform, ForgeModRecipeIngredients)
        NeoForge.EVENT_BUS.addListener { _: ServerStoppedEvent -> RewardShopTrades.replace(emptyMap(), emptyMap()) }
        bus.addListener { _: FMLCommonSetupEvent -> AutomaticRewardBoxMenus.type = automaticRewardBoxMenu.get() }
        bus.addListener { event: BuildCreativeModeTabContentsEvent ->
            if (event.tabKey == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                event.accept(debugManualItem.get())
                event.accept(debugAutomaticItem.get())
            }
        }
        bus.addListener { event: RegisterCapabilitiesEvent ->
            // Include scripted boxes, not just the built-in type.
            for (block in BuiltInRegistries.BLOCK) {
                if (block is AutomaticRewardBoxBlock) {
                    event.registerBlock(Capabilities.ItemHandler.BLOCK, { _, _, _, entity, _ ->
                        (entity as? AutomaticRewardBoxBlockEntity)?.let(::AutomaticRewardBoxHandler)
                    }, block)
                }
            }
        }
        blocksRegistry.register(bus)
        itemsRegistry.register(bus)
        creativeTabRegistry.register(bus)
        menusRegistry.register(bus)
        blockEntitiesRegistry.register(bus)
    }
}
