pluginManagement {
    repositories {
        maven("https://repo.repsy.io/siredvin/default") {
            name = "Repsy"
            content {
                includeGroupByRegex("site\\.siredvin.*")
            }
        }
        maven("https://maven.minecraftforge.net/") {
            name = "Forge"
            content {
                includeGroupByRegex("net\\.minecraftforge.*")
            }
        }
        maven("https://maven.parchmentmc.org") {
            name = "ParchmentMC"
            content {
                includeGroupByRegex("org\\.parchmentmc.*")
            }
        }
        maven("https://repo.spongepowered.org/repository/maven-public/") {
            name = "Sponge"
            content {
                includeGroupByRegex("org\\.spongepowered.*")
            }
        }
        maven("https://maven.fabricmc.net/") {
            name = "Fabric"
            content {
                includeGroupByRegex("(net\\.fabricmc.*|fabric-loom)")
            }
        }
        gradlePluginPortal()
        mavenCentral()
    }

    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "org.spongepowered.mixin") {
                useModule("org.spongepowered:mixingradle:${requested.version}")
            }
            if (requested.id.id.startsWith("site.siredvin.")) {
                useModule("site.siredvin:modding-buildenv:${requested.version}")
            }
        }
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.9.8"
}

rootProject.name = "YetAnotherRewardSystem"

include(":core")
include(":forge")
include(":fabric")

for (project in rootProject.children) {
    project.projectDir = file("projects/${project.name}")
}

val games = providers.gradleProperty("maintainedMinecraftVersions").get().split(',')
stonecutter {
    create("core", "fabric", "forge") {
        versions(*games.toTypedArray())
        vcsVersion = "1.20.1"
    }
}

for (game in games) {
    val node = project(":forge:$game")
    node.buildFileName = rootDir.resolve("gradle/forge-$game.gradle.kts").relativeTo(node.projectDir).path
}

// Loom resolves mods during configuration. Isolate the missing upstream runtime from other nodes.
project(":fabric:1.21.1").buildFileName = "blocked.gradle.kts"
