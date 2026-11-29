plugins {
    `java-library`
    id("org.gradlex.extra-java-module-info")
    alias(libs.plugins.spongeGradle.convention)
    alias(libs.plugins.indra.publishing)
}

val contentVersion: String by project
val javaTarget: String by project
val organization: String by project
val projectUrl: String by project

version = contentVersion
description = "Minecraft-provided catalogs for SpongeAPI, versioned alongside Minecraft"

dependencies {
    api(project(":"))
}

indra {
    javaVersions {
        target(javaTarget.toInt())
    }
    configurePublications {
        artifactId = "spongeapi-content"
    }
}

spongeConvention {
    repository("SpongeAPI") {
        ci(true)
        publishing(true)
    }
    mitLicense()
    licenseParameters {
        this["name"] = "SpongeAPI"
        this["organization"] = organization
        this["url"] = projectUrl
    }
}

extraJavaModuleInfo {
    deriveAutomaticModuleNamesFromFileNames = true
    failOnMissingModuleInfo = false
}

base {
    archivesName = "spongeapi-content"
}

// Content defines events too (they reference content types); they get their own generated factory.
val generatedEventSourcesDir = project.file("src/main/generated")
sourceSets.main { java.srcDirs(generatedEventSourcesDir) }
dependencies {
    annotationProcessor(libs.eventImplGen.processor)
}
tasks.compileJava {
    options.generatedSourceOutputDirectory = generatedEventSourcesDir
    options.compilerArgs.addAll(listOf(
        "-AeventGenInclusiveFolders=org/spongepowered/api/content/event",
        "-AeventGenExclusiveFolders=org/spongepowered/api/content/event/cause,org/spongepowered/api/content/event/cause/entity/damage",
        "-AeventGenFactory=org.spongepowered.api.content.event.SpongeContentEventFactory",
    ))
}
tasks.sourcesJar { dependsOn(tasks.compileJava) }
tasks.named("spotlessJava") { dependsOn(tasks.compileJava) }

spotless {
    java {
        target("src/main/java/**/*.java")
        targetExclude("src/main/generated/**/*.java")
    }
}
