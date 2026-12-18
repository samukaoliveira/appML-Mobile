import java.net.URI

plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.appml"
    compileSdk = 35

    buildFeatures {
        buildConfig = true
    }
    defaultConfig {
        val webUrl = providers.gradleProperty("appmlWebUrl").orElse("").get()
        if (webUrl.isNotEmpty()) {
            val uri = URI(webUrl)
            require(uri.scheme == "https" && uri.host != null && uri.rawUserInfo == null &&
                uri.rawQuery == null && uri.rawFragment == null && webUrl.endsWith("/")) {
                "appmlWebUrl deve ser uma URL HTTPS válida terminada em /"
            }
        }
        val apiUrl = providers.gradleProperty("appmlApiUrl").orElse(
            if (webUrl.isEmpty()) "https://localhost/api/" else webUrl + "api/"
        ).get()
        val apiUri = URI(apiUrl)
        require(apiUri.scheme == "https" && apiUri.host != null && apiUri.rawUserInfo == null &&
            apiUri.rawQuery == null && apiUri.rawFragment == null && apiUrl.endsWith("/")) {
            "appmlApiUrl deve ser uma URL HTTPS válida terminada em /"
        }
        buildConfigField("String", "WEB_BASE_URL", "\"$webUrl\"")
        buildConfigField("String", "API_BASE_URL", "\"$apiUrl\"")
        applicationId = "com.example.appml"
        minSdk = 24
        targetSdk = 35
        versionCode = providers.gradleProperty("appmlVersionCode").orElse("12").get().toInt()
        versionName = providers.gradleProperty("appmlVersionName").orElse("2.0.1").get()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

dependencies {

    // ANDROID BASE
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)

    // UI
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.gridlayout:gridlayout:1.0.0")
    implementation("androidx.cardview:cardview:1.0.0")

    // WORK MANAGER
    implementation(libs.work.runtime)

    // NETWORK
    implementation("com.google.code.gson:gson:2.10.1")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    implementation("com.squareup.okhttp3:okhttp:4.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.11.0")

    // 🔥 MEDIA3 (VERSÃO COMPATÍVEL)
    implementation("androidx.media3:media3-exoplayer:1.3.1")
    implementation("androidx.media3:media3-ui:1.3.1")
    implementation("androidx.media3:media3-session:1.3.1")

    // TESTES
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}