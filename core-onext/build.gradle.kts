import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.mi.onextbox"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 35
        buildConfigField("String", "APP_VERSION_CODE_LABEL", "\"EX01\"")
        buildConfigField("String", "APP_BUILD_TIME", "\"2026-12-05 12:00:00 UTC+8\"")
        buildConfigField("long", "APP_BUILD_TIMESTAMP", "0L")
        buildConfigField("String", "LIBXPOSED_API_VERSION", "\"102.0.0\"")
        buildConfigField("String", "APPLICATION_ID", "\"com.copt.optimize\"")
        buildConfigField("String", "VERSION_NAME", "\"1.0.10\"")
        buildConfigField("int", "VERSION_CODE", "11")
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    buildFeatures {
        aidl = true
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    packaging {
        resources {
            excludes += "META-INF/AL2.0"
            excludes += "META-INF/LGPL2.1"
            excludes += "META-INF/LICENSE*"
            excludes += "META-INF/NOTICE*"
            // 把 xposed 入口清单统一交给 :app，避免多个模块各带一份导致合并冲突
            excludes += "META-INF/xposed/java_init.list"
            excludes += "META-INF/xposed/module.prop"
            excludes += "META-INF/xposed/scope.list"
        }
    }

    lint {
        warning += "MissingTranslation"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    implementation("androidx.compose.material:material-icons-extended")
    implementation(libs.androidx.palette.ktx)
    implementation(libs.androidx.dynamicanimation)
    implementation(libs.androidx.recyclerview)
    implementation(project(":coui-ui"))
    implementation(project(":coui-preference"))
    implementation(project(":coui-blur"))
    implementation(project(":coui-icons"))
    implementation(project(":coui-navigation3-ui"))
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kyant.shapes)
    implementation(libs.libsu.core)
    implementation(libs.libsu.service)
    implementation(libs.hidden.api.bypass)
    implementation(libs.dexkit)
    compileOnly(libs.libxposed.api)
    implementation(libs.libxposed.service)
}