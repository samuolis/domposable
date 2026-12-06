@file:OptIn(org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation::class)

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.maven.publish)
    alias(libs.plugins.dokka)
}

kotlin {
    abiValidation()
    jvmToolchain(21)
    android {
        namespace = "io.github.samuolis.domposable.imageeditor"
        compileSdk { version = release(37) { minorApiLevel = 2 } }
        minSdk = 24
        withHostTest {}
    }
    jvm()
    js {
        browser()
    }
    wasmJs {
        browser()
    }
    iosArm64()
    iosSimulatorArm64()
    sourceSets {
        val commonMain =
            getByName("commonMain") {
                dependencies {
                    api(libs.compose.runtime)
                    implementation(libs.coroutines.core)
                    api(project(":domposable-ui"))
                }
            }
        val commonTest = getByName("commonTest") { dependencies { implementation(kotlin("test")) } }

        val iosMain = create("iosMain") { dependsOn(commonMain) }
        getByName("iosArm64Main").dependsOn(iosMain)
        getByName("iosSimulatorArm64Main").dependsOn(iosMain)
        val composeUiMain =
            create("composeUiMain") {
                dependsOn(commonMain)
                dependencies {
                    api(libs.coil.core)
                    implementation(libs.compose.foundation)
                }
            }
        val skiaMain = create("skiaMain") { dependsOn(composeUiMain) }
        getByName("androidMain").dependsOn(composeUiMain)
        getByName("jvmMain").dependsOn(skiaMain)
        getByName("wasmJsMain").dependsOn(skiaMain)
        iosMain.dependsOn(skiaMain)
        jsMain {
            dependencies {
                implementation(libs.compose.html)
                implementation(libs.kotlinx.browser)
            }
        }
    }
}

publishing {
    repositories {
        maven {
            name = "Fixture"
            url = uri(rootProject.layout.buildDirectory.dir("repository"))
        }
    }
}
