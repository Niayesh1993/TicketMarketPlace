plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
    id("com.apollographql.apollo")
    id("jacoco")
}

jacoco {
    toolVersion = "0.8.12"
}

android {
    namespace = "com.example.ticketmarketplace"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.ticketmarketplace"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}

// Apollo Kotlin code generation. The schema file below is NOT included in
// this zip — see SETUP.md for the one command you need to run against your
// locally running backend before this project will compile.
apollo {
    service("ticketMarketplace") {
        packageName.set("com.example.ticketmarketplace.graphql")
        schemaFile.set(file("src/main/graphql/com/example/ticketmarketplace/schema.json"))
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("com.google.android.material:material:1.12.0")

    // Dependency injection
    implementation("com.google.dagger:hilt-android:2.52")
    ksp("com.google.dagger:hilt-android-compiler:2.52")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    // GraphQL client
    implementation("com.apollographql.apollo:apollo-runtime:4.0.1")

    // Image loading for event/venue photos served by the backend
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Barcode encoding for wallet tickets (EAN-13). Just the encoding core,
    // not zxing-android-embedded — that pulls in a whole camera-scanning UI
    // we don't need since this app only ever displays a barcode, never reads one.
    implementation("com.google.zxing:core:3.5.3")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    testImplementation("io.mockk:mockk:1.13.12")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}

// Coverage for the app's logic layer (repositories + ViewModels) — excludes
// Compose UI, Apollo/Hilt generated code, DI modules, and the Application/
// Activity classes, none of which unit tests meaningfully exercise.
val logicCoverageIncludes = listOf(
    "**/data/repository/**",
    "**/ui/**/*ViewModel.class"
)

tasks.register<JacocoReport>("jacocoLogicCoverageReport") {
    dependsOn("testDebugUnitTest")

    reports {
        xml.required.set(true)
        html.required.set(true)
    }

    val kotlinClasses = fileTree("${layout.buildDirectory.get()}/tmp/kotlin-classes/debug") {
        include(logicCoverageIncludes)
    }
    classDirectories.setFrom(kotlinClasses)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(fileTree(layout.buildDirectory.get()) {
        include("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec", "jacoco/testDebugUnitTest.exec")
    })
}
