plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id ("kotlin-kapt") // <- Add this line
    id ("kotlin-parcelize")

    id("org.jetbrains.kotlin.plugin.serialization") version "2.0.21"

    id("com.google.gms.google-services")

}

android {
    namespace = "com.netratechnosys.eventhive"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.netratechnosys.eventhive"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.googleid)
    implementation(libs.androidx.animation.core.android)
    implementation(libs.androidx.ui.graphics.android)
    implementation(libs.androidx.foundation.android)
    implementation(libs.androidx.core.i18n)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    //sdp
    implementation("com.intuit.sdp:sdp-android:1.1.1")

    //supabase

    // Supabase Kotlin
    implementation("io.github.jan-tennert.supabase:postgrest-kt:2.5.1")
//    implementation("io.github.jan-tennert.supabase:supabase-kt:1.4.7")
    implementation("io.github.jan-tennert.supabase:supabase-kt:2.5.1")
    implementation("com.google.android.gms:play-services-auth:20.7.0")
    implementation("io.github.jan-tennert.supabase:storage-kt:2.4.0")
    implementation("io.github.jan-tennert.supabase:realtime-kt:2.4.1")
    implementation("io.github.jan-tennert.supabase:auth-kt:2.4.0")


    implementation(platform(libs.supabase.bom))
    implementation(libs.auth.kt)

    implementation(libs.ktor.client.okhttp)


//    implementation("io.github.jan-tennert.supabase:auth-kt:2.4.0")

    implementation("de.hdodenhof:circleimageview:3.1.0")

    // Ktor for Android1
//    implementation("io.ktor:ktor-client-android:2.3.5")
//    implementation("io.ktor:ktor-client-content-negotiation:2.3.5")
//    implementation("io.ktor:ktor-serialization-kotlinx-json:2.3.5")

    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.0")

    // Lifecycle + Coroutines
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    implementation("com.squareup.okhttp3:okhttp:4.11.0")

    //filter
    implementation("com.google.android.flexbox:flexbox:3.0.0")

    implementation ("com.prolificinteractive:material-calendarview:1.4.3")

    //gson
    implementation("com.google.code.gson:gson:2.10.1")

    implementation(project(":lib"))

    //image slider
    implementation("com.google.android.material:material:1.11.0") // Material Components
    implementation("androidx.viewpager2:viewpager2:1.1.0") // ViewPager2
    implementation("com.github.bumptech.glide:glide:4.16.0") // Glide for image loading
    kapt ("com.github.bumptech.glide:compiler:4.16.0")

    implementation(platform("com.google.firebase:firebase-bom:34.8.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-messaging")

//    implementation("io.ktor:ktor-client-http-timeout:2.3.5")

    //for image load
    implementation ("io.coil-kt:coil:2.4.0" )// for image loading

    implementation ("com.razorpay:checkout:1.6.41") // check latest version

}