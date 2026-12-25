plugins { id("com.android.application") }

android {
    namespace = "nextapps.weather"
    compileSdk = 36
    testBuildType = "release"
    defaultConfig {
        applicationId = "nextapps.weather"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":shared"))
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
}
