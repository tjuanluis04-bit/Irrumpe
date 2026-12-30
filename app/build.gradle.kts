plugins {
    id("com.android.application")
}

android {
    namespace = "com.irrumpe.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.irrumpe.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        // Clave de depuración fija: así cada APK de CI se instala encima del anterior.
        // Es pública a propósito; no la uses para publicar.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
