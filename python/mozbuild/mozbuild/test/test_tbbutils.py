import unittest
from types import SimpleNamespace
from unittest.mock import MagicMock, patch

import mozunit

from mozbuild.artifacts import LinuxArtifactJob
from mozbuild.tbbutils import (
    TOR_PROJECT_BROWSER_PREFIX,
    TOR_PROJECT_TOOLCHAINS_URL,
    find_artifact_urls,
    get_artifact_index,
    get_artifact_path,
    get_artifacts_dir_url,
    list_files_http,
)


class TestGetArtifactName(unittest.TestCase):
    def setUp(self):
        self.artifact = "artifact"
        self.host = "linux64"

    @patch("mozbuild.tbbutils.TOR_BROWSER_BUILD_ARTIFACTS", new=["artifact"])
    def test_artifact_in_tbb_artifacts(self):
        from mozbuild.tbbutils import get_artifact_name

        result = get_artifact_name(self.artifact, self.host)
        self.assertEqual(result, self.artifact)

    @patch("mozbuild.tbbutils.ARTIFACT_NAME_MAP", new={"artifact": "tcafitra"})
    def test_host_is_not_linux64(self):
        from mozbuild.tbbutils import get_artifact_name

        result = get_artifact_name(self.artifact, "linux64-aarch64")
        self.assertIsNone(result)

    @patch("mozbuild.tbbutils.ARTIFACT_NAME_MAP", new={"artifact": "tcafitra"})
    def test_mapped_artifact(self):
        from mozbuild.tbbutils import get_artifact_name

        result = get_artifact_name(self.artifact, self.host)
        self.assertEqual(result, self.artifact[::-1])


class TestGetArtifactIndex(unittest.TestCase):
    def test_regular_artifact(self):
        artifact = "tor"
        path = "https://tb-build-06.torproject.org/~tb-builder/tor-browser-build/out/tor/tor-b1f9824464dc-linux-x86_64-b0ffe2.tar.gz"
        expected = "tor-b1f9824464dc-linux-x86_64-b0ffe2.tar.gz"
        self.assertEqual(get_artifact_index(path, artifact), expected)

    def test_expert_bundle_artifact(self):
        artifact = "tor-expert-bundle"
        path = "https://tb-build-06.torproject.org/~tb-builder/tor-browser-build/out/tor-expert-bundle/tor-expert-bundle-linux-x86_64-tbb-nightly.2025.10.14-d9aa09/"
        expected = "tor-expert-bundle-linux-x86_64-tbb-nightly.2025.10.14-d9aa09"
        self.assertEqual(get_artifact_index(path, artifact), expected)


class TestGetArtifactPath(unittest.TestCase):
    def setUp(self):
        self.url = "http://example.com"
        self.artifact = "artifact"
        # This is just an example target which is valid. But it doesn't make
        # any difference and could be anything for these tests.
        self.target = SimpleNamespace(tor_browser_build_alias="linux", cpu="x86_64")

    @patch("mozbuild.tbbutils.list_files_http")
    def test_no_files_returns_none(self, mock_list_files):
        mock_list_files.return_value = []
        result = get_artifact_path(self.url, self.artifact, self.target)
        self.assertIsNone(result)

    @patch("mozbuild.tbbutils.list_files_http")
    def test_no_matching_files_returns_none(self, mock_list_files):
        mock_list_files.return_value = ["somethingelse.zip", "yetanotherthing.zip"]
        result = get_artifact_path(self.url, self.artifact, self.target)
        self.assertIsNone(result)

    @patch("mozbuild.tbbutils.list_files_http")
    def test_single_artifact_match(self, mock_list_files):
        mock_list_files.return_value = ["artifact-1.zip"]
        result = get_artifact_path(self.url, self.artifact, self.target)
        self.assertEqual(result, f"{self.url}/{self.artifact}/artifact-1.zip")

    @patch("mozbuild.tbbutils.list_files_http")
    def test_artifact_without_os_returns_first(self, mock_list_files):
        mock_list_files.return_value = ["artifact-1.zip", "artifact-2.zip"]
        result = get_artifact_path(self.url, self.artifact, self.target)
        self.assertTrue(result.startswith(f"{self.url}/{self.artifact}/"))
        self.assertIn("artifact-", result)

    @patch("mozbuild.tbbutils.list_files_http")
    def test_artifact_with_os_match(self, mock_list_files):
        mock_list_files.return_value = [
            "artifact-windows.zip",
            "artifact-linux.zip",
        ]
        result = get_artifact_path(self.url, self.artifact, self.target)
        self.assertEqual(result, f"{self.url}/{self.artifact}/artifact-linux.zip")

    @patch("mozbuild.tbbutils.list_files_http")
    def test_artifact_with_cpu_match(self, mock_list_files):
        mock_list_files.return_value = [
            "artifact-linux-arm.zip",
            "artifact-linux-x86_64.zip",
        ]
        result = get_artifact_path(self.url, self.artifact, self.target)
        self.assertEqual(
            result, f"{self.url}/{self.artifact}/artifact-linux-x86_64.zip"
        )

    @patch("mozbuild.tbbutils.list_files_http")
    def test_artifact_with_prefix(self, mock_list_files):
        mock_list_files.return_value = ["artifact-1.zip"]

        prefix = "prefix"
        result = get_artifact_path(self.url, self.artifact, self.target, prefix=prefix)
        self.assertEqual(result, f"{self.url}/{prefix}/artifact-1.zip")
        mock_list_files.assert_called_with(f"{self.url}/{prefix}?C=M;O=D")

    @patch("mozbuild.tbbutils.list_files_http")
    def test_artifact_with_prefix_multiple_files(self, mock_list_files):
        prefix = "prefix"
        cases = [
            (["artifact-1.zip", "artifact-2.zip"], "artifact-1.zip"),
            (["artifact-windows.zip", "artifact-linux.zip"], "artifact-linux.zip"),
            (
                ["artifact-linux-arm.zip", "artifact-linux-x86_64.zip"],
                "artifact-linux-x86_64.zip",
            ),
        ]
        for files, expected in cases:
            with self.subTest(files=files):
                mock_list_files.return_value = files
                result = get_artifact_path(
                    self.url, self.artifact, self.target, prefix=prefix
                )
                self.assertEqual(result, f"{self.url}/{prefix}/{expected}")


class TestListFilesHttp(unittest.TestCase):
    def setUp(self):
        self.url = "http://example.com"

    @patch("mozbuild.tbbutils.urlopen")
    def test_non_200_status_returns_empty(self, mock_urlopen):
        mock_resp = MagicMock()
        mock_resp.status = 404
        mock_resp.read.return_value = b""
        mock_urlopen.return_value.__enter__.return_value = mock_resp

        result = list_files_http(self.url)
        self.assertEqual(result, [])

    @patch("mozbuild.tbbutils.urlopen")
    def test_exception_returns_empty(self, mock_urlopen):
        mock_urlopen.side_effect = Exception("network error")
        result = list_files_http(self.url)
        self.assertEqual(result, [])

    @patch("mozbuild.tbbutils.urlopen")
    def test_regular_links(self, mock_urlopen):
        html = b"""
        <html><body>
        <a href="../">Parent</a>
        <a href="?C=N;O=D">Name</a>
        <a href="/nightly-builds/toolchains/">Up</a>
        <a href="file1.zip">file1</a>
        <a href="file2.zip">file2</a>
        </body></html>
        """
        mock_resp = MagicMock()
        mock_resp.status = 200
        mock_resp.read.return_value = html
        mock_urlopen.return_value.__enter__.return_value = mock_resp

        result = list_files_http(self.url)
        self.assertEqual(result, ["file1.zip", "file2.zip"])

    @patch("mozbuild.tbbutils.urlopen")
    def test_tor_expert_bundle_rewrites(self, mock_urlopen):
        html = """
            <a href="tor-expert-bundle">bundle</a>
            <a href="tor-expert-bundle-aar">bundle</a>
        """
        mock_resp = MagicMock()
        mock_resp.status = 200
        mock_resp.read.return_value = html.encode()
        mock_urlopen.return_value.__enter__.return_value = mock_resp

        result = list_files_http(self.url)
        self.assertEqual(
            result,
            [
                "tor-expert-bundle/tor-expert-bundle.tar.gz",
                "tor-expert-bundle-aar/tor-expert-bundle.aar",
            ],
        )


class TestTorProjectArtifacts(unittest.TestCase):
    def test_get_artifacts_dir_url_for_each_job(self):
        expected_targets = {
            "android-arm-opt": "android-armeabi-v7a",
            "android-aarch64-opt": "android-arm64-v8a",
            "android-x86_64-debug": "android-x86_64",
            "linux64-opt": "linux-x86_64",
            "linux64-aarch64-opt": "linux-aarch64",
            "macosx64-opt": "macos-x86_64",
            "macosx64-aarch64-debug": "macos-aarch64",
            "win32-opt": "windows-i686",
            "win64-debug": "windows-x86_64",
        }
        for job, target in expected_targets.items():
            with self.subTest(job=job):
                self.assertEqual(
                    get_artifacts_dir_url(job, "140.0"),
                    f"{TOR_PROJECT_TOOLCHAINS_URL}/{TOR_PROJECT_BROWSER_PREFIX}-140.0/{target}",
                )

    def test_get_artifacts_dir_url_unknown_job(self):
        with self.assertRaises(ValueError):
            get_artifacts_dir_url("freebsd64-opt", "140.0")

    @patch("mozbuild.tbbutils.list_files_http")
    def test_find_artifact_urls(self, mock_list_files_http):
        mock_list_files_http.return_value = [
            "mozharness.zip",
            "target.common.tests.tar.zst",
            "target.mochitest.tests.tar.zst",
            "target.tar.xz",
            "target.xpt_artifacts.zip",
        ]

        urls = find_artifact_urls("linux64-opt", "140.0", LinuxArtifactJob())

        base = f"{TOR_PROJECT_TOOLCHAINS_URL}/{TOR_PROJECT_BROWSER_PREFIX}-140.0/linux-x86_64"
        mock_list_files_http.assert_called_once_with(f"{base}/")
        self.assertEqual(
            urls,
            [
                f"{base}/target.common.tests.tar.zst",
                f"{base}/target.tar.xz",
                f"{base}/target.xpt_artifacts.zip",
            ],
        )

    @patch("mozbuild.tbbutils.list_files_http", return_value=["target.tar.xz"])
    def test_find_artifact_urls_missing_tests(self, _):
        with self.assertRaises(ValueError):
            find_artifact_urls("linux64-opt", "140.0", LinuxArtifactJob())


if __name__ == "__main__":
    mozunit.main()
