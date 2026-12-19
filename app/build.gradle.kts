plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.calendarweather.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.calendarweather.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 6
        versionName = "2.3"
    }

    signingConfigs {
        create("release") {
            // کلید امضای ثابت داخل مخزن: همه نسخه‌های جدید APK با همین یک کلید امضا می‌شوند
            // تا به‌روزرسانی‌ها بدون حذف نسخه قبلی، مستقیم روی آن نصب شوند
            storeFile = rootProject.file("keystore/app.keystore")
            storePassword = "calendarweather"
            keyAlias = "calendarweather"
            keyPassword = "calendarweather"
        }
    }

    buildTypes {
        release {
            // امضا با کلید ثابت → آپدیت بدون نیاز به حذف نسخه قبل نصب می‌شود
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.2")

    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    implementation("androidx.work:work-runtime-ktx:2.9.1")

    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
