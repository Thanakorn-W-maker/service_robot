allprojects {
    repositories {
        google()
        mavenCentral()
        // PadBot unified SDK (com.padbot.sdk:common) — insecure HTTP snapshot repo
        maven {
            isAllowInsecureProtocol = true
            url = uri("http://repository.padbot.com/repository/padbot-snapshots/")
        }
    }
}

val newBuildDir: Directory =
    rootProject.layout.buildDirectory
        .dir("../../build")
        .get()
rootProject.layout.buildDirectory.value(newBuildDir)

subprojects {
    val newSubprojectBuildDir: Directory = newBuildDir.dir(project.name)
    project.layout.buildDirectory.value(newSubprojectBuildDir)
}
subprojects {
    project.evaluationDependsOn(":app")
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}
