import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.copt.optimize"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.copt.optimize"
        minSdk = 35
        targetSdk = 37
        versionCode = 2
        versionName = "1.0.1"
        ndk.abiFilters.addAll(arrayOf("arm64-v8a"))
    }

    val localStore = file("copt-local.jks")
    if (localStore.exists()) {
        signingConfigs {
            create("local") {
                storeFile = localStore
                storePassword = "coptlocal"
                keyAlias = "copt"
                keyPassword = "coptlocal"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("local")
                ?: signingConfigs.getByName("debug")
        }
        debug {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.findByName("local")
                ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        // Application 类在 core-lucky 里（继承 LuckyTool 的 App），lint 的类路径看不到，误报。
        disable += "Instantiatable"
        abortOnError = false
    }

    packaging {
        dex {
            useLegacyPackaging = true
        }
        resources {
            excludes += "META-INF/AL2.0"
            excludes += "META-INF/LGPL2.1"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

// coui 的 navigation3 既作为 project 的本地 dex 出现，又被外部 aar 带进来，
// release 的 mergeExtDexRelease 会把 androidx.navigation3 合并两次直接报重复类。
configurations.all {
    exclude(group = "androidx.navigation3")
}

dependencies {
    implementation(project(":core-c17"))
    implementation(project(":core-onext"))
    implementation(project(":core-lucky"))

    compileOnly(libs.libxposed.api)
    implementation(libs.libxposed.service)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.libsu.core)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling.preview)
}



