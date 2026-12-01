import org.gradle.api.plugins.BasePlugin
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.bundling.Jar
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.jvm.toolchain.JavaLanguageVersion

plugins {
    base
    idea
}

val modVersion = providers.gradleProperty("version").get()
val modGroup = providers.gradleProperty("group").get()

allprojects {
    group = modGroup
    version = modVersion
}

subprojects {
    plugins.withId("java") {
        extensions.configure<JavaPluginExtension> {
            toolchain.languageVersion = JavaLanguageVersion.of(25)
            sourceCompatibility = JavaVersion.VERSION_25
            targetCompatibility = JavaVersion.VERSION_25
            withSourcesJar()
        }

        tasks.withType<JavaCompile>().configureEach {
            options.encoding = "UTF-8"
            options.release = 25
        }

        tasks.withType<Jar>().configureEach {
            includeEmptyDirs = false
            isPreserveFileTimestamps = false
            isReproducibleFileOrder = true
        }
    }
}

val collectJars = tasks.register<Sync>("collectJars") {
    description = "Collects Fabric and Forge mod jars into the root build/libs directory."
    group = BasePlugin.BUILD_GROUP
    from(project(":fabric").tasks.named("jar"))
    from(project(":forge").tasks.named("jar"))
    into(layout.buildDirectory.dir("libs"))
}

tasks.named("assemble") {
    dependsOn(collectJars)
}
