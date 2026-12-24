plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.keuangan.bulanan"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.keuangan.bulanan"
        minSdk = 26
        targetSdk = 35
        versionCode = 31
        versionName = "3.10"
    }

    val p12File = file("finansialku-signing.p12")

    signingConfigs {
        if (p12File.exists()) {
            create("finansialku") {
                storeFile = p12File
                storePassword = "finansialku_key"
                keyAlias = "finansialku"
                keyPassword = "finansialku_key"
                storeType = "PKCS12"
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    buildTypes {
        debug {
            if (p12File.exists()) {
                signingConfig = signingConfigs.getByName("finansialku")
            }
        }
        release {
            if (p12File.exists()) {
                signingConfig = signingConfigs.getByName("finansialku")
            }
            isMinifyEnabled = false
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

    applicationVariants.all {
        val variant = this
        outputs.all {
            val output = this as com.android.build.gradle.internal.api.BaseVariantOutputImpl
            output.outputFileName = "Finansialku-v${variant.versionName}.apk"
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Google Sign-In
    implementation("com.google.android.gms:play-services-auth:21.2.0")
}
