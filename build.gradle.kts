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
    if (name !in games) return@subprojects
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
    // Gradle's internal group must not change Kotlin module metadata or JVM method names.
    val archiveName = base.archivesName
    tasks.named<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>("compileKotlin") {
        compilerOptions.moduleName.set(archiveName.map { "${mavenGroup}_$it" })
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

val productionNodes = listOf(":fabric:1.20.1", ":forge:1.20.1", ":forge:1.21.1")
tasks.named("build") {
    dependsOn(games.map { ":core:$it:build" }, productionNodes.map { "$it:build" })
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
        releaseAssets.from(project(":fabric:1.20.1").tasks.named("remapJar"))
        releaseAssets.from(project(":forge:1.20.1").tasks.named("reobfJar"))
        releaseAssets.from(project(":forge:1.21.1").tasks.named("jar"))
    }
}

val verifyReleaseAssets = tasks.register("verifyReleaseAssets") {
    val assets = githubRelease.releaseAssets
    val version = providers.gradleProperty("modVersion").get()
    val expected = productionNodes.map { node ->
        val target = project(node)
        target.layout.buildDirectory.file("libs/yars-${target.parent!!.name}-${target.name}-$version.jar").get().asFile
    }.toSet()
    inputs.files(assets)
    doLast {
        check(assets.files.size == 3 && assets.files == expected && assets.files.all { it.length() > 0 }) {
            "Expected three production JARs. Missing: ${expected - assets.files}; unexpected: ${assets.files - expected}"
        }
    }
}

tasks.named("githubRelease") { dependsOn(":build", verifyReleaseAssets) }

repositories { mavenCentral() }
