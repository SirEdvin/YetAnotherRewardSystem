import com.diffplug.gradle.spotless.SpotlessExtension

plugins {
    java
    alias(libs.plugins.loom) apply false
    id("org.jetbrains.kotlin.jvm") version "2.4.0" apply false
    id("net.neoforged.moddev.legacyforge") version "2.0.142" apply false
    id("site.siredvin.root") version "0.9.4"
    id("site.siredvin.release") version "0.9.4"
    id("site.siredvin.linting") version "0.9.4"
    id("com.dorongold.task-tree") version "4.0.0"
}

subprojectShaking {
    withKotlin.set(true)
    kotlinVersion.set("2.0.0")
}

val games = providers.gradleProperty("maintainedMinecraftVersions").get().split(',')
val config = subprojectShaking
val mavenGroup: String by project
subprojects {
    if (name !in games || path == ":fabric:1.21.1") return@subprojects
    val game = name
    extra["minecraftVersion"] = game
    config.javaVersion.set(if (game == "1.20.1") JavaVersion.VERSION_17 else JavaVersion.VERSION_21)
    config.setupSubproject(this)
    // Leaf names are identical; keep Gradle identities distinct without changing Maven coordinates.
    group = "$mavenGroup.${parent!!.name}"
    pluginManager.withPlugin("maven-publish") {
        extensions.configure<PublishingExtension> {
            publications.withType<MavenPublication>().configureEach { groupId = mavenGroup }
        }
    }
    extensions.configure<SpotlessExtension> {
        java { target(emptyList<String>()) }
        kotlin { target(emptyList<String>()) }
        kotlinGradle { target(emptyList<String>()) }
    }
    val core = ":core:$game"
    if (path != core) evaluationDependsOn(core)
    tasks.withType<ProcessResources>().configureEach { dependsOn("stonecutterGenerate", "$core:stonecutterGenerate") }
    tasks.withType<Jar>().configureEach { dependsOn("stonecutterGenerate", "$core:stonecutterGenerate") }
    tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
        compilerOptions.languageVersion.set(org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_2_0)
        compilerOptions.apiVersion.set(org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_2_0)
        compilerOptions.freeCompilerArgs.add("-Xsuppress-version-warnings")
    }
    if (path != core) {
        afterEvaluate {
            tasks.named<Jar>("sourcesJar") {
                from(project(core).sourceSets.main.get().allSource)
                duplicatesStrategy = DuplicatesStrategy.EXCLUDE
            }
            val report = layout.buildDirectory.file("test-results/client-gametest.xml")
            tasks.named("runClientGameTest") {
                doFirst { report.get().asFile.delete() }
                doLast { check(report.get().asFile.length() > 0) { "Missing fresh $game GameTest report" } }
            }
        }
    }
}

spotless {
    java {
        target(
            fileTree("projects") {
                include("**/src/**/*.java")
                exclude("**/build/**", "**/src/generated/**")
            },
        )
    }
    kotlin {
        target(
            fileTree("projects") {
                include("**/src/**/*.kt")
                exclude("**/build/**", "**/src/generated/**")
            },
        )
        // ktlint inserts a space into Stonecutter's line marker.
        replaceRegex("stonecutter", "// \\?(?= if |})", "//?")
        // A detached block terminator accumulates a blank line on each switch.
        replaceRegex("stonecutterEnd", "(?m)^(?:[ \\t]*\\n)*[ \\t]*\\*/\\s*\\n([ \\t]*)//\\?}", "$1*///?}")
    }
    kotlinGradle { target("*.gradle.kts", "gradle/*.gradle.kts", "projects/*/*.gradle.kts") }
}

tasks.named("build") {
    dependsOn(games.flatMap { game -> listOf("core", "fabric", "forge").map { ":$it:$game:build" } })
}

githubShaking {
    modBranch.set("multiversion")
    projectRepo.set("YetAnotherRewardSystem")
    useFabric.set(false)
    useForge.set(false)
    shake()
}

githubRelease {
    tagName.set(providers.gradleProperty("modVersion"))
    releaseName.set(providers.gradleProperty("modVersion"))
    targetCommitish.set(providers.gradleProperty("releaseCommit").orElse("multiversion"))
    draft.set(false)
    overwrite.set(false)
    allowUploadToExisting.set(false)
    gradle.projectsEvaluated {
        for (game in games) {
            val fabric = project(":fabric:$game")
            if ("requireKubeJS" !in fabric.tasks.names) releaseAssets.from(fabric.tasks.named("remapJar"))
            releaseAssets.from(project(":forge:$game").tasks.named(if (game == "1.20.1") "reobfJar" else "jar"))
        }
    }
}

val verifyReleaseAssets = tasks.register("verifyReleaseAssets") {
    val assets = githubRelease.releaseAssets
    val version = providers.gradleProperty("modVersion").get()
    val expected = games.flatMap { game ->
        listOf("fabric", "forge").map { loader ->
            project(":$loader:$game").layout.buildDirectory.file("libs/yars-$loader-$game-$version.jar").get().asFile
        }
    }.toSet()
    inputs.files(assets)
    doLast {
        check(assets.files.size == 4 && assets.files == expected && assets.files.all { it.length() > 0 }) {
            "Expected four production JARs. Missing: ${expected - assets.files}; unexpected: ${assets.files - expected}"
        }
    }
}

tasks.named("githubRelease") { dependsOn(":build", verifyReleaseAssets) }

repositories { mavenCentral() }
