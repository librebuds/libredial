// Emulator only: stands in for WhatsApp and Signal. Never install on a real phone.
plugins { id("com.android.application") }

android {
    namespace = "mock"
    compileSdk = 37
    defaultConfig { minSdk = 33; targetSdk = 37; versionCode = 1; versionName = "mock" }
    flavorDimensions += "app"
    productFlavors {
        create("whatsapp") { dimension = "app"; applicationId = "com.whatsapp" }
        create("signal") { dimension = "app"; applicationId = "org.thoughtcrime.securesms" }
    }
}
