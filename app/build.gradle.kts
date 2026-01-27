import java.util.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)

    kotlin("kapt")
    alias(libs.plugins.hilt)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.owlcode.generatorxml"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.owlcode.generatorxml"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val props = Properties()
        val localPropsFile = rootProject.file("local.properties")
        if (localPropsFile.exists()) {
            FileInputStream(localPropsFile).use { props.load(it) }
        }
        val iaEndpointProp = (props.getProperty("IA_ENDPOINT") ?: System.getenv("IA_ENDPOINT") ?: "https://api.openai.com/v1/chat/completions")
        val openAiKeyProp = (props.getProperty("OPENAI_API_KEY") ?: System.getenv("OPENAI_API_KEY") ?: "")

        buildConfigField("Boolean", "IA_ENABLED", "true")
        buildConfigField("String", "IA_ENDPOINT", "\"${iaEndpointProp}\"")
        buildConfigField("String", "OPENAI_API_KEY", "\"${openAiKeyProp}\"")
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        // Use BOM already declared in dependencies
        kotlinCompilerExtensionVersion = "1.4.3"
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)

    // Asegurar Material3 explícito (algunas configuraciones necesitan la coordenada explícita)
    implementation(libs.material3)

    // Navigation Compose (use catalog alias)
    implementation(libs.navigation.compose)

    // Hilt (use catalog alias)
    implementation(libs.hilt.android)
    kapt(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    implementation("org.yaml:snakeyaml:2.2")
    implementation("com.google.code.gson:gson:2.10.1")

    implementation("com.squareup.okhttp3:okhttp:4.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.11.0")
}