import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.5.0"
    id("net.fabricmc.fabric-loom") version "1.19.7"
}

val modVersion = providers.gradleProperty("modVersion").get()
val minecraftVersion = providers.gradleProperty("minecraftVersion").get()
val loaderVersion = providers.gradleProperty("loaderVersion").get()
val fabricVersion = providers.gradleProperty("fabricVersion").get()
val fabricKotlinVersion = providers.gradleProperty("fabricKotlinVersion").get()
val modMenuVersion = providers.gradleProperty("modMenuVersion").get()

version = "$modVersion+mc$minecraftVersion"
group = "mageaddons"

repositories {
    mavenCentral()
    maven("https://maven.terraformersmc.com/releases/") {
        content { includeGroup("com.terraformersmc") }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    implementation("net.fabricmc:fabric-loader:$loaderVersion")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabricVersion")
    implementation("net.fabricmc:fabric-language-kotlin:$fabricKotlinVersion")
    compileOnly("com.terraformersmc:modmenu:$modMenuVersion") { isTransitive = false }
    testImplementation(kotlin("test-junit5"))
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.14.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.14.1")
}

tasks.processResources {
    val props = mapOf(
        "version" to project.version, "minecraft" to minecraftVersion, "loader" to loaderVersion,
        "api" to fabricVersion, "kotlin" to fabricKotlinVersion,
    )
    inputs.properties(props)
    filesMatching("fabric.mod.json") { expand(props) }
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
    withSourcesJar()
}
tasks.withType<JavaCompile>().configureEach { options.release = 25 }
kotlin { compilerOptions.jvmTarget = JvmTarget.JVM_25 }
tasks.test { useJUnitPlatform() }
tasks.jar { from("LICENSE", "LICENSE_YQLOSS", "LICENSE_ODIN") }

// Opt in only on a machine with a display. No dedicated server is started.
if (providers.gradleProperty("clientTests").isPresent) {
    fabricApi {
        configureTests {
            createSourceSet.set(true)
            modId.set("mageaddons-test")
            enableGameTests.set(false)
            enableClientGameTests.set(true)
            clearRunDirectory.set(false)
        }
    }
}

if (providers.gradleProperty("withModMenu").isPresent) {
    dependencies {
        runtimeOnly("com.terraformersmc:modmenu:$modMenuVersion") { isTransitive = false }
    }
}

// Bundle only the two installable Fabric mods, never Minecraft or the dev classpath.
val clientMods = configurations.create("clientMods") {
    isCanBeConsumed = false
    isTransitive = false
}
dependencies {
    clientMods("net.fabricmc.fabric-api:fabric-api:$fabricVersion")
    clientMods("net.fabricmc:fabric-language-kotlin:$fabricKotlinVersion")
}
tasks.register<Zip>("clientPack") {
    group = "distribution"
    description = "Package MageAddons and its required client mods."
    archiveClassifier.set("fabric")
    into("mods") {
        from(tasks.jar)
        from(clientMods)
    }
    from("README.md", "LICENSE", "LICENSE_YQLOSS", "LICENSE_ODIN")
}
