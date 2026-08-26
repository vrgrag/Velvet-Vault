import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.velvetvault.velvetvaultgame"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.velvetvault.velvetvaultgame"
        minSdk = 24
        targetSdk = 36
        versionCode = 4
        versionName = "1.0.3"
        buildConfigField(
            "String",
            "APPSFLYER_DEV_KEY",
            "\"XrScmbbZVnvkTbkmdNAMYe\"",
        )
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    sourceSets {
        getByName("main").assets.srcDirs("../../assets")
    }

    val keystoreFile = rootProject.file("keystore.properties")
    if (keystoreFile.isFile) {
        val properties = Properties().apply {
            keystoreFile.inputStream().use(::load)
        }
        signingConfigs {
            create("release") {
                val storePath = properties.getProperty("storeFile")
                    ?: error("keystore.properties is missing storeFile")
                storeFile = rootProject.file(storePath)
                storePassword = properties.getProperty("storePassword")
                keyAlias = properties.getProperty("keyAlias")
                keyPassword = properties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (keystoreFile.isFile) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.06.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("com.appsflyer:af-android-sdk:7.0.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
