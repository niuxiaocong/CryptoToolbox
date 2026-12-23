plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "com.cryptotoolbox"
version = "1.0.0"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

val ideaLocalPath = providers.gradleProperty("ideaLocalPath")
    .orElse("D:/WorkSoftware/IntelliJ IDEA 2026.2.2")

repositories {
    maven("https://maven.aliyun.com/repository/public")
    maven("https://maven.aliyun.com/repository/gradle-plugin")
    maven("https://plugins.gradle.org/m2/")
    maven("https://cache-redirector.jetbrains.com/intellij-repository/releases")
    maven("https://cache-redirector.jetbrains.com/intellij-repository/snapshots")
    maven("https://cache-redirector.jetbrains.com/intellij-dependencies")
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        local(ideaLocalPath.get())
    }

    implementation("org.bouncycastle:bcprov-jdk18on:1.80")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testImplementation("org.junit.platform:junit-platform-launcher")
}

intellijPlatform {
    pluginConfiguration {
        name = "Crypto Toolbox"
        version = project.version.toString()
        ideaVersion {
            sinceBuild = "242"
            untilBuild = "262.*"
        }
    }

    pluginVerification {
        ides {
            local(ideaLocalPath.get())
        }
    }
}

tasks {
    compileJava {
        options.encoding = "UTF-8"
        options.release.set(17)
    }

    compileTestJava {
        options.encoding = "UTF-8"
        options.release.set(17)
    }

    // The IntelliJ Platform Gradle Plugin wires the default `test` task to its IDE test runtime.
    // The pure crypto tests run through the JUnit Platform launcher below instead.
    test {
        enabled = false
    }
}

val cryptoTest by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Runs the pure crypto algorithm unit tests."
    dependsOn(tasks.compileTestJava, tasks.processTestResources, tasks.classes)
    mainClass.set("com.cryptotoolbox.idea.crypto.TestRunner")
    classpath = sourceSets.test.get().runtimeClasspath
    workingDir = projectDir
    systemProperty("file.encoding", "UTF-8")
}

tasks.named("check") {
    dependsOn(cryptoTest)
}
