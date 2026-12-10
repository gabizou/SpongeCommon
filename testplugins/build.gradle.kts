plugins {
    alias(libs.plugins.blossom)
}

val apiVersion: String by project
val minecraftVersion: String by project

dependencies {
    annotationProcessor(implementation("org.spongepowered:spongeapi:$apiVersion")!!)
    implementation("org.spongepowered:spongeapi-content-shared:$apiVersion")
    implementation("org.spongepowered:spongeapi-content:$minecraftVersion-$apiVersion")
}

sourceSets {
    main {
        blossom.resources {
            property("apiVersion", apiVersion.replace("-SNAPSHOT", ""))
            property("description", description.toString())
        }
    }
}
