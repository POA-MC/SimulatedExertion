plugins {
    java
    idea
    id("net.minecraftforge.gradle")
}

evaluationDependsOn(":common")

val minecraftVersion = providers.gradleProperty("minecraft_version").get()
val forgeVersion = providers.gradleProperty("forge_version").get()
val modId = providers.gradleProperty("mod_id").get()
val common = project(":common")

base {
    archivesName = "SimulatedExertion-forge-$minecraftVersion"
}

minecraft {
    runs {
        configureEach {
            workingDir = layout.projectDirectory.dir("run")
            systemProperty("eventbus.api.strictRuntimeChecks", "true")
            systemProperty("forge.enabledGameTestNamespaces", modId)
            args("--mixin.config=$modId.mixins.json")
        }

        register("client") {
            workingDir = layout.projectDirectory.dir("run/client")
            // macOS need JVM arg `-XstartOnFirstThread` to run
            if (providers.systemProperty("os.name").getOrElse("").contains("Mac", ignoreCase = true)) {
                jvmArgs("-XstartOnFirstThread")
            }
        }

        register("server") {
            workingDir = layout.projectDirectory.dir("run/server")
            args("--nogui")
        }

        register("gameTestServer") {
            workingDir = layout.projectDirectory.dir("run/gametest")
        }
    }
}

repositories {
    minecraft.mavenizer(this)
    maven(fg.forgeMaven)
    maven(fg.minecraftLibsMaven)
    mavenCentral()
}

dependencies {
    implementation(minecraft.dependency("net.minecraftforge:forge:$minecraftVersion-$forgeVersion"))
    annotationProcessor("net.minecraftforge:eventbus-validator:7.0.6")
    compileOnly(project(":common"))
}

tasks.named<JavaCompile>("compileJava") {
    source(common.sourceSets.main.get().allSource)
}

sourceSets.configureEach {
    val dir = layout.buildDirectory.dir("sourcesSets/$name")
    output.setResourcesDir(dir)
    java.destinationDirectory.set(dir)
}

tasks.named<ProcessResources>("processResources") {
    from(common.sourceSets.main.get().resources)
    val modVersion = project.version.toString()
    inputs.property("version", modVersion)

    filesMatching("META-INF/mods.toml") {
        expand("version" to modVersion)
    }
}

tasks.named<Jar>("sourcesJar") {
    from(common.sourceSets.main.get().allSource)
}

tasks.named<Jar>("jar") {
    manifest {
        attributes["MixinConfigs"] = "$modId.mixins.json"
    }
}
