@Suppress("DSL_SCOPE_VIOLATION")
plugins {
    id("net.fabricmc.fabric-loom-companion")
    id("site.siredvin.vanilla")
    id("site.siredvin.publishing")
}

val modVersion: String by extra
val minecraftVersion: String by extra
val modBaseName: String by extra
val modern = sc.current.parsed >= "1.21"

baseShaking {
    projectPart.set("common")
    integrationRepositories.set(false)
    shake()
}

vanillaShaking {
    if (!modern) accessWideners.add("src/main/resources/yars-common.accesswidener")
    accessWideners.add(rootProject.file("projects/core/src/main/resources/yars.accesswidener").absolutePath)
    shake()
}

val testMod = sourceSets.create("testMod") {
    compileClasspath += sourceSets.main.get().compileClasspath
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().runtimeClasspath
    runtimeClasspath += sourceSets.main.get().output
}

dependencies {
    implementation(libs.bundles.kotlin)
    implementation(if (modern) libs.broccolium121.core else libs.broccolium.core)
    api(if (modern) libs.config121.asProvider() else libs.common.config)
    if (modern) compileOnly(libs.config121.api) { isTransitive = false }
    compileOnly(libs.mixin)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    add(testMod.implementationConfigurationName, if (modern) libs.testiarium121.core else libs.testiarium.core)
    add(testMod.compileOnlyConfigurationName, libs.mixin)
}

tasks.test {
    useJUnitPlatform()
}

publishingShaking {
    shake()
}
