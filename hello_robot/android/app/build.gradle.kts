plugins {
    id("com.android.application")
    // The Flutter Gradle Plugin must be applied after the Android and Kotlin Gradle plugins.
    id("dev.flutter.flutter-gradle-plugin")
}

android {
    namespace = "com.bagidea.hello_robot"
    compileSdk = flutter.compileSdkVersion
    ndkVersion = flutter.ndkVersion

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    defaultConfig {
        // TODO: Specify your own unique Application ID (https://developer.android.com/studio/build/application-id.html).
        applicationId = "com.bagidea.hello_robot"
        // You can update the following values to match your application needs.
        // For more information, see: https://flutter.dev/to/review-gradle-config.
        minSdk = 26 // RobotBasicSDK requires Android 8.1+
        targetSdk = flutter.targetSdkVersion
        versionCode = flutter.versionCode
        versionName = flutter.versionName
    }

    buildTypes {
        release {
            // TODO: Add your own signing config for the release build.
            // Signing with the debug keys for now, so `flutter run --release` works.
            signingConfig = signingConfigs.getByName("debug")
            // The PadBot SDK relies on reflection (protobuf-lite field lookup,
            // fastjson) which R8 obfuscation breaks ("Field uid_ not found"),
            // so ship release builds unminified.
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

flutter {
    source = "../.."
}

dependencies {
    // PadBot unified SDK — bundles RobotBasic/Navigation + speech/face/guide over gRPC.
    implementation("com.padbot.sdk:common:2.1.3-SNAPSHOT")
    // Needed to build RPCCommonIntent (protobuf-lite) for raw dispatchIntent calls.
    implementation("com.google.protobuf:protobuf-javalite:3.24.4")
}

// Always re-check the SNAPSHOT so we pick up server-side updates.
configurations.all {
    resolutionStrategy.cacheChangingModulesFor(0, "seconds")
}
