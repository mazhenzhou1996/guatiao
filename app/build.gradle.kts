plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// 正式签名：把 keystore.properties 放在项目根目录（已加入 .gitignore，切勿提交）：
// storeFile=/path/to/guatiao.jks
// storePassword=...
// keyAlias=...
// keyPassword=...
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = mutableMapOf<String, String>()
val hasReleaseSigning = keystorePropsFile.exists()
if (hasReleaseSigning) {
    keystorePropsFile.readLines().forEach { line ->
        val idx = line.indexOf('=')
        if (idx > 0) keystoreProps[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
    }
}

// 版本号只在这里维护一处
val appVersionName = "2.2.2"
val publishApkBuild = providers.gradleProperty("publishApk").isPresent

android {
    namespace = "com.tablet.community"
    compileSdk = 35
    buildToolsVersion = "34.0.0"

    defaultConfig {
        applicationId = "com.tablet.community"
        minSdk = 26
        targetSdk = 35
        versionCode = 33
        versionName = appVersionName
        manifestPlaceholders["appLabel"] = "瓜条 v$appVersionName"
        buildConfigField("String", "API_BASE", "\"https://guatiao.pages.dev\"")
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(keystoreProps["storeFile"])
                storePassword = keystoreProps["storePassword"]
                keyAlias = keystoreProps["keyAlias"]
                keyPassword = keystoreProps["keyPassword"]
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            isMinifyEnabled = false
            // 本地离线调试包：模拟器通过 10.0.2.2 访问电脑上的 local-offline/server.js
            // 加 -PpublishApk 构建对外发布包：保持 .debug 包名与签名以便覆盖安装，但连接线上接口
            buildConfigField(
                "String",
                "API_BASE",
                if (publishApkBuild) "\"https://guatiao.pages.dev\"" else "\"http://10.0.2.2:8787\""
            )
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

// 安装包副本：瓜条-v2.1.0.apk（不带 debug 字样），保留原 app-debug.apk 不重命名，
// 避免在 AGP 仍在写文件时改名导致产物损坏。
tasks.matching { it.name == "assembleDebug" }.configureEach {
    doLast {
        val outDir = layout.buildDirectory.dir("outputs/apk/debug").get().asFile
        val apk = File(outDir, "app-debug.apk")
        if (apk.exists()) {
            apk.copyTo(File(outDir, "瓜条-v$appVersionName.apk"), overwrite = true)
        }
    }
}

tasks.matching { it.name == "assembleRelease" }.configureEach {
    doLast {
        val outDir = layout.buildDirectory.dir("outputs/apk/release").get().asFile
        val apk = File(outDir, "app-release.apk")
        if (apk.exists()) {
            apk.copyTo(File(outDir, "瓜条-v$appVersionName.apk"), overwrite = true)
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("com.google.code.gson:gson:2.10.1")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
