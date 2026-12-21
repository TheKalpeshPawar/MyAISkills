plugins {
    `kotlin-dsl`
}

dependencies {
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.androidx.room.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "myaiskills.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("room") {
            id = "myaiskills.room"
            implementationClass = "RoomConventionPlugin"
        }
        register("cmpLibrary") {
            id = "myaiskills.cmp.library"
            implementationClass = "CmpLibraryConventionPlugin"
        }
        register("cmpFeature") {
            id = "myaiskills.cmp.feature"
            implementationClass = "CmpFeatureConventionPlugin"
        }
    }
}
