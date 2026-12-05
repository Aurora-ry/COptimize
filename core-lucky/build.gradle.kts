import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.luckyzyx.luckytool"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 35
        buildConfigField("String", "APPLICATION_ID", "\"com.copt.optimize\"")
        buildConfigField("String", "VERSION_NAME", "\"1.1.0\"")
        buildConfigField("int", "VERSION_CODE", "2")
        ndk.abiFilters.addAll(arrayOf("arm64-v8a"))
    }

    buildFeatures {
        aidl = true
        buildConfig = true
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    packaging {
        resources {
            excludes += "META-INF/xposed/java_init.list"
            excludes += "META-INF/xposed/module.prop"
            excludes += "META-INF/xposed/scope.list"
            excludes += "META-INF/AL2.0"
            excludes += "META-INF/LGPL2.1"
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
        freeCompilerArgs.add("-Xjvm-default=all")
    }
}

dependencies {
    compileOnly(project(":hidden-api-stub"))
    implementation(project(":core-onext"))

    platform("com.highcapable.yukihookapi:yukihook-bom:1.5.1").apply {
        implementation(this)
        ksp(this)
    }
    implementation("com.highcapable.yukihookapi:yukihook-core")
    ksp("com.highcapable.yukihookapi:yukihook-compiler")
    implementation("com.highcapable.yukihookapi:yukihook-runtime-libxposed")
    implementation("com.highcapable.yukihookapi:yukihook-extension-kavaref")

    implementation("com.highcapable.kavaref:kavaref-core:1.1.1")
    implementation("com.highcapable.kavaref:kavaref-android:1.1.1")
    implementation("com.highcapable.kavaref:kavaref-extension:1.1.1")

    compileOnly(libs.libxposed.api)
    implementation(libs.libxposed.service)

    implementation("org.luckypray:dexkit:2.3.1")
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:6.2")

    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.navigationevent:navigationevent-compose:1.2.0")
    implementation("androidx.navigation:navigation-compose:2.10.2")

    implementation(platform("androidx.compose:compose-bom:2026.11.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3:1.5.0")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("com.materialkolor:material-kolor:5.0.1")
    implementation("top.yukonga.miuix.kmp:miuix-blur-android:0.9.4")
    implementation("com.github.itoseo.coui-kit:coui-material3:0.0.1-alpha25")
    implementation("com.github.itoseo.coui-kit:coui-icons:0.0.1-alpha25")
    implementation("com.composables:icons-lucide-android:2.2.1")

    implementation("io.noties.markwon:core:4.6.2")
    implementation("io.noties.markwon:html:4.6.2")
    implementation("io.noties.markwon:image:4.6.2")
    implementation("io.noties.markwon:ext-tables:4.6.2")
    implementation("io.coil-kt.coil3:coil-compose:3.6.3")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.6.3")
    implementation("me.zhanghai.android.appiconloader:appiconloader-iconloaderlib:1.5.0")

    implementation("com.highcapable.betterandroid:ui-component:1.1.6")
    implementation("com.highcapable.betterandroid:ui-component-adapter:1.1.6")
    implementation("com.highcapable.betterandroid:ui-extension:1.1.6")
    implementation("com.highcapable.betterandroid:system-extension:1.1.6")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-protobuf:1.13.0")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.github.liangjingkanji:Net:3.7.0")

    implementation("com.github.topjohnwu.libsu:core:6.0.0")
    implementation("com.github.topjohnwu.libsu:service:6.0.0")
    implementation("com.github.topjohnwu.libsu:io:6.0.0")

    implementation("com.github.getActivity:DeviceCompat:2.6")
    implementation("com.github.getActivity:XXPermissions:28.3")
    implementation("com.github.simplepeng.SpiderMan:spiderman:v1.2.3")
    implementation("com.vanniktech:android-image-cropper:4.7.0")
}
