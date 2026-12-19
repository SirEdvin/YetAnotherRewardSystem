import site.siredvin.peripheralium.gradle.mavenDependencies

@Suppress("DSL_SCOPE_VIOLATION")
plugins {
    id("site.siredvin.fabric")
    id("site.siredvin.publishing")
    id("site.siredvin.mod-publishing")
}

val modVersion: String by extra
val minecraftVersion: String by extra
val commonProject = project(":core:$minecraftVersion")
val modBaseName: String by extra
val testiariumFabric = (dependencies.create("site.siredvin:testiarium-fabric-1.20.1:${libs.versions.testiarium.get()}") as ExternalModuleDependency).apply {
    isTransitive = false
}

baseShaking {
    projectPart.set("fabric")
    integrationRepositories.set(true)
    shake()
}

fabricShaking {
    commonProjectName.set("core:$minecraftVersion")
    createRefmap.set(true)
    accessWidener.set(rootProject.file("projects/core/src/main/resources/yars.accesswidener"))
    extraVersionMappings.set(
        mapOf(
            "forgeconfigapiport" to "forgeconfigapirt",
            "broccolium" to "broccolium",
            "kubejs" to "kubejs",
        ),
    )
    shake()
}

val testMod = sourceSets.create("testMod") {
    resources.srcDir(commonProject.sourceSets["testMod"].resources)
    compileClasspath += sourceSets.main.get().compileClasspath
    compileClasspath += sourceSets.main.get().output
    compileClasspath += commonProject.sourceSets.main.get().output
    compileClasspath += commonProject.sourceSets["testMod"].output
    runtimeClasspath += sourceSets.main.get().runtimeClasspath
    runtimeClasspath += sourceSets.main.get().output
    runtimeClasspath += commonProject.sourceSets.main.get().output
    runtimeClasspath += commonProject.sourceSets["testMod"].output
}

net.fabricmc.loom.configuration.RemapConfigurations.setupForSourceSet(project, testMod)

repositories {
    maven("https://maven.latvian.dev/releases") {
        name = "Latvian"
        content {
            includeGroupByRegex("dev\\.latvian.*")
        }
    }
    maven("https://repo.repsy.io/siredvin/default") {
        name = "Repsy"
        content {
            includeGroupByRegex("site\\.siredvin.*")
        }
    }
}

dependencies {
    implementation(libs.bundles.kotlin)

    modImplementation(libs.bundles.fabric.core) {
        exclude(group = "com.terraformersmc", module = "modmenu")
    }
    modImplementation(libs.bundles.fabric.base) {
        isTransitive = false
    }
    modImplementation(libs.fabric.config)
    modImplementation(libs.kubejs.fabric)
    modImplementation(libs.jade.fabric)

    // REI needs its own cloth/architectury runtime dependencies to start in dev runs.
    modRuntimeOnly(libs.bundles.externalMods.fabric.runtime)
    modRuntimeOnly(libs.modmenu)
    add("modTestModImplementation", testiariumFabric)
}

loom {
    mods {
        register("yars_testmod") {
            sourceSet(testMod)
            sourceSet(commonProject.sourceSets["testMod"])
        }
    }
    runs {
        named("server") { runDir("run/server") }
        create("clientGameTest") {
            client()
            source(testMod)
            property("testiarium.client", "true")
            property("testiarium.tags", "client")
            property("testiarium.structures", layout.buildDirectory.dir("resources/testMod/gameteststructures").get().asFile.absolutePath)
            property("testiarium.gametest-report", layout.buildDirectory.file("test-results/client-gametest.xml").get().asFile.absolutePath)
            property("testiarium.screenshots", layout.buildDirectory.get().asFile.absolutePath)
            vmArg("-ea")
            runDir("run/client-gametest")
        }
    }
}

// modPublishing {
//    output.set(tasks.remapJar)
//    requiredDependencies.set(
//        listOf(
//            "cc-tweaked",
//            "fabric-language-kotlin",
//            "peripheralium",
//        ),
//    )
//    requiredDependenciesCurseforge.add("forge-config-api-port-fabric")
//    requiredDependenciesModrinth.add("forge-config-api-port")
//    shake()
// }

publishingShaking {
    shake()
    project.publishing {
        publications {
            named<MavenPublication>("maven") {
                mavenDependencies {
                    exclude(project.dependencies.create("site.siredvin:"))
                }
            }
        }
    }
}
