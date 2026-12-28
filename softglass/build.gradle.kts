import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    `maven-publish`
}

android {
    namespace = "btm.m.softglass"
    compileSdk = 36

    defaultConfig {
        minSdk = 21
        consumerProguardFiles("consumer-rules.pro")
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    lint {
        abortOnError = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.ui.graphics)
    api(libs.androidx.compose.foundation)
    implementation(libs.androidx.annotation)

    testImplementation(libs.junit)
}

afterEvaluate {
    publishing {
        publications {
            register<MavenPublication>("release") {
                from(components["release"])
                groupId = findProperty("group")?.toString()?.takeIf { it.isNotBlank() && it != "SoftGlass" }
                    ?: "com.github.ColdP"
                artifactId = "softglass"
                version = findProperty("version")?.toString()?.takeIf { it.isNotBlank() && it != "unspecified" }
                    ?: "1.0.0"

                pom {
                    name.set("SoftGlass")
                    description.set("HyperOS 4 Soft Glass (MiGlass) material library for Android Jetpack Compose.")
                    url.set("https://github.com/ColdP/SoftGlass")

                    licenses {
                        license {
                            name.set("MIT License")
                            url.set("https://opensource.org/licenses/MIT")
                        }
                    }

                    developers {
                        developer {
                            id.set("btm_m")
                            name.set("btm_m")
                            email.set("coldp@foxmail.com")
                        }
                    }

                    scm {
                        connection.set("scm:git:git://github.com/ColdP/SoftGlass.git")
                        developerConnection.set("scm:git:ssh://github.com/ColdP/SoftGlass.git")
                        url.set("https://github.com/ColdP/SoftGlass")
                    }
                }
            }
        }
    }
}
