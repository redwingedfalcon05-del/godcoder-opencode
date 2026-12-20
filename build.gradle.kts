plugins {
    java
}

group = "dev.jackxtop"
version = "2.1.1"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(21)
}

tasks.processResources {
    filesMatching("plugin.yml") {
        expand("version" to project.version)
    }
}

tasks.jar {
    archiveFileName.set("BlissWisps-${project.version}.jar")
    manifest {
        attributes(
            "Implementation-Title" to "BlissWisps",
            "Implementation-Version" to project.version,
            "Implementation-Vendor" to "JackXtop"
        )
    }
}
