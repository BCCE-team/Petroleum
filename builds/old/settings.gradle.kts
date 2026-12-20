import java.util.Properties

pluginManagement {
    repositories {
        maven("https://maven.kikugie.dev/releases") {
            name = "KikuGie Releases"
            content { includeGroup("dev.kikugie"); includeGroup("dev.kikugie.stonecutter") }
        }
        maven("https://maven.fabricmc.net/") { name = "FabricMC" }
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
        maven("https://maven.minecraftforge.net/") { name = "MinecraftForge" }
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "dev.kikugie.stonecutter" && requested.version != null) {
                useModule("dev.kikugie:stonecutter:${requested.version}")
            }
        }
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.7.11"
}

val repositoryRoot = file("../..").canonicalFile
val commonConfiguration = Properties().apply {
    repositoryRoot.resolve("build-config/common.properties").inputStream().use { load(it) }
}
val targetRegistry = Properties().apply {
    repositoryRoot.resolve("build-config/targets.properties").inputStream().use { load(it) }
}
val generationConfiguration = Properties().apply {
    file("targets.properties").inputStream().use { load(it) }
}
val generation = generationConfiguration.getProperty("generation")?.trim()?.takeIf(String::isNotEmpty)
    ?: error("Missing generation in targets.properties")

fun property(key: String): String =
    generationConfiguration.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }
        ?: targetRegistry.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }
        ?: commonConfiguration.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }
        ?: error("Missing required property '$key' in canonical Petroleum configuration")

val targets = property("targets").split(',').map(String::trim).filter(String::isNotEmpty).filter { targetId ->
    property("target.$targetId.build.generation") == generation
}
if (targets.isEmpty()) error("No targets configured for build generation '$generation'")

stonecutter {
    kotlinController = true
    create(rootProject) {
        for (targetId in targets) {
            val loader = property("target.$targetId.source.platform")
            version(targetId, property("target.$targetId.deps.minecraft"))
                .buildscript("build.$loader.gradle")
        }
        vcsVersion = property("vcsTarget")
    }
}

rootProject.name = "BuildCraft-Petroleum-old"
