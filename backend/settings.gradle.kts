// Объявляет корневой проект ori-backend и пять Gradle-модулей: core, application, infrastructure, api и cloud. Также задаёт репозитории плагинов.

pluginManagement { repositories { gradlePluginPortal(); mavenCentral() } }
rootProject.name = "ori-backend"
include("core", "application", "infrastructure", "api", "cloud")
