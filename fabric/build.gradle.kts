plugins {
    java
    idea
    id("net.fabricmc.fabric-loom")
}

evaluationDependsOn(":common")

val minecraftVersion = providers.gradleProperty("minecraft_version").get()
val fabricLoaderVersion = providers.gradleProperty("fabric_loader_version").get()
val fabricApiVersion = providers.gradleProperty("fabric_api_version").get()
val common = project(":common")

base {
    archivesName = "SimulatedExertion-fabric-$minecraftVersion"
}

loom {
    runs {
        named("client") {
            client()
            displayName = "Fabric Client"
            generateRunConfig = true
            runDirectory = layout.projectDirectory.dir("run/client")
        }
        named("server") {
            server()
            displayName = "Fabric Server"
            generateRunConfig = true
            runDirectory = layout.projectDirectory.dir("run/server")
        }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    implementation("net.fabricmc:fabric-loader:$fabricLoaderVersion")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")
    compileOnly(project(":common"))
}

tasks.named<JavaCompile>("compileJava") {
    source(common.sourceSets.main.get().allSource)
}

tasks.named<ProcessResources>("processResources") {
    from(common.sourceSets.main.get().resources)
    val modVersion = project.version.toString()
    val mcVersion = minecraftVersion
    inputs.property("version", modVersion)
    inputs.property("minecraft_version", mcVersion)

    filesMatching("fabric.mod.json") {
        expand(
            "version" to modVersion,
            "minecraft_version" to mcVersion
        )
    }
}

tasks.named<Jar>("sourcesJar") {
    from(common.sourceSets.main.get().allSource)
}
