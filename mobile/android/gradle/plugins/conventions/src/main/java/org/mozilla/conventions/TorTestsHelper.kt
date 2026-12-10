/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.conventions

import org.gradle.api.Project
import org.gradle.api.file.FileTreeElement
import org.gradle.api.initialization.Settings
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.util.PatternFilterable
import java.io.File
import java.util.concurrent.Callable

private val TOR_BROWSER_TEST_MARKER = Regex("""@(file:)?TorBrowserTest\b""")

private const val TOR_BROWSER_PROJECT = ":tor-browser"

// Instrumented test helpers needed by the Tor Browser tests, relative to the source root.
// Unlike unit test helpers, they can't all be compiled, since most depend on unmarked sources.
private val INSTRUMENTED_TEST_HELPERS = setOf(
    "org/mozilla/fenix/helpers/HomeActivityScenarioRule.kt",
)

// Includes the `:tor-browser` project in every Android build
internal fun includeTorBrowserProject(settings: Settings) {
    val mozconfig = settings.gradle.extensions.extraProperties["mozconfig"] as Map<*, *>
    val topsrcdir = mozconfig["topsrcdir"] as String
    settings.include(TOR_BROWSER_PROJECT)
    settings.project(TOR_BROWSER_PROJECT).projectDir = File(topsrcdir, "mobile/android/tor-browser")
}

// Whether or not `project` is one of the active projects in tor-browser.
private fun isActiveProject(project: Project): Boolean {
    val dir = project.projectDir.invariantSeparatorsPath
    return dir.contains("/android-components/")
        || dir.endsWith("/mobile/android/fenix/app")
}

// Whether `file` is a Kotlin or Java source file containing the `@TorBrowserTest` marker.
//
// IMPORTANT: This is a dull check. It will just match a substring in a file!
// If it's not an annotation e.g. it's a comment, it will still match.
private fun isMarkedSourceFile(file: File): Boolean {
    if (!file.name.endsWith(".kt") && !file.name.endsWith(".java")) {
        return false
    }
    return TOR_BROWSER_TEST_MARKER.containsMatchIn(file.readText())
}

private fun hasMarkedSources(dir: File) =
    dir.walkTopDown().any { it.isFile && isMarkedSourceFile(it) }

// Whether `file` is a helper (as opposed to a test) under a `helpers` directory.
private fun isUnitTestHelperSourceFile(file: FileTreeElement) =
    "helpers" in file.relativePath.segments &&
        file.file.nameWithoutExtension.let { !it.endsWith("Test") && !it.endsWith("Tests") }

private fun isInstrumentedTestHelperSourceFile(file: FileTreeElement) =
    file.relativePath.pathString in INSTRUMENTED_TEST_HELPERS

// Unit test helpers are always compiled, because some of them are only referenced by name
// (e.g. the Robolectric application in `robolectric.properties`).
private fun restrictSources(task: PatternFilterable, isHelperSourceFile: (FileTreeElement) -> Boolean) {
    // The task already has default include patterns, so we can only narrow it down with excludes.
    task.exclude {
        !it.isDirectory && !isHelperSourceFile(it) && !isMarkedSourceFile(it.file)
    }
}

private fun registerTorTestTasks(project: Project) {
    // Filter for projects that have files containing the TOR_BROWSER_TEST_MARKER.
    //
    // This is necessary, because android-components has a billion sub-projects
    // and this goes through each and checks which has tor-browser tests.
    fun taskInMarkedProjects(sourceSet: String, taskName: String) = Callable {
        project.rootProject.allprojects
            .filter { isActiveProject(it) && hasMarkedSources(File(it.projectDir, "src/$sourceSet")) }
            .map { "${it.path}:$taskName" }
    }

    // Task to run all unitTests in projects that contain Tor Browser tests.
    project.tasks.register("unitTests") {
        group = "verification"
        description = "Runs the unit tests of every project with @TorBrowserTest unit tests."
        dependsOn(taskInMarkedProjects("test", "testDebugUnitTest"))
    }

    // Task to run all connectedTests in projects that contain Tor Browser tests.
    project.tasks.register("connectedTests") {
        group = "verification"
        description = "Runs, on a connected device, the instrumented tests of every project with " +
            "@TorBrowserTest instrumented tests."
        dependsOn(taskInMarkedProjects("androidTest", "connectedAndroidTest"))
    }
}

// Most upstream tests don't work in Tor Browser. In android-components and Fenix, a unit or
// instrumented test source file is only compiled if it is annotated with `@TorBrowserTest`.
// Everything that is compiled is run by the registered tasks above.
internal fun configureTorTests(project: Project) {
    if (project.path == TOR_BROWSER_PROJECT) {
        registerTorTestTasks(project)
    }

    val isFiltered = isActiveProject(project)

    project.tasks.configureEach {
        if (!isFiltered) {
            return@configureEach
        }
        val isKotlinCompile = this::class.java.name.startsWith("org.jetbrains.kotlin.gradle.tasks.KotlinCompile")
        val isJavaCompile = name.startsWith("compile") && name.endsWith("JavaWithJavac")
        if (!isKotlinCompile && !isJavaCompile) {
            return@configureEach
        }

        if (!name.contains("UnitTest") && !name.contains("AndroidTest")) {
            return@configureEach
        }
        restrictSources(
            this as PatternFilterable,
            if (name.contains("UnitTest")) ::isUnitTestHelperSourceFile else ::isInstrumentedTestHelperSourceFile,
        )
    }

    project.tasks.withType(Test::class.java).configureEach {
        if (isFiltered) {
            failOnNoDiscoveredTests.set(false)
        }
    }
}
