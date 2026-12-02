import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val local = Properties().apply { rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }
fun secret(k: String) = local.getProperty(k).orEmpty()

android {
    namespace = "com.example.dapp"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.dapp"   // change with tools/rename.sh BEFORE your first release
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "MAINNET_RPC", "\"${secret("mainnet.rpcUrl")}\"")
        buildConfigField("String", "WEBSITE", "\"${secret("dapp.website").ifBlank { "https://example.com" }}\"")
        buildConfigField("boolean", "STORE", "false")
        manifestPlaceholders["cleartext"] = "true"   // localnet only
    }

    signingConfigs.create("store") {
        if (secret("store.file").isNotBlank()) storeFile = file(secret("store.file"))
        storePassword = secret("store.password"); keyAlias = secret("key.alias"); keyPassword = secret("key.password")
    }

    buildTypes {
        // Everyday build: debug key, localnet and devnet.
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
        // dApp Store build: your key, mainnet only, no plain HTTP. Unsigned until the key exists.
        create("store") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            buildConfigField("boolean", "STORE", "true")
            manifestPlaceholders["cleartext"] = "false"
            signingConfig = if (secret("store.file").isNotBlank()) signingConfigs.getByName("store") else null
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    testOptions { unitTests.isReturnDefaultValues = true }
}

// A store build with no RPC or a placeholder site would be broken for users, so stop early.
if (gradle.startParameter.taskNames.any { it.contains("Store") }) {
    require(secret("mainnet.rpcUrl").startsWith("https://")) { "Set mainnet.rpcUrl in local.properties before a store build." }
    require(secret("dapp.website").startsWith("https://")) { "Set dapp.website in local.properties before a store build." }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.19.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("com.solanamobile:mobile-wallet-adapter-clientlib:2.2.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")   // the real one: Android's is empty in unit tests
}
