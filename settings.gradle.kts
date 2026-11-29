rootProject.name = "rateio-backend"

include(
    "ms_auth",
    "shared",
)

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}