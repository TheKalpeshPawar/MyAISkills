import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.myaiskills.cmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.data)
            implementation(projects.core.database)
            implementation(projects.core.handover)
            implementation(projects.core.model)
            implementation(projects.core.scan)
            implementation(projects.core.sync)
            implementation(projects.core.ui)
            implementation(projects.feature.itemdetail)
            implementation(projects.feature.library)
            implementation(projects.feature.sources)
            implementation(libs.kermit)
            implementation(libs.koin.core)
        }
        jvmMain.dependencies {
            implementation(libs.kotlinx.coroutines.swing)
        }
        jvmTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

compose.resources {
    packageOfResClass = "com.thekalpeshpawar.myaiskills.resources"
}

compose.desktop {
    application {
        mainClass = "com.thekalpeshpawar.myaiskills.MainKt"
        nativeDistributions {
            packageName = "MyAISkills"
            packageVersion = "1.0.0"
            description = "See the AI skills, agents, commands, plugins and hooks on your computer"
            vendor = "Kalpesh Pawar"
            licenseFile.set(rootProject.file("LICENSE"))
            targetFormats(TargetFormat.Deb, TargetFormat.Exe, TargetFormat.Dmg)
            modules("java.instrument", "jdk.security.auth", "jdk.unsupported")
            linux {
                iconFile.set(file("src/commonMain/composeResources/drawable/app_icon.png"))
                shortcut = true
                menuGroup = "Development"
            }
            windows {
                iconFile.set(file("icons/app-icon.ico"))
                upgradeUuid = "89955b94-161a-4af3-847a-2d06b0b9cde8"
                perUserInstall = true
                installationPath = "Programs\\MyAISkills"
                menu = true
            }
            macOS {
                iconFile.set(file("icons/app-icon.icns"))
                bundleID = "com.thekalpeshpawar.myaiskills"
            }
        }
    }
}
