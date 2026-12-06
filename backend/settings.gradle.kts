// Объявляет корневой проект ori-backend и шесть Gradle-модулей: core, application, infrastructure, api, cloud и client. Также задаёт репозитории плагинов.

pluginManagement { repositories { gradlePluginPortal(); mavenCentral() } }
rootProject.name = "ori-backend"
include("core", "application", "infrastructure", "api", "cloud", "client")
