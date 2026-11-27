import java.io.File

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.codebyarnob.tvora.launcher"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.codebyarnob.tvora.launcher"
        minSdk = 29
        targetSdk = 36
        versionCode = 200
        versionName = "0.2.0"
    }

    val envKs = System.getenv("TVORA_KEYSTORE_PATH") ?: findProperty("TVORA_KEYSTORE_PATH")?.toString()
    val userDebugKs = File(System.getProperty("user.home"), ".android/debug.keystore")
    val fallbackKs = layout.buildDirectory.file("generated/tvora-home-bundle.jks").get().asFile

    signingConfigs {
        create("tvBundle") {
            when {
                !envKs.isNullOrBlank() && File(envKs).exists() -> {
                    storeFile = File(envKs)
                    storePassword = System.getenv("TVORA_KEYSTORE_PASSWORD")
                        ?: findProperty("TVORA_KEYSTORE_PASSWORD")?.toString()
                    keyAlias = System.getenv("TVORA_KEY_ALIAS")
                        ?: findProperty("TVORA_KEY_ALIAS")?.toString()
                    keyPassword = System.getenv("TVORA_KEY_PASSWORD")
                        ?: findProperty("TVORA_KEY_PASSWORD")?.toString()
                }
                userDebugKs.exists() -> {
                    storeFile = userDebugKs
                    storePassword = "android"
                    keyAlias = "androiddebugkey"
                    keyPassword = "android"
                }
                else -> {
                    storeFile = fallbackKs
                    storePassword = "tvora-home-bundle"
                    keyAlias = "tvorahome"
                    keyPassword = "tvora-home-bundle"
                }
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("tvBundle")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = false
    }
}

val ensureBundleKeystore by tasks.registering {
    doLast {
        val envKs = System.getenv("TVORA_KEYSTORE_PATH")
        val userDebugKs = File(System.getProperty("user.home"), ".android/debug.keystore")
        val fallbackKs = layout.buildDirectory.file("generated/tvora-home-bundle.jks").get().asFile
        if (envKs.isNullOrBlank() && !userDebugKs.exists() && !fallbackKs.exists()) {
            fallbackKs.parentFile.mkdirs()
            val keytoolBin = File(System.getProperty("java.home"), "bin/keytool")
            val proc = ProcessBuilder(
                keytoolBin.absolutePath,
                "-genkeypair", "-noprompt",
                "-keystore", fallbackKs.absolutePath,
                "-storepass", "tvora-home-bundle",
                "-keypass", "tvora-home-bundle",
                "-alias", "tvorahome",
                "-keyalg", "RSA",
                "-keysize", "2048",
                "-validity", "3650",
                "-dname", "CN=TVORA Home,O=TVORA"
            ).inheritIO().start()
            check(proc.waitFor() == 0) { "Failed to generate TVORA Home bundle keystore." }
        }
    }
}

tasks.configureEach {
    if (name.startsWith("validateSigning") || name.startsWith("packageRelease")) {
        dependsOn(ensureBundleKeystore)
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:analyzer"))
    implementation(project(":core:compatibility"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
}
