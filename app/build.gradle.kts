import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
	alias(libs.plugins.android.application)
	alias(libs.plugins.kotlin.android)
	alias(libs.plugins.kotlin.compose)
	alias(libs.plugins.roborazzi)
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
				keyAlias = System.getenv("KEY_ALIAS")?.ifBlank { null } ?: "cube"
				keyPassword = System.getenv("KEY_PASSWORD")?.ifBlank { null } ?: storePassword
			}
		}
	}

	buildTypes {
		release {
			isMinifyEnabled = true
			isShrinkResources = true
			proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
			signingConfig = signingConfigs.getByName(if (keystore != null) "release" else "debug")
			// one phone, one ABI: the other three copies of the native path library go
			ndk { abiFilters += "arm64-v8a" }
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
		// The newer Compose BOM, activity and core need AGP 9 and SDK 37; see libs.versions.toml.
		disable += listOf("GradleDependency", "AndroidGradlePluginVersion", "OldTargetApi")
		// built for one arm64 phone, never for ChromeOS
		disable += "ChromeOsAbiSupport"
		warningsAsErrors = true
		abortOnError = true
	}
	packaging {
		// Kotlin's metadata for reflection, which nothing here uses
		resources.excludes += listOf("kotlin/**", "META-INF/*.version", "DebugProbesKt.bin")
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
	compilerOptions {
		jvmTarget.set(JvmTarget.JVM_17)
		allWarningsAsErrors.set(true)
	}
}

composeCompiler {
	// the mapping task breaks the configuration cache, and nothing reads the file
	includeComposeMappingFile.set(false)
}

dependencies {
	implementation(platform(libs.compose.bom))
	implementation(libs.compose.ui)
	implementation(libs.compose.foundation)
	implementation(libs.activity.compose)
	implementation(libs.core.ktx)
	// Installs the baseline profiles (Compose's and ours) on a sideloaded APK, where no
	// store does it: Compose then starts compiled instead of interpreted. A few KB.
	implementation(libs.profileinstaller)

	testImplementation(libs.junit)
	testImplementation(libs.coroutines.test)
	testImplementation(libs.robolectric)
	testImplementation(libs.roborazzi)
	testImplementation(libs.roborazzi.compose)
	testImplementation(platform(libs.compose.bom))
	testImplementation(libs.compose.ui.test.junit4)
	debugImplementation(libs.compose.ui.test.manifest)
}
