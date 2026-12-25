plugins { id("com.android.application") }

android {
    namespace = "nextapps.rotation"
    compileSdk = 36
    testBuildType = "release"
    defaultConfig {
        applicationId = "nextapps.rotation"
        minSdk = 26
        targetSdk = 36
        versionCode = 5
        versionName = "4.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies { testImplementation("junit:junit:4.13.2") }
