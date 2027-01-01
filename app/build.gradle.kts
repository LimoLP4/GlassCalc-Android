import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.util.Locale

fun normalizeSha256Fingerprint(raw: String?): String? {
  val cleaned = raw?.replace(":", "")?.replace(" ", "")?.trim()?.uppercase(Locale.ROOT)
  return cleaned?.takeIf { it.length == 64 && it.all { ch -> ch in '0'..'9' || ch in 'A'..'F' } }
}

fun extractKeystoreCertSha256(
  keystoreFile: File,
  storePassword: String?,
  keyAlias: String?,
  storeType: String? = null
): String? {
  if (!keystoreFile.exists() || !keystoreFile.isFile) return null
  val passwordChars = (storePassword ?: "").toCharArray()
  return try {
    val ks = runCatching {
      if (!storeType.isNullOrBlank()) {
        KeyStore.getInstance(storeType).apply {
          keystoreFile.inputStream().use { load(it, passwordChars) }
        }
      } else {
        KeyStore.getInstance(keystoreFile, passwordChars)
      }
    }.getOrNull() ?: return null

    val resolvedAlias = when {
      !keyAlias.isNullOrBlank() && ks.containsAlias(keyAlias) -> keyAlias
      !keyAlias.isNullOrBlank() -> ks.aliases().toList().firstOrNull { it.equals(keyAlias, ignoreCase = true) }
      else -> ks.aliases().toList().firstOrNull()
    } ?: return null

    val cert = ks.getCertificate(resolvedAlias) ?: return null
    val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
    digest.joinToString("") { "%02X".format(it) }
  } finally {
    passwordChars.fill('\u0000')
  }
}

val defaultDebugCertSha256 = "8D3617F3520ADBEA7DC3C9A0C59B338361245CA8D7306B82570D20FB237E48A3"
val injectedStorePathProp = providers.gradleProperty("android.injected.signing.store.file").orNull
val injectedStorePasswordProp = providers.gradleProperty("android.injected.signing.store.password").orNull
val injectedKeyAliasProp = providers.gradleProperty("android.injected.signing.key.alias").orNull
val injectedStoreTypeProp = providers.gradleProperty("android.injected.signing.store.type").orNull
val envKeystorePathProp = providers.environmentVariable("KEYSTORE_PATH").orNull
val envStorePasswordProp = providers.environmentVariable("STORE_PASSWORD").orNull
val envKeyAliasProp = providers.environmentVariable("KEY_ALIAS").orNull
val explicitReleaseSha256 = normalizeSha256Fingerprint(
  providers.gradleProperty("releaseCertSha256").orNull
    ?: providers.environmentVariable("RELEASE_CERT_SHA256").orNull
)

val releaseCertSha256Extracted: String? = explicitReleaseSha256
  ?: injectedStorePathProp?.let { path ->
    extractKeystoreCertSha256(
      keystoreFile = file(path),
      storePassword = injectedStorePasswordProp,
      keyAlias = injectedKeyAliasProp,
      storeType = injectedStoreTypeProp
    )
  }
  ?: run {
    val fallbackPath = envKeystorePathProp ?: "${rootDir}/my-upload-key.jks"
    extractKeystoreCertSha256(
      keystoreFile = file(fallbackPath),
      storePassword = envStorePasswordProp,
      keyAlias = envKeyAliasProp ?: "upload"
    )
  }

val resolvedReleaseCertSha256: String = releaseCertSha256Extracted ?: defaultDebugCertSha256

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
  alias(libs.plugins.oss.licenses)
}

android {
  namespace = "com.limonatalp4.glasscalcproject"
  compileSdk = 37
  buildToolsVersion = "37.0.0"

  defaultConfig {
    applicationId = "com.limonatalp4.glasscalcproject"
    minSdk = 26
    targetSdk = 37
    versionCode = 27
    versionName = "1.4.4"

    buildConfigField("String", "RELEASE_CERT_SHA256", "\"$defaultDebugCertSha256\"")

    ndk {
      abiFilters += listOf("arm64-v8a", "armeabi-v7a")
    }

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val customPath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      val customFile = file(customPath)
      if (customFile.exists()) {
        storeFile = customFile
        storePassword = System.getenv("STORE_PASSWORD") ?: "android"
        keyAlias = System.getenv("KEY_ALIAS") ?: "upload"
        keyPassword = System.getenv("KEY_PASSWORD") ?: "android"
      } else {
        storeFile = file("${rootDir}/debug.keystore")
        storePassword = "android"
        keyAlias = "androiddebugkey"
        keyPassword = "android"
      }
      enableV1Signing = true
      enableV2Signing = true
      enableV3Signing = true
      enableV4Signing = true
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
      enableV1Signing = true
      enableV2Signing = true
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      buildConfigField("String", "RELEASE_CERT_SHA256", "\"$resolvedReleaseCertSha256\"")
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  packaging {
    jniLibs {
      useLegacyPackaging = false
    }
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Optimized dependencies for GlassCalc
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material3.adaptive)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.lifecycle.process)
  implementation(libs.liquid.glass)
  implementation(libs.mxparser)
  implementation(libs.play.services.oss.licenses)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.androidx.appcompat)
  implementation(libs.retrofit)
  implementation(libs.converter.moshi)
  implementation(libs.okhttp)
  implementation(libs.moshi.kotlin)
  ksp(libs.moshi.kotlin.codegen)
  implementation(libs.androidx.glance.appwidget)
  implementation(libs.androidx.glance.material3)
  implementation(libs.coil.compose)
  implementation(libs.androidx.palette.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)
  implementation(libs.android.database.sqlcipher)
  implementation(libs.androidx.sqlite.ktx)
  implementation(libs.androidx.work.runtime.ktx)
  ksp(libs.androidx.room.compiler)

  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
}

val releaseKeystorePathForCheck = injectedStorePathProp
    ?: envKeystorePathProp
    ?: "${rootDir}/my-upload-key.jks"
val releaseKeystoreExistsForCheck = file(releaseKeystorePathForCheck).exists()
val strictReleaseSigningForCheck =
    (providers.gradleProperty("strictReleaseSigning").orNull?.toBoolean() == true) ||
        (providers.environmentVariable("STRICT_RELEASE_SIGNING").orNull.equals("true", ignoreCase = true))
val targetModulePrefix = if (path == ":") ":" else "$path:"
val buildLogger = logger

gradle.taskGraph.whenReady {
    val isReleaseBuildRequested = allTasks.any { task ->
        task.path.startsWith(targetModulePrefix) &&
            task.name.contains("Release", ignoreCase = true) &&
            (task.name.startsWith("assemble") ||
                task.name.startsWith("bundle") ||
                task.name.startsWith("package") ||
                task.name.startsWith("sign"))
    }
    if (isReleaseBuildRequested && !releaseKeystoreExistsForCheck) {
        val warningMessage =
            "SECURITY WARNING: Release build requested, but release keystore '$releaseKeystorePathForCheck' is missing! " +
                "Falling back to debug.keystore is unsafe for public distribution. " +
                "Provide my-upload-key.jks / KEYSTORE_PATH and verify certificates with: " +
                "apksigner verify --print-certs <apk>"
        if (strictReleaseSigningForCheck) {
            throw GradleException(warningMessage)
        } else {
            buildLogger.error("========================================================================")
            buildLogger.error(warningMessage)
            buildLogger.error("========================================================================")
        }
    } else if (
        isReleaseBuildRequested &&
        releaseKeystoreExistsForCheck &&
        injectedStorePathProp == null &&
        (envStorePasswordProp.isNullOrBlank() || providers.environmentVariable("KEY_PASSWORD").orNull.isNullOrBlank())
    ) {
        throw GradleException(
            "SECURITY ERROR: Release keystore '$releaseKeystorePathForCheck' exists, " +
                "but STORE_PASSWORD and/or KEY_PASSWORD environment variables are missing. " +
                "Refusing to fall back to the default password for release signing."
        )
    } else if (
        isReleaseBuildRequested &&
        releaseKeystoreExistsForCheck &&
        explicitReleaseSha256 == null &&
        releaseCertSha256Extracted == null
    ) {
        throw GradleException(
            "SECURITY ERROR: Release keystore '$releaseKeystorePathForCheck' exists, " +
                "but its SHA-256 certificate fingerprint could not be extracted. " +
                "Refusing to fall back to the debug certificate fingerprint for RELEASE_CERT_SHA256. " +
                "Verify store password and key alias, or pass -PreleaseCertSha256=<SHA256>."
        )
    }
}

