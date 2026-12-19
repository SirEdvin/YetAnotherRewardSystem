plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "1.20.1"

stonecutter parameters {
    replacements.string(current.parsed >= "1.21") {
        replace("net.minecraftforge.common", "net.neoforged.neoforge.common")
        replace("ForgeConfigSpec", "ModConfigSpec")
        replace("isSameItemSameTags", "isSameItemSameComponents")
        replace("ResourceLocation(", "ResourceLocation.fromNamespaceAndPath(")
        replace("Minecraft.getInstance().clearLevel()", "Minecraft.getInstance().disconnect()")
        replace("isChunkCompiled", "isSectionCompiled")
        replace("countRenderedChunks", "countRenderedSections")
        replace("hasRenderedAllChunks", "hasRenderedAllSections")
        replace("net.minecraft.client.gui.screens.Screen screen, String level, boolean customised, Runnable action", "net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess access, boolean customised, Runnable action, Runnable cancel")
    }
}
