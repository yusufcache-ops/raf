plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// GitHub Actions her derlemede sürüm numarasını artırır (çalıştırma numarası). Yerelde 1.
val buildNumber = (System.getenv("RAF_BUILD") ?: "1").toInt()
val updateRepo = (project.findProperty("raf.updateRepo") as String?) ?: "yusufcache-ops/raf"

android {
    namespace = "com.lexi.raf"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.lexi.raf"
        minSdk = 30 // "Tüm dosyalara erişim" izni Android 11 ile geldi
        targetSdk = 35
        versionCode = buildNumber
        versionName = "0.1.$buildNumber"
        buildConfigField("String", "UPDATE_REPO", "\"$updateRepo\"")
        // Yalnız 64 bit ARM (güncel tüm Samsung telefon ve tabletler): diğer işlemci türlerinin yerel kütüphaneleri APK'ya girmez
        ndk { abiFilters += "arm64-v8a" }
    }

    // Güncellemenin üzerine kurulabilmesi için her sürüm aynı anahtarla imzalanmalı.
    // Anahtar GitHub'da secret'tan gelir; yoksa (yerel derleme) debug anahtarı kullanılır.
    val keystorePath = System.getenv("RAF_KEYSTORE_PATH")
    signingConfigs {
        if (keystorePath != null) {
            create("raf") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("RAF_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RAF_KEY_ALIAS")
                keyPassword = System.getenv("RAF_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("raf") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions { unitTests.isReturnDefaultValues = true }
    packaging {
        resources.excludes += setOf("META-INF/versions/9/OSGI-INF/MANIFEST.MF", "META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*")
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.profileinstaller:profileinstaller:1.4.1") // Compose'un hazır profillerini kurulumda derler: daha hızlı açılış ve kaydırma
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("com.hierynomus:smbj:0.13.0")        // SMB2/3 (Windows paylaşımları)
    implementation("commons-net:commons-net:3.11.1")    // FTP
    implementation("com.rapid7.client:dcerpc:0.12.13")  // SMB paylaşım listesi
    implementation("com.github.junrar:junrar:8.1.2")    // RAR açma (RAR4 ve RAR5)
    implementation("org.apache.commons:commons-compress:1.27.1") // 7Z açma
    implementation("net.lingala.zip4j:zip4j:2.11.5")    // şifreli ZIP açma
    implementation("org.tukaani:xz:1.10")               // 7Z içindeki LZMA
    implementation("com.google.zxing:core:3.5.3")       // Wi-Fi ile gönderme için QR kod
    // Android/data erişimi: kablosuz ADB. BouncyCastle'ın jdk15to18 kopyası smbj'nin jdk18on'uyla çakışır, onu kullanırız
    implementation("com.github.MuntashirAkon:libadb-android:3.1.1") { exclude(group = "org.bouncycastle", module = "bcprov-jdk15to18") }
    implementation("org.bouncycastle:bcprov-jdk18on:1.81")
    implementation("org.bouncycastle:bcpkix-jdk18on:1.81")           // ADB anahtarı için sertifika
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.mockftpserver:MockFtpServer:3.1.0") // FTP kodunu sahte sunucuya karşı dener; APK'ya girmez
    testImplementation("org.json:json:20240303") // birim testlerinde gerçek JSON ayrıştırma
}
