import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
	id("com.android.application")
	id("org.jetbrains.kotlin.android")
	id("org.jetbrains.kotlin.plugin.compose")
	id("io.github.takahirom.roborazzi")
}

// Release signing comes from the environment (CI secrets, or scripts/build.sh with a
// local keystore). Without it the release build is signed with the debug key.
val keystore: String? = System.getenv("KEYSTORE_FILE")

android {
	namespace = "io.github.winerar.cube"
	compileSdk = 36

	defaultConfig {
		applicationId = "io.github.winerar.cube"
		minSdk = 33 // monochrome icon layers arrived in Android 13
		targetSdk = 36
		versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
		versionName = System.getenv("VERSION_NAME") ?: "0.1.0"
	}

	signingConfigs {
		create("release") {
			if (keystore != null) {
				storeFile = file(keystore)
				storePassword = System.getenv("KEYSTORE_PASSWORD")
				keyAlias = System.getenv("KEY_ALIAS")
				keyPassword = System.getenv("KEY_PASSWORD")
			}
		}
	}

	buildTypes {
		release {
			isMinifyEnabled = true
			isShrinkResources = true
			proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
			signingConfig = signingConfigs.getByName(if (keystore != null) "release" else "debug")
		}
	}

	compileOptions {
		sourceCompatibility = JavaVersion.VERSION_17
		targetCompatibility = JavaVersion.VERSION_17
	}
	buildFeatures {
		compose = true
		buildConfig = true
	}
	lint {
		// The newer Compose BOM, activity and core need AGP 9 and SDK 37; move all together.
		disable += "GradleDependency"
	}

	testOptions {
		// screenshots render on the JVM with Robolectric: no device, no emulator
		unitTests.isIncludeAndroidResources = true
	}
	androidResources {
		localeFilters += listOf("en", "es")
	}
}

kotlin {
	compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

composeCompiler {
	// the mapping task breaks the configuration cache, and nothing reads the file
	includeComposeMappingFile.set(false)
}

dependencies {
	implementation(platform("androidx.compose:compose-bom:2025.12.01"))
	implementation("androidx.compose.ui:ui")
	implementation("androidx.compose.foundation:foundation")
	implementation("androidx.activity:activity-compose:1.12.1")
	implementation("androidx.core:core-ktx:1.17.0")

	testImplementation("junit:junit:4.13.2")
	testImplementation("org.robolectric:robolectric:4.18.1")
	testImplementation("io.github.takahirom.roborazzi:roborazzi:1.82.0")
	testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.82.0")
	testImplementation("androidx.compose.ui:ui-test-junit4")
	debugImplementation("androidx.compose.ui:ui-test-manifest")
}
