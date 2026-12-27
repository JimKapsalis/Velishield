package com.example.network

import com.example.data.AppUpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Policy-compliant, zero-permission in-app update checker powered by GitHub Releases API.
 * Never downloads or executes binaries directly; instead compares semantic versions against
 * the installed BuildConfig.VERSION_NAME and opens verified https://github.com release URLs
 * in the user's browser via Intent.ACTION_VIEW.
 */
class AppUpdateChecker {

    private val client = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .connectionPool(ConnectionPool(1, 15, TimeUnit.SECONDS))
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun checkForUpdate(
        rawRepoInput: String,
        currentVersion: String,
    ): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        val slug = normalizeRepoSlug(rawRepoInput)
            ?: return@withContext Result.failure(
                Exception("Enter a valid GitHub repo (e.g. username/VeilShield or https://github.com/username/VeilShield).")
            )

        try {
            // 1. Try /releases/latest first
            val latestReq = Request.Builder()
                .url("https://api.github.com/repos/$slug/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "VeilShield/$currentVersion")
                .build()

            client.newCall(latestReq).execute().use { res ->
                if (res.isSuccessful) {
                    val body = res.body?.string().orEmpty()
                    val parsed = parseReleaseJson(slug, currentVersion, body)
                    if (parsed != null) return@withContext Result.success(parsed)
                } else if (res.code == 403 || res.code == 429) {
                    return@withContext Result.failure(
                        Exception("GitHub API rate limit reached. Please try again in a few minutes.")
                    )
                }
            }

            // 2. Fallback to /releases (handles pre-releases or repos without a marked latest release)
            val listReq = Request.Builder()
                .url("https://api.github.com/repos/$slug/releases?per_page=1")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "VeilShield/$currentVersion")
                .build()

            client.newCall(listReq).execute().use { res ->
                if (res.isSuccessful) {
                    val arr = JSONArray(res.body?.string().orEmpty())
                    if (arr.length() > 0) {
                        val first = arr.optJSONObject(0)
                        if (first != null) {
                            val parsed = parseReleaseObject(slug, currentVersion, first)
                            if (parsed != null) return@withContext Result.success(parsed)
                        }
                    }
                } else if (res.code == 404) {
                    return@withContext Result.failure(
                        Exception("Repository $slug not found or private. Check the owner/repo name.")
                    )
                }
            }

            // 3. Fallback to /tags if no GitHub Release object has been published yet
            val tagsReq = Request.Builder()
                .url("https://api.github.com/repos/$slug/tags?per_page=1")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "VeilShield/$currentVersion")
                .build()

            client.newCall(tagsReq).execute().use { res ->
                if (res.isSuccessful) {
                    val arr = JSONArray(res.body?.string().orEmpty())
                    if (arr.length() > 0) {
                        val tag = arr.optJSONObject(0)?.optString("name", "").orEmpty()
                        if (tag.isNotBlank()) {
                            val cleanLatest = cleanVersion(tag)
                            val updateAvailable = compareSemVer(cleanLatest, currentVersion) > 0
                            return@withContext Result.success(
                                AppUpdateInfo(
                                    repoSlug = slug,
                                    currentVersion = cleanVersion(currentVersion),
                                    latestVersion = cleanLatest,
                                    isUpdateAvailable = updateAvailable,
                                    releaseTitle = "Tag $tag",
                                    releaseNotes = "Tagged version published on GitHub. Open the release page to inspect changes and download.",
                                    publishedDate = "",
                                    releasePageUrl = "https://github.com/$slug/releases/tag/$tag",
                                    apkDownloadUrl = null,
                                    apkAssetName = null,
                                    apkSizeBytes = null,
                                )
                            )
                        }
                    }
                }
            }

            // Repo exists but has no tags/releases yet -> report current version as up-to-date
            Result.success(
                AppUpdateInfo(
                    repoSlug = slug,
                    currentVersion = cleanVersion(currentVersion),
                    latestVersion = cleanVersion(currentVersion),
                    isUpdateAvailable = false,
                    releaseTitle = "No published GitHub Releases yet",
                    releaseNotes = "Push a v1.2+ tag to $slug to trigger automatic GitHub Release builds.",
                    publishedDate = "",
                    releasePageUrl = "https://github.com/$slug/releases",
                    apkDownloadUrl = null,
                    apkAssetName = null,
                    apkSizeBytes = null,
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Unable to reach GitHub Releases API."))
        }
    }

    companion object {
        private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

        fun normalizeRepoSlug(raw: String): String? {
            val trimmed = raw.trim()
                .removePrefix("https://github.com/")
                .removePrefix("http://github.com/")
                .removePrefix("github.com/")
                .removeSuffix(".git")
                .trim('/')
            val parts = trimmed.split('/').filter { it.isNotBlank() }
            if (parts.size < 2) return null
            val candidate = "${parts[0]}/${parts[1]}"
            return if (REPO_SLUG_REGEX.matches(candidate)) candidate else null
        }

        fun cleanVersion(raw: String): String {
            return raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('-')
                .substringBefore('+')
                .ifBlank { "0.0" }
        }

        /**
         * Compares two semantic version strings (e.g. "1.2.0" vs "1.1", "1.10" vs "1.2").
         * Returns > 0 if [latest] > [current], 0 if equal, < 0 if older.
         */
        fun compareSemVer(latest: String, current: String): Int {
            val lParts = cleanVersion(latest).split('.').map { it.toIntOrNull() ?: 0 }
            val cParts = cleanVersion(current).split('.').map { it.toIntOrNull() ?: 0 }
            val maxLen = maxOf(lParts.size, cParts.size)
            for (i in 0 until maxLen) {
                val lv = lParts.getOrElse(i) { 0 }
                val cv = cParts.getOrElse(i) { 0 }
                if (lv != cv) return lv.compareTo(cv)
            }
            return 0
        }

        fun isTrustedGitHubUrl(url: String?): Boolean {
            if (url.isNullOrBlank()) return false
            return url.startsWith("https://github.com/", ignoreCase = true) ||
                url.startsWith("https://objects.githubusercontent.com/", ignoreCase = true)
        }

        fun parseReleaseJson(slug: String, currentVersion: String, body: String): AppUpdateInfo? {
            return runCatching {
                parseReleaseObject(slug, currentVersion, JSONObject(body))
            }.getOrNull()
        }

        fun parseReleaseObject(slug: String, currentVersion: String, json: JSONObject): AppUpdateInfo? {
            val tag = json.optString("tag_name", "").ifBlank { json.optString("name", "") }
            if (tag.isBlank()) return null

            val htmlUrl = json.optString("html_url", "")
            val title = json.optString("name", "")
            val rawNotes = json.optString("body", "")
            val publishedDate = json.optString("published_at", "")

            val parsedAssets = mutableListOf<Triple<String, String, Long?>>()
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    parsedAssets += Triple(
                        asset.optString("name", ""),
                        asset.optString("browser_download_url", ""),
                        asset.optLong("size", 0L).takeIf { it > 0L },
                    )
                }
            }

            return buildUpdateInfo(
                slug = slug,
                currentVersion = currentVersion,
                tagName = tag,
                releaseName = title,
                body = rawNotes,
                publishedAt = publishedDate,
                htmlUrl = htmlUrl,
                assets = parsedAssets,
            )
        }

        fun buildUpdateInfo(
            slug: String,
            currentVersion: String,
            tagName: String,
            releaseName: String,
            body: String,
            publishedAt: String,
            htmlUrl: String,
            assets: List<Triple<String, String, Long?>>,
        ): AppUpdateInfo? {
            if (tagName.isBlank()) return null
            val cleanLatest = cleanVersion(tagName)
            val cleanCurrent = cleanVersion(currentVersion)
            val updateAvailable = compareSemVer(cleanLatest, cleanCurrent) > 0

            val safeHtmlUrl = htmlUrl.takeIf { isTrustedGitHubUrl(it) }
                ?: "https://github.com/$slug/releases"

            val apkAsset = assets.firstOrNull { (name, url, _) ->
                name.endsWith(".apk", ignoreCase = true) && isTrustedGitHubUrl(url)
            }

            return AppUpdateInfo(
                repoSlug = slug,
                currentVersion = cleanCurrent,
                latestVersion = cleanLatest,
                isUpdateAvailable = updateAvailable,
                releaseTitle = releaseName.ifBlank { "VeilShield $tagName" },
                releaseNotes = body.trim().ifBlank { "Security improvements and stability fixes." }.take(420),
                publishedDate = publishedAt.take(10),
                releasePageUrl = safeHtmlUrl,
                apkDownloadUrl = apkAsset?.second,
                apkAssetName = apkAsset?.first,
                apkSizeBytes = apkAsset?.third,
            )
        }
    }
}
