plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.codebyarnob.tvora"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.codebyarnob.tvora"
        minSdk = 29
        targetSdk = 36
        versionCode = 200
        versionName = "0.2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("TVORA_KEYSTORE_PATH")
                ?: findProperty("TVORA_KEYSTORE_PATH")?.toString()
            if (!keystorePath.isNullOrBlank()) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("TVORA_KEYSTORE_PASSWORD")
                    ?: findProperty("TVORA_KEYSTORE_PASSWORD")?.toString()
                keyAlias = System.getenv("TVORA_KEY_ALIAS")
                    ?: findProperty("TVORA_KEY_ALIAS")?.toString()
                keyPassword = System.getenv("TVORA_KEY_PASSWORD")
                    ?: findProperty("TVORA_KEY_PASSWORD")?.toString()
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
            val hasSigning = !System.getenv("TVORA_KEYSTORE_PATH").isNullOrBlank() ||
                hasProperty("TVORA_KEYSTORE_PATH")
            if (hasSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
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

    androidResources {
        noCompress += "apk"
    }

    sourceSets.getByName("main") {
        assets.srcDir(layout.buildDirectory.dir("generated/tvora_launcher_assets"))
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/LICENSE*",
                "/META-INF/NOTICE*",
                "/META-INF/DEPENDENCIES",
                "/META-INF/BCKEY.*",
                "/META-INF/versions/*/OSGI-INF/**",
                "OSGI-OPT/**"
            )
        }
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = false
    }
}

val bundleTvoraHomeAsset by tasks.registering(Copy::class) {
    dependsOn(":tvlauncher:assembleRelease")
    from(project(":tvlauncher").layout.buildDirectory.dir("outputs/apk/release")) {
        include("*.apk")
        exclude("*-unsigned.apk")
        rename { "tvora-home.apk" }
    }
    into(layout.buildDirectory.dir("generated/tvora_launcher_assets"))
}

tasks.configureEach {
    if ((name.startsWith("merge") && name.endsWith("Assets")) ||
        (name.startsWith("generate") && name.endsWith("LintReportModel")) ||
        name.startsWith("lintAnalyze")
    ) {
        dependsOn(bundleTvoraHomeAsset)
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:adb"))
    implementation(project(":core:discovery"))
    implementation(project(":core:security"))
    implementation(project(":core:compatibility"))
    implementation(project(":core:analyzer"))
    implementation(project(":core:database"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.window.size)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.truth)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
