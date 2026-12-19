package site.siredvin.yars.testmod

import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.common.Mod
import net.neoforged.fml.loading.FMLEnvironment
import net.neoforged.neoforge.registries.DeferredRegister
import site.siredvin.testiarium.Testiarium
import site.siredvin.yars.common.block.AutomaticRewardBoxBlock
import site.siredvin.yars.common.block.AutomaticRewardBoxBlockEntity
import site.siredvin.yars.common.block.RewardShopBlock
import java.util.function.Supplier

@Mod("yars_testmod")
class YarsTestMod(bus: IEventBus) {
    init {
        val blocks = DeferredRegister.create(Registries.BLOCK, "yars_test")
        val blockEntities = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "yars_test")
        for (path in listOf("reward_shop", "fletching_rewards", "cartographer_rewards")) {
            blocks.register(path, Supplier { RewardShopBlock(BlockBehaviour.Properties.of().strength(2.5f), ResourceLocation.fromNamespaceAndPath("yars_test", path)) })
        }
        val id = ResourceLocation.fromNamespaceAndPath("yars_test", "automatic_reward_box")
        lateinit var type: BlockEntityType<*>
        val block = blocks.register(id.path, Supplier { AutomaticRewardBoxBlock(BlockBehaviour.Properties.of().strength(2.5f), id) { type } })
        blockEntities.register(
            id.path,
            Supplier {
                BlockEntityType.Builder.of({ pos, state -> AutomaticRewardBoxBlockEntity(type, pos, state, id) }, block.get()).build(com.mojang.datafixers.DSL.remainderType()).also { type = it }
            },
        )
        blocks.register(bus)
        blockEntities.register(bus)
        if (FMLEnvironment.dist == Dist.CLIENT) {
            Testiarium.register(ForgeAutomaticRewardBoxCapabilityTests::class.java)
            YarsTests.register()
            YarsClientTestHooks.register()
        }
    }
}
