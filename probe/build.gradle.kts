plugins { id("com.android.application") version "8.9.2" }
android {
    namespace = "br.geoshift.probe"
    compileSdk = 35
    defaultConfig {
        applicationId = "br.geoshift.probe"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}
