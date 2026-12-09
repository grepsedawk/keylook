import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("net.fabricmc.fabric-loom") version "1.19.7"
    kotlin("jvm") version "2.5.0"
    id("com.modrinth.minotaur") version "2.10.0"
}

version = providers.gradleProperty("mod_version").get()
group = providers.gradleProperty("maven_group").get()

base {
    archivesName = "keylook"
}

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    implementation("net.fabricmc:fabric-loader:${property("loader_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
    implementation("net.fabricmc:fabric-language-kotlin:${property("fabric_kotlin_version")}")

    testImplementation(kotlin("test"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

val demo: SourceSet by sourceSets.creating {
    compileClasspath += sourceSets.main.get().compileClasspath
    runtimeClasspath += sourceSets.main.get().runtimeClasspath
}

kotlin.target.compilations.getByName("demo").associateWith(kotlin.target.compilations.getByName("main"))

val demoFramesDir = layout.buildDirectory.dir("demo/frames")

loom {
    mods {
        register("keylook-demo") {
            sourceSet(demo)
        }
    }
    runs {
        register("demoFrames") {
            client()
            configName = "Demo frames"
            source(demo)
            runDir = "build/run/demo"
            property("fabric.client.gametest")
            property("keylook.demo.frames", demoFramesDir.get().asFile.absolutePath)
        }
    }
}

tasks.register<JavaExec>("demoGif") {
    group = "keylook"
    description = "Composites the demo frames with a keyboard overlay and writes docs/demo.gif."
    classpath = demo.runtimeClasspath
    mainClass = "io.github.grepsedawk.keylook.demo.ComposeKt"
    jvmArgs("-Djava.awt.headless=true")
    args(
        demoFramesDir.get().asFile.absolutePath,
        layout.buildDirectory.dir("demo/composited").get().asFile.absolutePath,
        layout.projectDirectory.file("docs/demo.gif").asFile.absolutePath,
    )
    mustRunAfter("runDemoFrames")
}

fabricApi {
    configureTests {
        createSourceSet = true
        modId = "keylook-gametest"
        enableGameTests = false
        enableClientGameTests = true
        eula = true
        username = "Keylook"
    }
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_25
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
}

tasks.processResources {
    val version = project.version
    inputs.property("version", version)
    filesMatching("fabric.mod.json") {
        expand("version" to version)
    }
}

tasks.jar {
    from("LICENSE") {
        rename { "${it}_keylook" }
    }
}

tasks.test {
    useJUnitPlatform()
}

val modVersion = version.toString()

modrinth {
    token = providers.environmentVariable("MODRINTH_TOKEN")
    projectId = "keylook"
    versionNumber = modVersion
    versionName = "Keylook $modVersion"
    versionType = "release"
    uploadFile.set(tasks.jar)
    gameVersions.addAll(providers.gradleProperty("supported_minecraft_versions").get().split(","))
    loaders.add("fabric")
    changelog = providers.fileContents(layout.projectDirectory.file("CHANGELOG.md")).asText.map {
        it.substringAfter("## [$modVersion]").substringAfter("\n").substringBefore("\n## ").trim()
    }
    dependencies {
        required.project("fabric-api")
        required.project("fabric-language-kotlin")
    }
}
