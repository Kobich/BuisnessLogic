plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.engboost.buisnesslogic.api"
    compileSdk {
        version = release(36) {
        }
    }

    defaultConfig {
        minSdk = 31
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    api(libs.kotlinx.coroutines.core)
}
