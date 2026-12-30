import java.util.Properties

plugins {
    id("com.android.application")
}

// 发布签名从 keystore.properties 读取（不入库）。
// 缺失时发布构建直接失败，避免误发一个无法覆盖升级的 debug 签名包；
// 本地试用可加 -PallowDebugSigning 使用 debug 签名。
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) {
        f.inputStream().use { load(it) }
    }
}
val hasReleaseKey = keystoreProps.getProperty("storeFile") != null
val allowDebugSigning = project.hasProperty("allowDebugSigning")

gradle.taskGraph.whenReady {
    val buildsRelease = allTasks.any { task ->
        task.project == project &&
            task.name.contains("Release") &&
            listOf("assemble", "package", "bundle").any { task.name.startsWith(it) }
    }
    if (buildsRelease && !hasReleaseKey && !allowDebugSigning) {
        throw GradleException(
            "缺少 keystore.properties，无法用发布密钥签名。" +
                "如只是本地试用，请加 -PallowDebugSigning。"
        )
    }
}

android {
    namespace = "io.github.ywenhao.lockscreen"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.ywenhao.lockscreen"
        minSdk = 28
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.1"

        // 只发布 arm64-v8a（本应用为纯 Kotlin，无原生库）
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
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
            signingConfig = if (hasReleaseKey) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // 生成 localeConfig，Android 13+ 可在系统设置里单独切换应用语言
    androidResources {
        generateLocaleConfig = true
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}
