pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "LEZON"
include(":app")

// Diagnostico temporario v8: grava a falha do build e commita com [skip ci]
gradle.addListener(object : org.gradle.api.execution.TaskExecutionListener {
    override fun beforeExecute(task: org.gradle.api.Task) {}
    override fun afterExecute(task: org.gradle.api.Task, state: org.gradle.api.tasks.TaskState) {
        val failure = state.failure ?: return
        val sb = StringBuilder()
        sb.append("task=").append(task.path).append("\n")
        var e: Throwable? = failure
        while (e != null) {
            sb.append(e.toString()).append("\n---\n")
            e = e.cause
        }
        try {
            java.io.File(rootDir, "ci-error.txt").writeText(sb.toString())
            ProcessBuilder(
                "bash", "-c",
                "git config user.email ci@lezon.local && git config user.name ci && git add ci-error.txt && git commit -m 'ci error [skip ci]' && git push origin HEAD:main"
            ).directory(rootDir).redirectErrorStream(true).start().waitFor()
        } catch (_: Exception) {
        }
    }
})
