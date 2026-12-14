// NeoForge 1.21.1. Compiles against the original Diorama jar for NeoForge 1.21.1, put in ../libs/neoforge/
plugins {
	java
	id("net.neoforged.moddev") version "2.0.148"
}

version = "${rootProject.property("mod_version")}+neoforge-1.21.1"
group = "dev.leonardhm"
base.archivesName = "diorama-extras"

repositories {
	mavenCentral()
}

sourceSets.main {
	java.srcDir("../common/src/main/java")
	resources.srcDir("../common/src/main/resources")
}

neoForge {
	version = "21.1.263"
	mods {
		register("diorama_mods") { sourceSet(sourceSets.main.get()) }
	}
}

val dioramaJars = fileTree("../libs/neoforge") { include("*.jar") }

dependencies {
	compileOnly(dioramaJars)
	compileOnly("org.jspecify:jspecify:1.0.0")
}

tasks.register("checkDioramaJar") {
	doFirst {
		if (dioramaJars.isEmpty) {
			throw GradleException("Put the original Diorama jar for NeoForge 1.21.1 in libs/neoforge/ first.")
		}
	}
}
tasks.named("compileJava") { dependsOn("checkDioramaJar") }

java {
	toolchain.languageVersion = JavaLanguageVersion.of(21)
}

tasks.withType<JavaCompile>().configureEach {
	options.release.set(21)
	options.encoding = "UTF-8"
}

tasks.named<ProcessResources>("processResources") {
	val props = mapOf("version" to project.version.toString())
	inputs.properties(props)
	filesMatching("META-INF/neoforge.mods.toml") {
		expand(props)
	}
}
