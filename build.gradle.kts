import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    kotlin("jvm") version "2.5.0"
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = providers.gradleProperty("pluginGroup").get()
version = providers.gradleProperty("pluginVersion").get()

repositories {
    mavenCentral()
    intellijPlatform { defaultRepositories() }
}

dependencies {
    intellijPlatform {
        create(IntelliJPlatformType.WebStorm, providers.gradleProperty("platformVersion").get())
        // If the exact platform build is unavailable in the repository, replace the line above with:
        // local("/Applications/WebStorm.app/Contents")
        testFramework(TestFrameworkType.JUnit5)
    }
    testImplementation("org.junit.jupiter:junit-jupiter:${providers.gradleProperty("junitVersion").get()}")
    // The IntelliJ Platform JUnit 5 test framework ships the JUnit Vintage engine,
    // which requires JUnit 4 classes on the test runtime classpath.
    testImplementation("junit:junit:4.13.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin { jvmToolchain(21) }

intellijPlatform {
    pluginConfiguration {
        id = "dev.local.opencode.usage"
        name = "OpenCode Usage Widget"
        version = providers.gradleProperty("pluginVersion").get()
        ideaVersion {
            sinceBuild = "263"
            untilBuild = "263.*"
        }
    }
    buildSearchableOptions = false
}

tasks.test { useJUnitPlatform() }
