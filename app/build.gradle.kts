plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    // 使っているライブラリとライセンスを、ビルドのたびに集める（res/raw/aboutlibraries.json）。ライセンス画面が読む
    alias(libs.plugins.aboutlibraries)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

android {
    namespace = "me.m4sak1.wadachi"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "me.m4sak1.wadachi"
        minSdk = 31
        targetSdk = 37
        // 版は gradle.properties の appVersionName（-PappVersionName で上書きできる）。
        // versionCode は版から作る（docs/versioning.md）:
        //   正式版 1.2.3 → 1020399、試験版 1.2.3-4 → 1020304（試験版は同じ版の正式版より前。試験版の番号は 0〜98）。
        //   以前の決まり（1.2.3 → 10203。最後の試験版 0.1.11 → 111）より、1.0.0（1000099）以降はどれも大きい。
        val appVersion = (project.findProperty("appVersionName") as String?) ?: "0.0.0"
        val parts = appVersion.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val preNumber = appVersion.substringAfter('-', "").substringBefore('.').toIntOrNull()?.coerceIn(0, 98)
        versionCode = parts.getOrElse(0) { 0 } * 1_000_000 + parts.getOrElse(1) { 0 } * 10_000 + parts.getOrElse(2) { 0 } * 100 + (preNumber ?: 99)
        versionName = appVersion
    }

    signingConfigs {
        create("release") {
            // GitHub Actions が環境変数で渡す。手元のビルドでは未設定のまま（署名なし）。
            val keystorePath = System.getenv("WADACHI_KEYSTORE_PATH")
            if (keystorePath != null) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("WADACHI_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("WADACHI_KEY_ALIAS")
                keyPassword = System.getenv("WADACHI_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (System.getenv("WADACHI_KEYSTORE_PATH") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            // 画面の見た目を画像にして確かめるテスト（Robolectric）が、フォントや画像を読めるように
            isIncludeAndroidResources = true
            all {
                it.systemProperty("roborazzi.test.record", "true")
            }
        }
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.haze)
    implementation(libs.haze.blur)
    implementation(libs.aboutlibraries.core)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    testImplementation(libs.junit)
    testImplementation("org.json:json:20251224")
    // 見た目の確認（docs/screenshots.md）。お祝い・共有画像・記録の追加を PNG に描き出す
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
