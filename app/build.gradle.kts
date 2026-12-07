plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// AdMob (éditeur pub-7488746561313974, le même compte que les autres apps), application AdMob « Takbiss ».
// Un identifiant vide = la release affiche les annonces de TEST pour ce format (aucun revenu).
val ADMOB_APP_ID = "ca-app-pub-7488746561313974~4983760483"
val ADMOB_APP_OPEN_ID = "ca-app-pub-7488746561313974/8731433801"   // bloc « Ouverture d'application »
val ADMOB_BANNER_ID = "ca-app-pub-7488746561313974/5646105468"     // bloc « Bannière »
val ADMOB_TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
val ADMOB_TEST_BANNER_ID = "ca-app-pub-3940256099942544/9214589741"
val ADMOB_TEST_APP_OPEN_ID = "ca-app-pub-3940256099942544/9257395921"
android {
    namespace = "com.autoclicker.app"
    compileSdk = 36
    buildFeatures { buildConfig = true }

    defaultConfig {
        applicationId = "com.aymen.autoclics"   // définitif après le 1er envoi sur Google Play
        minSdk = 24          // dispatchGesture() existe depuis Android 7.0
        targetSdk = 36
        versionCode = 9
        versionName = "1.0.0"
        // Achat intégré « Takbiss » (version payante ; produit unique à créer dans la Play Console avec cet ID).
        buildConfigField("String", "PRO_PRODUCT_ID", "\"autoclics_takbiss\"")
    }
    // La signature release est fournie par scripts/build-vps.sh (clé dans ~/.autoclics/ sur le VPS).
    buildTypes {
        debug {
            // Les builds de développement affichent toujours les annonces de test de Google.
            manifestPlaceholders["admobAppId"] = ADMOB_TEST_APP_ID
            buildConfigField("String", "BANNER_AD_UNIT_ID", "\"$ADMOB_TEST_BANNER_ID\"")
            buildConfigField("String", "APP_OPEN_AD_UNIT_ID", "\"$ADMOB_TEST_APP_OPEN_ID\"")
        }
        release {
            manifestPlaceholders["admobAppId"] = ADMOB_APP_ID.ifEmpty { ADMOB_TEST_APP_ID }
            buildConfigField("String", "BANNER_AD_UNIT_ID", "\"${ADMOB_BANNER_ID.ifEmpty { ADMOB_TEST_BANNER_ID }}\"")
            buildConfigField("String", "APP_OPEN_AD_UNIT_ID", "\"${ADMOB_APP_OPEN_ID.ifEmpty { ADMOB_TEST_APP_OPEN_ID }}\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    implementation("com.google.android.gms:play-services-ads:25.5.0")
    implementation("com.google.android.ump:user-messaging-platform:3.2.0")
    implementation("com.android.billingclient:billing:8.3.0")

    // Captures du Play Store (play-store/README.md) : vrais écrans rendus par Robolectric.
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16.1")
}

// ./gradlew testDebugUnitTest --tests '*StoreImagesTest*' -PstoreImages : captures brutes du Play Store.
tasks.withType<Test>().configureEach {
    if (project.hasProperty("storeImages")) {
        systemProperty("storeImagesDir", rootProject.file("play-store/build/raw").absolutePath)
        outputs.upToDateWhen { false }
    }
    testLogging { showStandardStreams = true }
}
