dependencies {
    implementation(apiLibs.gson)
}

plugins {
    `java-library`
}

tasks {
    jar {
        manifest {
            attributes("Automatic-Module-Name" to "sponge.library_manager")
        }
    }
}
