pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // 测试依赖仅从 Maven Central 解析；构建环境无法访问 dl.google.com 时避免无谓重试。
        mavenCentral {
            content {
                includeGroup("junit")
                includeGroup("org.hamcrest")
            }
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "TabletCommunity"
include(":app")
