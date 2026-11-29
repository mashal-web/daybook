plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val releaseKeystorePath = providers.environmentVariable("DAYBOOK_RELEASE_KEYSTORE_PATH").orNull

android {
    namespace = "com.mashal.daybook"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mashal.daybook"
        minSdk = 26
        targetSdk = 36
        versionCode = providers.gradleProperty("daybookVersionCode").orNull?.toIntOrNull() ?: 1
        versionName = providers.gradleProperty("daybookVersionName").orNull ?: "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
    }

    signingConfigs {
        create("release") {
            storeFile = releaseKeystorePath?.let { project.file(it) }
            storePassword = providers.environmentVariable("DAYBOOK_RELEASE_STORE_PASSWORD").orNull
            keyAlias = providers.environmentVariable("DAYBOOK_RELEASE_KEY_ALIAS").orNull
            keyPassword = providers.environmentVariable("DAYBOOK_RELEASE_KEY_PASSWORD").orNull
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            if (releaseKeystorePath != null) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.04.01"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("com.batoulapps.adhan:adhan2:0.0.7")

    testImplementation("junit:junit:4.13.2")

    androidTestImplementation(platform("androidx.compose:compose-bom:2026.04.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
