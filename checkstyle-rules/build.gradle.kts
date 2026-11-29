description = "Custom Checkstyle checks for the Sponge code style"

dependencies {
    compileOnly(libs.checkstyle) {
        isTransitive = false
    }
}
