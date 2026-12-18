plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "1.20.1"

stonecutter parameters {
    replacements.string(current.parsed >= "1.21") {
        replace("net.minecraftforge.registries", "net.neoforged.neoforge.registries")
        replace("net.minecraftforge.items", "net.neoforged.neoforge.items")
        replace("isSameItemSameTags", "isSameItemSameComponents")
        replace("ResourceLocation(", "ResourceLocation.fromNamespaceAndPath(")
        replace("tooltip.elementHelper", "snownee.jade.api.ui.IElementHelper.get()")
        replace(".save(CompoundTag())", ".save(accessor.level.registryAccess())")
        replace("ItemStack.of(accessor.serverData", "ItemStack.parseOptional(accessor.level.registryAccess(), accessor.serverData")
    }
}
