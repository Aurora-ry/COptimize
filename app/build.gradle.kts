import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// 与上游 ONextBox 一致的开源许可证资产（Sync 到 assets/third_party/...）
val couiLicenseAssets = layout.buildDirectory.dir("generated/couiLicenses/assets")
val prepareCouiLicenses by tasks.registering(Sync::class) {
    from(rootProject.file("third_party/coui")) { include("LICENSE", "UPSTREAM.txt", "sources.json") }
    into(couiLicenseAssets.map { it.dir("third_party/coui") })
}
val browserLicenseAssets = layout.buildDirectory.dir("generated/browserLicenses/assets")
val prepareBrowserLicenses by tasks.registering(Sync::class) {
    from(rootProject.file("third_party/oppo-browser-purify")) { include("LICENSE", "NOTICE") }
    into(browserLicenseAssets.map { it.dir("third_party/oppo-browser-purify") })
}
val twemojiLicenseAssets = layout.buildDirectory.dir("generated/twemojiLicenses/assets")
val prepareTwemojiLicenses by tasks.registering(Sync::class) {
    from(rootProject.file("third_party/discord-twemoji")) { include("LICENSE-GRAPHICS", "NOTICE", "sources.json") }
    into(twemojiLicenseAssets.map { it.dir("third_party/discord-twemoji") })
}
val androidLogoLicenseAssets = layout.buildDirectory.dir("generated/androidLogoLicenses/assets")
val prepareAndroidLogoLicenses by tasks.registering(Sync::class) {
    from(rootProject.file("third_party/aosp-version-logos")) { include("LICENSE", "NOTICE", "sources.json") }
    into(androidLogoLicenseAssets.map { it.dir("third_party/aosp-version-logos") })
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

tasks.named("preBuild").configure {
    dependsOn(":core-onext:assembleC16StackedSignal")
    dependsOn(prepareCouiLicenses, prepareBrowserLicenses, prepareTwemojiLicenses, prepareAndroidLogoLicenses)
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
        versionCode = 13
        versionName = "1.0.12"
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

    // 打包 :core-onext 生成的 c16 堆叠信号 donor dex（上游是 app 模块自己生成并打包）
    sourceSets.getByName("main").assets.srcDir(project(":core-onext").layout.buildDirectory.dir("generated/c16StackedSignal/assets"))
    sourceSets.getByName("main").assets.srcDir(couiLicenseAssets.get().asFile)
    sourceSets.getByName("main").assets.srcDir(browserLicenseAssets.get().asFile)
    sourceSets.getByName("main").assets.srcDir(twemojiLicenseAssets.get().asFile)
    sourceSets.getByName("main").assets.srcDir(androidLogoLicenseAssets.get().asFile)

    lint {
        // Application 类在 core-lucky 里（继承 LuckyTool 的 App），lint 的类路径看不到，误报。
        disable += "Instantiatable"
        abortOnError = false
        // lintVital 的 ASM 分析在 release 包里会抛 NegativeArraySizeException（ASM Frame.merge 的已知问题），
        // 直接把构建打挂。它只做“致命问题”检查，这里关掉，改由人工校验产物的入口类与清单。
        checkReleaseBuilds = false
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

// coui 的 navigation3-ui 是以源码形式编进工程的本地产物，与官方 navigation3-ui aar
// （navigation-compose 传递带入）类名完全重复（androidx.navigation3.ListUtilsKt）。
// 只排掉重复的 ui 产物，runtime 必须保留 —— 排掉 runtime 会导致
// NoClassDefFoundError: SaveableStateHolderNavEntryDecoratorKt。
configurations.all {
    exclude(group = "androidx.navigation3", module = "navigation3-ui")
    exclude(group = "androidx.navigation3", module = "navigation3-ui-android")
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



