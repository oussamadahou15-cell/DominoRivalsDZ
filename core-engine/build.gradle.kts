plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "dz.domino.engine"
    compileSdk = 35
    defaultConfig { minSdk = 24 }
}
dependencies { testImplementation("junit:junit:4.13.2") }
