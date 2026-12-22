import java.util.Properties

plugins {
    id("com.android.application")
}

// ---------------------------------------------------------------------------------------------
// Release signing: the "upload key" Google Play expects on every app bundle.
// The four values come from keystore.properties in the project root (never committed; see
// keystore.properties.example) or, on a build server, from the UPLOAD_* environment variables.
// Without them, debug builds work as usual and release builds come out unsigned.
// ---------------------------------------------------------------------------------------------
val keystoreProperties = Properties()
val keystorePropertiesFile = rootProject.file("keystore.properties")
if (keystorePropertiesFile.exists()) {
    keystorePropertiesFile.inputStream().use { keystoreProperties.load(it) }
}

fun signingValue(name: String, environmentName: String): String? =
    keystoreProperties.getProperty(name) ?: System.getenv(environmentName)

val uploadStoreFile = signingValue("storeFile", "UPLOAD_KEYSTORE_FILE")
val uploadStorePassword = signingValue("storePassword", "UPLOAD_KEYSTORE_PASSWORD")
val uploadKeyAlias = signingValue("keyAlias", "UPLOAD_KEY_ALIAS")
val uploadKeyPassword = signingValue("keyPassword", "UPLOAD_KEY_PASSWORD")
val hasUploadKey = !uploadStoreFile.isNullOrBlank()

// Android Studio's "Generate Signed App Bundle" wizard passes its own keystore this way.
val signedByAndroidStudio = project.hasProperty("android.injected.signing.store.file")
val releaseRequested = gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) }
if (releaseRequested && !hasUploadKey && !signedByAndroidStudio) {
    logger.warn(
        "VelRep: no upload key configured (keystore.properties is missing), so this release " +
            "build will be UNSIGNED and Google Play will reject it. See README.md, \"Google Play\"."
    )
}

android {
    namespace = "cy.ionescu.velrep"
    compileSdk = 36

    defaultConfig {
        applicationId = "cy.ionescu.velrep"
        minSdk = 26
        targetSdk = 36
        // Google Play needs a higher versionCode for every upload: change it here,
        // or pass it on the command line: ./gradlew bundleRelease -PversionCode=2 -PversionName=1.1
        versionCode = (project.findProperty("versionCode") as String?)?.toInt() ?: 1
        versionName = (project.findProperty("versionName") as String?) ?: "1.0"
    }

    signingConfigs {
        if (hasUploadKey) {
            create("release") {
                storeFile = rootProject.file(uploadStoreFile!!)
                storePassword = uploadStorePassword
                keyAlias = uploadKeyAlias
                keyPassword = uploadKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (hasUploadKey) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        // Release builds run a lint pass; report what it finds without blocking the bundle.
        abortOnError = false
    }
}

// No dependencies: the app uses only the Android framework (SQLite, Canvas, PdfDocument).
