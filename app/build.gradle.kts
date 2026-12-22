plugins {
    id("com.android.application") version "8.9.2"
    id("org.jetbrains.kotlin.android") version "2.1.20"
}
android {
    namespace = "br.geoshift"
    compileSdk = 35
    defaultConfig {
        applicationId = "br.geoshift"
        minSdk = 29
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        targetSdk = 35
        versionCode = 6
        versionName = "1.0.5"
    }
    buildTypes { getByName("release") { signingConfig = signingConfigs.getByName("debug") } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
}
kotlin { jvmToolchain(17) }
dependencies {
    implementation("androidx.core:core:1.15.0")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    implementation("org.osmdroid:osmdroid-android:6.1.20")
    implementation("com.wireguard.android:tunnel:1.0.20230706")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("junit:junit:4.13.2")
}

val catalogDir = layout.buildDirectory.dir("generated/locations")
val sourceCities = layout.projectDirectory.dir("src/main/assets/br")
val packCities by tasks.registering {
    inputs.dir(sourceCities)
    outputs.dir(catalogDir)
    doLast {
        val rows = sourceCities.asFile.listFiles().orEmpty().filter { it.extension == "txt" }
            .sortedBy { it.name }
        check(rows.size == 5571)
        val out = catalogDir.get().file("br.txt").asFile
        out.parentFile.mkdirs()
        out.bufferedWriter().use { writer ->
            rows.forEach { city ->
                val row = city.readText().trim()
                val fields = row.split('|')
                check(fields.size == 3 && fields[0].toDouble() in -90.0..90.0 &&
                    fields[1].toDouble() in -180.0..180.0 && fields[2].isNotBlank())
                writer.appendLine(row)
            }
        }
    }
}
android.sourceSets.getByName("main").assets.setSrcDirs(listOf(catalogDir))
tasks.named("preBuild").configure { dependsOn(packCities) }
