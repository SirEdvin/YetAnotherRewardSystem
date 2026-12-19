import site.siredvin.peripheralium.gradle.mavenDependencies

plugins {
    id("site.siredvin.publishing")
    id("site.siredvin.mod-publishing")
    id("site.siredvin.neoforge")
}

val commonProject = project(":core:1.21.1")
baseShaking {
    projectPart.set("forge")
    integrationRepositories.set(true)
    shake()
}

neoforgeShaking {
    commonProjectName.set("core:1.21.1")
    extraRawVersionMappings.set(
        mapOf(
            "broccolium" to libs.versions.broccolium.asProvider().get(),
            "kubejs" to libs.versions.kubejs121.get(),
        ),
    )
    shake()
}

val testMod = sourceSets.create("testMod") {
    compileClasspath += sourceSets.main.get().compileClasspath + sourceSets.main.get().output
    compileClasspath += commonProject.sourceSets["testMod"].output
    runtimeClasspath += sourceSets.main.get().runtimeClasspath + sourceSets.main.get().output
    runtimeClasspath += commonProject.sourceSets["testMod"].output
}

repositories {
    maven("https://thedarkcolour.github.io/KotlinForForge/") { content { includeGroup("thedarkcolour") } }
    maven("https://maven.latvian.dev/releases") { content { includeGroup("dev.latvian.mods") } }
    maven("https://maven.blamejared.com/") { content { includeGroup("mezz.jei") } }
    maven("https://repo.repsy.io/siredvin/default") { content { includeGroup("site.siredvin") } }
}

dependencies {
    implementation(libs.bundles.kotlin)
    implementation(libs.kff121)
    implementation(libs.broccolium121.forge) { isTransitive = false }
    // KubeJS ships its optional runtime libraries nested; Rhino is a separate mod.
    implementation(libs.kubejs121) { isTransitive = false }
    implementation(libs.rhino121)
    implementation(libs.jade121)
    runtimeOnly(libs.jei121)
    add(testMod.implementationConfigurationName, libs.testiarium121.forge.get().toString()) { exclude(group = "thedarkcolour") }
}

neoForge {
    parchment {
        minecraftVersion = "1.21.1"
        mappingsVersion = libs.versions.parchment121.get()
    }
    val production = mods.named("yars")
    val fixture = mods.register("yars_testmod") {
        sourceSet(testMod)
        sourceSet(commonProject.sourceSets["testMod"])
    }
    runs {
        configureEach { loadedMods.add(production) }
        named("server") { gameDirectory = file("run/server") }
        register("clientGameTest") {
            client()
            sourceSet.set(testMod)
            gameDirectory = file("run/client-gametest")
            systemProperty("neoforge.enabledGameTestNamespaces", "yars_testmod")
            systemProperty("testiarium.client", "true")
            systemProperty("testiarium.tags", "client")
            systemProperty("testiarium.structures", commonProject.layout.buildDirectory.dir("resources/testMod/gameteststructures").get().asFile.absolutePath)
            systemProperty("testiarium.gametest-report", layout.buildDirectory.file("test-results/client-gametest.xml").get().asFile.absolutePath)
            systemProperty("testiarium.screenshots", layout.buildDirectory.get().asFile.absolutePath)
            jvmArgument("-ea")
            loadedMods.add(fixture)
        }
    }
}

publishingShaking {
    shake()
    project.publishing {
        publications.named<MavenPublication>("maven") {
            mavenDependencies {
                exclude(dependencies.create("site.siredvin:"))
                exclude(libs.jei121.get())
            }
        }
    }
}
