plugins {
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

javafx {
    version = "25"
    modules = listOf("javafx.controls", "javafx.fxml")
}

repositories {
    mavenCentral()
}
dependencies {
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}
application {
    mainClass = "interpreter.view.gui.GuiMain"
}
tasks.named<JavaExec>("run") {
    standardInput = System.`in` // keyboard input for the text menu
}
tasks.named<Test>("test") {
    useJUnitPlatform()
}

// the text menu of A3–A6 stays available: ./gradlew runText
tasks.register<JavaExec>("runText") {
    classpath = sourceSets["main"].runtimeClasspath
    mainClass = "interpreter.Main"
    standardInput = System.`in`
    workingDir = rootDir
}