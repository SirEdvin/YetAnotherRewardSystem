// KubeJS 7 has no official Fabric artifact. Never emit a mod without its scripting runtime.
val requireKubeJS = tasks.register("requireKubeJS") {
    doLast { error("YARS requires official KubeJS for Fabric 1.21.1; no 2101 build is published.") }
}
tasks.withType<JavaCompile>().configureEach { dependsOn(requireKubeJS) }
tasks.withType<Jar>().configureEach { dependsOn(requireKubeJS) }
tasks.named("check") { dependsOn(requireKubeJS) }