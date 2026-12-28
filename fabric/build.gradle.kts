plugins {
    id("net.fabricmc.fabric-loom") version "1.20-SNAPSHOT"
}

val minecraftVersion = "26.3"
val loaderVersion = "0.20.1"
val fabricApiVersion = "0.170.0+26.3"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
}

// Libraries that must travel inside the mod jar: the shared core and a YAML reader.
val bundle: Configuration by configurations.creating
configurations.getByName("implementation").extendsFrom(bundle)

dependencies {
    add("minecraft", "com.mojang:minecraft:$minecraftVersion")
    add("implementation", "net.fabricmc:fabric-loader:$loaderVersion")
    add("implementation", "net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")

    bundle(project(":core"))
    bundle("org.yaml:snakeyaml:2.4")
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("fabric.mod.json") {
        expand("version" to project.version)
    }
}

tasks.jar {
    archiveBaseName = "foundation-cleanup-fabric"
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    // The lazy closure hides which tasks build the bundled jars, so declare them.
    dependsOn(bundle)
    from({
        bundle.map { if (it.isDirectory) it else zipTree(it) }
    })
    exclude("module-info.class", "META-INF/versions/**", "META-INF/MANIFEST.MF")
}
