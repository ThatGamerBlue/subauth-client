val minecraft_version: String = "26.4.1"
val supported_minecraft_versions: List<String> = listOf(minecraft_version)
val neoforge_version: String = "26.4.1.5-beta"

plugins {
    id("java")
    id("io.freefair.lombok") version "8.14"
    id("net.neoforged.moddev")
    id("com.modrinth.minotaur") version "2.+"
}

base {
    archivesName = "subauth-neoforge-$minecraft_version"
}

repositories {
    mavenCentral()
}

dependencies {
    compileOnly(project(":core"))
    jarJar(project(":core"))
    jarJar("org.java-websocket:Java-WebSocket:1.6.0")
    jarJar("com.googlecode.json-simple:json-simple:1.1.1")
}

java {
    if (!providers.gradleProperty("modernBuild").isPresent) {
        toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    }
}

neoForge {
    version = neoforge_version

    accessTransformers.from("src/main/resources/META-INF/accesstransformer.cfg")

    mods {
        create("subauth") {
            sourceSet(sourceSets.main.get())
        }
    }
}

val generateModMetadata: TaskProvider<ProcessResources> = tasks.register("generateModMetadata", ProcessResources::class.java) {
    val replaceProperties = mapOf(
        Pair("minecraft_version", minecraft_version),
        Pair("minecraft_version_range", "[$minecraft_version,)"),
        Pair("neo_version", neoforge_version),
        Pair("mod_id", "subauth"),
        Pair("mod_name", "SubAuth"),
        Pair("mod_license", "AGPL-3.0-only"),
        Pair("mod_version", version)
    )

    replaceProperties.forEach { (k, v) -> inputs.property(k, v) }
    expand(replaceProperties)
    from("src/main/templates")
    into("build/generateed/sources/modMetadata")
}

sourceSets.main {
    resources {
        srcDir("src/generated/resources")

        exclude("src/generated/**/.cache")
    }

    resources.srcDir(generateModMetadata)
}

neoForge.ideSyncTask(generateModMetadata)

tasks.jar {
    inputs.property("archivesName", project.base.archivesName)
}

var distJarTask: Task = tasks.register("distJar") {
    distJarTask = this
    dependsOn(tasks.build)
    outputs.file("${project.layout.buildDirectory.get()}/libs/${base.archivesName.get()}-${version}.jar")
}.get()

tasks.modrinth {
    dependsOn(distJarTask)
}

modrinth {
    token = System.getenv("MODRINTH_TOKEN")
    projectId = System.getenv("MODRINTH_PROJECT") ?: "subauth"
    versionName = "${project.version} Neoforge $minecraft_version"
    versionType = if ((project.version as String).contains("SNAPSHOT")) "beta" else "release"
    uploadFile = distJarTask.outputs.files.first()
    gameVersions.addAll(supported_minecraft_versions)
    loaders.addAll("neoforge")
}