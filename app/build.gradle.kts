import java.util.Properties

/** Secret de signature : variable d'environnement, sinon keystore.properties (non versionné), sinon null. */
val signingProps = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
}
fun secret(name: String): String? =
    System.getenv(name)?.takeIf { it.isNotBlank() } ?: signingProps.getProperty(name)?.takeIf { it.isNotBlank() }

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.ivanherboch.klemo"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ivanherboch.klemo"
        minSdk = 26
        targetSdk = 35
        versionCode = 79
        versionName = "0.61.0"
    }

    val storePath = secret("KLEMO_STORE_FILE")
    val hasReleaseKey = storePath != null &&
        secret("KLEMO_STORE_PASSWORD") != null &&
        secret("KLEMO_KEY_ALIAS") != null &&
        secret("KLEMO_KEY_PASSWORD") != null

    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                val f = file(storePath!!)
                storeFile = if (f.isAbsolute) f else rootProject.file(storePath)
                storePassword = secret("KLEMO_STORE_PASSWORD")
                keyAlias = secret("KLEMO_KEY_ALIAS")
                keyPassword = secret("KLEMO_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Repli sur la signature debug uniquement si aucun secret n'est présent (CI / compilation locale).
            signingConfig = if (hasReleaseKey) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // Klémo ne parle que français : les traductions des bibliothèques dans les autres langues ne servent à personne.
    androidResources {
        localeFilters += "fr"
        // La voix de Léo se lit par morceaux, directement dans l'APK : elle y reste telle quelle.
        noCompress += "bin"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        // Table de débogage des coroutines, inutile dans l'APK.
        resources.excludes += "DebugProbesKt.bin"
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        val shotDir = providers.environmentVariable("SHOT_DIR").orElse("").get()
        val robolectricRepoUrl =
            providers.gradleProperty("robolectric.dependency.repo.url")
                .orElse("https://maven-central.storage-download.googleapis.com/maven2")
                .get()
        unitTests.all {
            // Le journal de GitHub dit ainsi ce qu'un test attendait, et pas seulement à quelle ligne il a échoué.
            it.testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            // Un cœur reste libre pour la compilation. Chaque processus vit peu : inutile d'y optimiser le code à fond.
            it.maxParallelForks = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, 4)
            // Ce réglage ne réserve que 48 Mo au code compilé : trop peu pour tous nos écrans, un test échouait parfois (« Out of space in CodeCache »).
            it.jvmArgs("-XX:TieredStopAtLevel=1", "-XX:+UseSerialGC", "-XX:ReservedCodeCacheSize=256m")
            // Avec robolectric.properties : un seul Android simulé pour tous les tests, car chaque variante met plusieurs secondes à démarrer.
            it.systemProperty("robolectric.graphicsMode", "NATIVE")
            // SHOT_DIR=dossier enregistre les captures (voir Captures.kt) ; Gradle ne doit alors pas resservir un ancien résultat.
            it.inputs.property("captures", shotDir)
            if (shotDir.isNotEmpty()) {
                it.outputs.upToDateWhen { false }
                it.outputs.doNotCacheIf("les captures sont hors du projet") { true }
            }
            it.systemProperty("roborazzi.test.record", "true")
            it.systemProperty("robolectric.dependency.repo.url", robolectricRepoUrl)
        }
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

composeCompiler {
    stabilityConfigurationFiles.add(project.layout.projectDirectory.file("compose-stability.conf"))
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.core.splashscreen)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.datastore.preferences)
    implementation(libs.coroutines.android)
    // Connexion Google, pour la synchronisation entre les appareils d'une famille.
    implementation(libs.play.services.auth)
    implementation(libs.coroutines.play.services)

    testImplementation(libs.junit)
    testImplementation(libs.room.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.coroutines.test)
    // Icônes étendues : uniquement pour IconGeneratorTool (l'application embarque material-icons-core + KlemoIcons).
    testImplementation(libs.compose.material.icons.extended)
}
