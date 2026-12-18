package site.siredvin.yars.testmod.client

import net.minecraft.client.CloudStatus
import net.minecraft.client.Minecraft
import net.minecraft.client.ParticleStatus
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.client.tutorial.TutorialSteps
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.gametest.framework.GameTestInfo
import net.minecraft.gametest.framework.GameTestListener
import net.minecraft.gametest.framework.GameTestRegistry
import net.minecraft.gametest.framework.GameTestRunner
import net.minecraft.gametest.framework.GameTestTicker
import net.minecraft.gametest.framework.GlobalTestReporter
import net.minecraft.gametest.framework.MultipleTestTracker
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundSource
import net.minecraft.world.Difficulty
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.GameRules
import net.minecraft.world.level.GameType
import net.minecraft.world.level.LevelSettings
import net.minecraft.world.level.WorldDataConfiguration
import net.minecraft.world.level.block.Rotation
import net.minecraft.world.level.levelgen.WorldOptions
import net.minecraft.world.level.levelgen.presets.WorldPresets
import org.slf4j.LoggerFactory
import site.siredvin.testiarium.api.Timeouts
import site.siredvin.yars.common.block.AutomaticRewardBoxBlockEntity
import site.siredvin.yars.common.block.DebugShops
import site.siredvin.yars.common.rewardshop.DebugShopTrades
import site.siredvin.yars.common.rewardshop.RewardShopTradeHistory
import site.siredvin.yars.common.rewardshop.RewardShopTrades
import java.util.UUID
import kotlin.system.exitProcess

object ClientTestHooks {
    private const val LEVEL_NAME = "testiarium-client"
    private const val STARTUP_DELAY = 5 * Timeouts.SECOND
    private val log = LoggerFactory.getLogger(ClientTestHooks::class.java)
    private val enabled = System.getProperty("testiarium.client") != null
    private var loadedWorld = false
    private var tracker: MultipleTestTracker? = null
    private var startupDelay = STARTUP_DELAY
    private var finished = false
    private var reopenedFrom: MinecraftServer? = null
    private val savedTrade = ResourceLocation("yars_test", "previous_world_only")
    private val offlineOwner = UUID.randomUUID()

    // Testiarium clears the GameTest structures on every server start, including reopen.
    private val savedPos = BlockPos(-32, -60, -32)

    @JvmStatic
    fun onOpenScreen(screen: Screen): Boolean {
        if (!enabled || loadedWorld || screen !is TitleScreen && screen !is AccessibilityOnboardingScreen) return false
        loadedWorld = true
        val minecraft = Minecraft.getInstance()
        minecraft.options.autoJump().set(false)
        minecraft.options.cloudStatus().set(CloudStatus.OFF)
        minecraft.options.particles().set(ParticleStatus.MINIMAL)
        minecraft.options.tutorialStep = TutorialSteps.NONE
        minecraft.options.pauseOnLostFocus = false
        minecraft.options.renderDistance().set(6)
        minecraft.options.gamma().set(1.0)
        minecraft.options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(0.0)
        minecraft.options.getSoundSourceOptionInstance(SoundSource.AMBIENT).set(0.0)
        if (minecraft.levelSource.levelExists(LEVEL_NAME)) {
            reopen(minecraft, screen)
        } else {
            val rules = GameRules().apply {
                getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null)
                getRule(GameRules.RULE_DAYLIGHT).set(false, null)
                getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null)
            }
            minecraft.createWorldOpenFlows().createFreshLevel(
                LEVEL_NAME,
                LevelSettings("YARS Client Tests", GameType.CREATIVE, false, Difficulty.EASY, true, rules, WorldDataConfiguration.DEFAULT),
                WorldOptions(0L, false, false),
                { it.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions() },
                //? if >=1.21 {
                /*screen,
                *///?}
            )
        }
        return true
    }

    private fun reopen(minecraft: Minecraft, screen: Screen) {
        //? if >=1.21 {
        /*minecraft.createWorldOpenFlows().openWorld(LEVEL_NAME) { minecraft.setScreen(screen) }
        *///?} else {
        minecraft.createWorldOpenFlows().loadLevel(screen, LEVEL_NAME)
        //?}
    }

    @JvmStatic
    fun onServerTick(server: MinecraftServer) {
        if (!enabled) return
        if (reopenedFrom != null && server !== reopenedFrom && server.overworld().players().isNotEmpty()) {
            if (startupDelay-- > 0) return
            val level = server.overworld()
            val box = level.getBlockEntity(savedPos) as? AutomaticRewardBoxBlockEntity
            val restored = box != null &&
                box.ownerPlayerUUID == offlineOwner &&
                box.selectedTradeId == savedTrade &&
                box.currentTrade() == null &&
                box.getItem(0).isEmpty &&
                ItemStack.matches(box.getItem(1), DebugShopTrades.token().copyWithCount(3)) &&
                ItemStack.matches(box.getItem(2), ItemStack(Items.DIAMOND)) &&
                RewardShopTradeHistory.get(level).completed(offlineOwner, savedTrade) == 1
            log.info("YARS_SAVED_BOX_AND_HISTORY {}", if (restored) "PASS" else "FAIL")
            val valid = restored &&
                RewardShopTrades.all(DebugShops.MANUAL_ID).size == 9 &&
                RewardShopTrades.all(DebugShops.AUTOMATIC_ID).size == 9 &&
                RewardShopTrades.find(savedTrade) == null
            log.info("YARS_SECOND_INTEGRATED_WORLD {}", if (valid) "PASS" else "FAIL")
            reopenedFrom = null
            Minecraft.getInstance().execute {
                Minecraft.getInstance().level?.disconnect()
                Minecraft.getInstance().clearLevel()
                Minecraft.getInstance().stop()
                exitProcess(if (valid) 0 else 2)
            }
            return
        }
        if (finished) return
        val tests = tracker ?: startTests(server) ?: return
        if (server.overworld().gameTime % 20L == 0L) log.info(tests.progressBar)
        if (!tests.isDone) return
        finished = true
        GlobalTestReporter.finish()
        val exitCode = when {
            tests.totalCount == 0 -> 1
            tests.hasFailedRequired() -> 2
            else -> 0
        }
        if (exitCode == 0) {
            DebugShopTrades.registration().apply {
                trade(savedTrade.toString()).simple(-1, ItemStack(Items.COAL), ItemStack(Items.DIAMOND))
                attach(DebugShops.MANUAL_ID.toString(), savedTrade.toString())
                attach(DebugShops.AUTOMATIC_ID.toString(), savedTrade.toString())
                replaceTrades()
            }
            val level = server.overworld()
            val player = level.players().first()
            check(level.isEmptyBlock(savedPos)) { "Use a fresh client GameTest world" }
            player.connection.teleport(savedPos.x + 0.5, savedPos.y + 1.0, savedPos.z + 2.5, 180f, 0f)
            check(level.setBlockAndUpdate(savedPos, BuiltInRegistries.BLOCK.get(DebugShops.AUTOMATIC_ID).defaultBlockState()))
            val box = level.getBlockEntity(savedPos) as AutomaticRewardBoxBlockEntity
            box.player = player
            check(box.selectTrade(player, savedTrade))
            box.ownerPlayerUUID = offlineOwner
            box.setItem(0, ItemStack(Items.COAL))
            box.setItem(1, DebugShopTrades.token().copyWithCount(3))
            check(RewardShopTradeHistory.get(level).completed(offlineOwner, savedTrade) == 1)
            reopenedFrom = server
            startupDelay = STARTUP_DELAY
            Minecraft.getInstance().execute {
                Minecraft.getInstance().level?.disconnect()
                Minecraft.getInstance().clearLevel()
                reopen(Minecraft.getInstance(), TitleScreen())
            }
            return
        }
        Minecraft.getInstance().execute {
            Minecraft.getInstance().apply {
                level?.disconnect()
                Minecraft.getInstance().clearLevel()
                stop()
            }
            exitProcess(exitCode)
        }
    }

    private fun startTests(server: MinecraftServer): MultipleTestTracker? {
        if (server.overworld().players().isEmpty()) return null
        server.overworld().players().forEach {
            it.abilities.flying = true
            it.onUpdateAbilities()
            it.connection.teleport(0.0, -30.0, 0.0, 0.0f, 90.0f)
            it.inventory.clearContent()
        }
        if (!Minecraft.getInstance().isRenderingStable() || startupDelay-- >= 0) return null
        //? if >=1.21 {
        /*val runner = GameTestRunner.Builder.fromBatches(
            net.minecraft.gametest.framework.GameTestBatchFactory.fromTestFunction(GameTestRegistry.getAllTestFunctions(), server.overworld()),
            server.overworld(),
        ).newStructureSpawner(net.minecraft.gametest.framework.StructureGridSpawner(BlockPos(0, -60, 0), 1, false)).build()
        return MultipleTestTracker(runner.testInfos).also {
        *///?} else {
        return MultipleTestTracker(
            GameTestRunner.runTestBatches(
                GameTestRunner.groupTestsIntoBatches(GameTestRegistry.getAllTestFunctions()),
                BlockPos(0, -60, 0),
                Rotation.NONE,
                server.overworld(),
                GameTestTicker.SINGLETON,
                1,
            ),
        ).also {
            //?}
            it.addListener(object : GameTestListener {
                private fun cleanup() = server.playerList.players.forEach(ServerPlayer::closeContainer)

                //? if >=1.21 {
                /*override fun testPassed(test: GameTestInfo, runner: GameTestRunner) = cleanup()
                override fun testFailed(test: GameTestInfo, runner: GameTestRunner) = cleanup()
                override fun testAddedForRerun(test: GameTestInfo, newTest: GameTestInfo, runner: GameTestRunner) = Unit
                *///?} else {
                override fun testPassed(test: GameTestInfo) = cleanup()
                override fun testFailed(test: GameTestInfo) = cleanup()

                //?}
                override fun testStructureLoaded(test: GameTestInfo) = Unit
            })
            tracker = it
            //? if >=1.21 {
            /*runner.start()
            *///?}
        }
    }
}
