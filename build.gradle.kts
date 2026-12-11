// Diorama FTB Claims: an addon for Diorama (0.12.0 or later) on Forge 1.20.1.
// ./gradlew build  ->  build/libs/diorama-ftb-claims-<version>.jar
plugins {
	java
	id("net.neoforged.moddev.legacyforge") version "2.0.148"
}

version = property("mod_version") as String
group = "dev.leonardhm"
base.archivesName = "diorama-ftb-claims"

repositories {
	mavenCentral()
	maven("https://sunkenintime.github.io/diorama/maven") {
		name = "Diorama"
		content { includeGroup("dev.diorama") }
	}
}

legacyForge {
	version = "${property("minecraft_version")}-${property("forge_version")}"
	mods {
		register("diorama_ftb_claims") { sourceSet(sourceSets.main.get()) }
	}
	runs {
		register("client") {
			client()
		}
	}
}

dependencies {
	// The API is inside Diorama's own jar: compile against it, never pack it.
	compileOnly("dev.diorama:diorama-api:${property("diorama_api_version")}")
	compileOnly("org.jspecify:jspecify:1.0.0")
}

java {
	toolchain.languageVersion = JavaLanguageVersion.of(17)
}

tasks.withType<JavaCompile>().configureEach {
	options.release.set(17)
	options.encoding = "UTF-8"
}

tasks.named<ProcessResources>("processResources") {
	val props = mapOf("version" to project.version.toString())
	inputs.properties(props)
	filesMatching("META-INF/mods.toml") {
		expand(props)
	}
}

// Forge 1.20.1 leaves out a mod's assets (translations) unless the jar has a pack.mcmeta.
// 15 is 1.20.1's resource pack format.
val packMetadataDir = layout.buildDirectory.dir("generated/packmetadata")
val generatePackMetadata = tasks.register("generatePackMetadata") {
	val output = packMetadataDir
	outputs.dir(output)
	doLast {
		output.get().file("pack.mcmeta").asFile.apply {
			parentFile.mkdirs()
			writeText("{\"pack\": {\"description\": \"Diorama FTB Claims\", \"pack_format\": 15}}\n")
		}
	}
}
sourceSets.main.get().resources.srcDir(generatePackMetadata)
