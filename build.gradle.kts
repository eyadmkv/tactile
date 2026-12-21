import java.net.URI

plugins {
    id("com.android.library") version "9.5.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0"
    id("dev.detekt") version "2.0.0-alpha.8"
    id("org.jetbrains.dokka") version "2.3.1"
    id("maven-publish")
}

group = "com.github.eyadmkv"
version = providers.gradleProperty("VERSION_NAME").get()

android {
    namespace = "com.eyadmkv.tactile"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }

    lint {
        abortOnError = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("roborazzi.test.record", "true")
                it.maxHeapSize = "1g"
            }
        }
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(files("$rootDir/config/detekt/detekt.yml"))
    source.setFrom(files("src/main/kotlin", "src/test/kotlin"))
}

kotlin {
    explicitApi()
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        optIn.add("androidx.compose.foundation.ExperimentalFoundationApi")
        optIn.add("androidx.compose.ui.ExperimentalComposeUiApi")
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    api(composeBom)
    api("androidx.compose.ui:ui")
    api("androidx.compose.foundation:foundation")
    api("androidx.compose.animation:animation")

    detektPlugins("dev.detekt:detekt-rules-ktlint-wrapper:2.0.0-alpha.8")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.test:core:1.7.0")
    testImplementation("androidx.test.ext:junit:1.3.0")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.82.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.82.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// The API reference, published with the documentation site under /api.
dokka {
    moduleName.set("Tactile")
    dokkaSourceSets.configureEach {
        includes.from("docs/dokka-modules.md")
        sourceLink {
            localDirectory.set(file("src/main/kotlin"))
            remoteUrl.set(URI("https://github.com/eyadmkv/tactile/blob/main/src/main/kotlin"))
            remoteLineSuffix.set("#L")
        }
        skipDeprecated.set(false)
        reportUndocumented.set(true)
    }
}

// The API baseline. binary-compatibility-validator cannot see the Kotlin that AGP 9 builds in, so
// the surface is dumped from the release artifact with javap by scripts/api-baseline.sh.
tasks.register<Exec>("apiDump") {
    group = "verification"
    description = "Write the binary API baseline to api/tactile.api."
    dependsOn("bundleReleaseAar")
    commandLine("bash", "scripts/api-baseline.sh", "dump")
}

tasks.register<Exec>("apiCheck") {
    group = "verification"
    description = "Fail when the artifact's API no longer matches api/tactile.api."
    dependsOn("bundleReleaseAar")
    commandLine("bash", "scripts/api-baseline.sh", "check")
}

afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                groupId = "com.github.eyadmkv"
                artifactId = "tactile"
                version = project.version.toString()
                from(components["release"])
                pom {
                    name.set("Tactile")
                    description.set("Apple-calibrated springs, semantic haptics and tactile interactions for Jetpack Compose.")
                    url.set("https://github.com/eyadmkv/tactile")
                    licenses {
                        license {
                            name.set("The Apache License, Version 2.0")
                            url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        }
                    }
                    developers {
                        developer {
                            id.set("eyadmkv")
                            name.set("Eyad Mohammed")
                            url.set("https://eyadmkv.vercel.app")
                        }
                    }
                    scm {
                        url.set("https://github.com/eyadmkv/tactile")
                        connection.set("scm:git:git://github.com/eyadmkv/tactile.git")
                    }
                }
            }
        }
    }
}
