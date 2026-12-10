/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.support.android.test

/**
 * Marks an instrumented test class, or a test helper file, to be compiled and run in Tor Browser.
 * Unmarked test sources are not compiled, see configureTorTests in the conventions plugin.
 */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FILE)
@Retention(AnnotationRetention.SOURCE)
annotation class TorBrowserTest
