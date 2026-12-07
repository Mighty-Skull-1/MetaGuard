plugins {
    java
}

group = "dev.mighty"
version = "1.1.0"
description = "Lightweight, GUI-driven SMP Item & PvP Meta Limiter"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    // Pure Paper API. No NMS, no CraftBukkit, no shaded libraries.
    compileOnly("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")
}

// ---------------------------------------------------------------------------
// Bytecode target: Java 21.
// A Java 21 JAR runs on Java 21 servers (1.21.x) AND on Java 25 servers (26.x).
// No toolchain is forced, so any JDK 21+ installed on your PC can build this.
// ---------------------------------------------------------------------------
tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(21)
    options.compilerArgs.addAll(listOf("-Xlint:deprecation", "-Xlint:unchecked"))
}

// ---------------------------------------------------------------------------
// OPTIONAL: build a 26.x-native JAR (Java 25 bytecode, 26.x API).
// Only do this if you NEVER want to run on 1.21.x again.
// 1. Replace the dependency above with:
//        compileOnly("io.papermc.paper:paper-api:26.3.build.+")
// 2. Replace the JavaCompile block above with:
//
// java {
//     toolchain.languageVersion.set(JavaLanguageVersion.of(25))
// }
// tasks.withType<JavaCompile>().configureEach {
//     options.encoding = "UTF-8"
//     options.release.set(25)
// }
//
// 3. In plugin.yml, change api-version to the matching 26.x version.
// ---------------------------------------------------------------------------

tasks.processResources {
    val props = mapOf("version" to project.version.toString())
    inputs.properties(props)
    filteringCharset = "UTF-8"
    filesMatching("plugin.yml") {
        expand(props)
    }
}

tasks.jar {
    archiveFileName.set("MetaGuard-${project.version}.jar")
}
