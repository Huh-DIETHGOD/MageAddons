pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") {
            content { includeGroupByRegex("net\\.fabricmc(\\..*)?") }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "MageAddons"
