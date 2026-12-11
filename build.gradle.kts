// Diorama Mods: Mixin addon for the ORIGINAL Diorama 0.13.0 on Forge 1.20.1.
// Put the original jar (diorama-0.13.0+forge-1.20.1.jar) in libs/ to compile against it, then:
//   ./gradlew build   ->   build/libs/diorama-mods-<version>.jar
plugins {
	java
	id("net.neoforged.moddev.legacyforge") version "2.0.148"
}

version = property("mod_version") as String
group = "dev.leonardhm"
base.archivesName = "diorama-mods"

repositories {
	mavenCentral()
}

legacyForge {
	version = "${property("minecraft_version")}-${property("forge_version")}"
	mods {
		register("diorama_mods") { sourceSet(sourceSets.main.get()) }
	}
}

mixin {
	add(sourceSets.main.get(), "diorama_mods.refmap.json")
	config("diorama_mods.mixins.json")
}

val dioramaJars = fileTree("libs") { include("*.jar") }

dependencies {
	annotationProcessor("org.spongepowered:mixin:0.8.5:processor")
	// Diorama's own jar: compiled against, never packed.
	compileOnly(dioramaJars)
	compileOnly("org.jspecify:jspecify:1.0.0")
}

tasks.register("checkDioramaJar") {
	doFirst {
		if (dioramaJars.isEmpty) {
			throw GradleException("Put the original Diorama jar (diorama-0.13.0+forge-1.20.1.jar) in the libs/ folder first.")
		}
	}
}
tasks.named("compileJava") { dependsOn("checkDioramaJar") }

java {
	toolchain.languageVersion = JavaLanguageVersion.of(17)
}

tasks.withType<JavaCompile>().configureEach {
	options.release.set(17)
	options.encoding = "UTF-8"
}

tasks.named<Jar>("jar") {
	manifest.attributes("MixinConfigs" to "diorama_mods.mixins.json")
}

tasks.named<ProcessResources>("processResources") {
	val props = mapOf("version" to project.version.toString())
	inputs.properties(props)
	filesMatching("META-INF/mods.toml") {
		expand(props)
	}
}

// Forge 1.20.1 leaves out a mod's assets (translations) unless the jar has a pack.mcmeta.
val packMetadataDir = layout.buildDirectory.dir("generated/packmetadata")
val generatePackMetadata = tasks.register("generatePackMetadata") {
	val output = packMetadataDir
	outputs.dir(output)
	doLast {
		output.get().file("pack.mcmeta").asFile.apply {
			parentFile.mkdirs()
			writeText("{\"pack\": {\"description\": \"Diorama Mods\", \"pack_format\": 15}}\n")
		}
	}
}
sourceSets.main.get().resources.srcDir(generatePackMetadata)
