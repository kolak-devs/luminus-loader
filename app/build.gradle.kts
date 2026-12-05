plugins {
    id("com.android.application")
}

android {
    namespace = "com.luminus.dsuloaderres"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.luminus.dsuloaderres"
        minSdk = 29
        targetSdk = 37
        versionCode = 2
        versionName = "2.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("com.google.android.material:material:1.13.0")
    testImplementation("junit:junit:4.13.2")
}
