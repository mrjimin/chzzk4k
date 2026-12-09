import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

plugins {
    id("dokka-convention")
    alias(libs.plugins.mavenPublish) apply false
}

version = "0.1.1"

subprojects {
    pluginManager.apply("org.jetbrains.kotlin.jvm")
    pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
    pluginManager.apply("java-library")

    group = "io.github.mrjimin"
    version = rootProject.version

    repositories {
        mavenCentral()
    }

    dependencies {
        "testImplementation"(kotlin("test"))
    }

    val isExample = name == "example"

    extensions.configure<KotlinJvmProjectExtension> {
        jvmToolchain(25)

        if (!isExample) {
            compilerOptions.optIn.add("io.github.mrjimin.chzzk4k.internal.InternalChzzkApi")
        }
    }

    tasks.withType<JavaCompile>().configureEach {
        options.compilerArgs.add("-Xlint:unchecked")
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
}

dependencies {
    subprojects
        .filter { it.name != "example" }
        .forEach { dokka(project(it.path)) }
}
