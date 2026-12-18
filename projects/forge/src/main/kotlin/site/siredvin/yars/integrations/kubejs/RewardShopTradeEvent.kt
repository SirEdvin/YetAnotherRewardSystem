package site.siredvin.yars.integrations.kubejs

import dev.latvian.mods.kubejs.event.EventGroup
import dev.latvian.mods.kubejs.event.EventHandler
import dev.latvian.mods.kubejs.script.ScriptType
import net.minecraft.resources.ResourceLocation
import site.siredvin.yars.common.rewardshop.DebugShopTrades
import site.siredvin.yars.common.rewardshop.RewardShopTradeBuilder
import site.siredvin.yars.common.rewardshop.RewardShopTrades

//? if >=1.21 {
/*class RewardShopTradeEvent : dev.latvian.mods.kubejs.event.KubeEvent {
*///?} else {
class RewardShopTradeEvent : dev.latvian.mods.kubejs.event.EventJS() {
    //?}
    private val registration = DebugShopTrades.registration()

    fun trade(id: String): RewardShopTradeBuilder = registration.trade(id)

    fun attach(boxId: String, tradeId: String) = registration.attach(boxId, tradeId)

    @dev.latvian.mods.rhino.util.HideFromJS
    fun publish() = registration.replaceTrades()
}

@Suppress("DEPRECATION")
object RewardShopKubeJSEvents {
    internal val group = EventGroup.of("RewardShopEvents")
    private val trades: EventHandler = group.server("trades") { RewardShopTradeEvent::class.java }

    //? if <1.21 {
    fun register() {
        group.register()
    }
    //?}

    fun postTrades() {
        if (RewardShopTrades.find(ResourceLocation("yars", "debug/shared/basic")) == null) DebugShopTrades.registration().replaceTrades()
        val event = RewardShopTradeEvent()
        val errorsBefore = ScriptType.SERVER.console.errors.size
        // KubeJS can return PASS after logging an exception, and skips afterPosted without listeners.
        //? if >=1.21 {
        /*val failed = errorsBefore != 0 || trades.post(ScriptType.SERVER, event).type() == dev.latvian.mods.kubejs.event.EventResult.Type.ERROR
        *///?} else {
        var failed = false
        val result = trades.post(ScriptType.SERVER, event) { _, _, error ->
            failed = true
            error
        }
        failed = failed || result.error()
        //?}
        if (!failed && ScriptType.SERVER.console.errors.size == errorsBefore) {
            try {
                event.publish()
            } catch (error: IllegalArgumentException) {
                ScriptType.SERVER.console.error("Invalid reward shop catalog; keeping previous trades", error)
            }
        }
    }
}
