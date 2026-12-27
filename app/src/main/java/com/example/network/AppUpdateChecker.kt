package com.example.network

import com.example.data.AppUpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Policy-compliant, zero-permission in-app update checker powered by GitHub API.
 * Supports:
 * 1. Direct owner/repo slugs & full https://github.com/owner/repo URLs
 * 2. Automatic GitHub repository discovery for short names (defaults to "velishield" / "veilshield")
 * 3. GitHub Releases (/releases/latest, /releases), Git Tags (/tags), and live default-branch
 *    inspection (reads app/build.gradle.kts versionName + APK files in app/release_apk) so updates are
 *    detected even before a formal GitHub Release tag is created.
 *
 * Never downloads or executes binaries directly; opens verified https://github.com URLs
 * in the user's browser via Intent.ACTION_VIEW.
 */
class AppUpdateChecker {

    private val clientLazy = lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .dispatcher(Dispatcher().apply {
                maxRequests = 3
                maxRequestsPerHost = 2
            })
            .connectionPool(ConnectionPool(1, 10, TimeUnit.SECONDS))
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }
    private val client: OkHttpClient
        get() = clientLazy.value

    fun shutdown() {
        if (clientLazy.isInitialized()) {
            val c = clientLazy.value
            runCatching { c.dispatcher.cancelAll() }
            runCatching { c.connectionPool.evictAll() }
            runCatching { c.dispatcher.executorService.shutdown() }
        }
    }

    suspend fun checkForUpdate(
        rawRepoInput: String,
        currentVersion: String,
    ): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        try {
            val slug = resolveRepoSlug(rawRepoInput, currentVersion)
                ?: return@withContext Result.failure(
                    Exception(
                        "Could not find a public '$DEFAULT_REPO_QUERY' repo on GitHub yet. " +
                            "Push your repo as public or enter owner/velishield."
                    )
                )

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
                        Exception("Repository $slug not found or private. Make sure the repo is public or check owner/repo.")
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
                            val branchApk = findBranchReleaseApk(slug, currentVersion)
                            return@withContext Result.success(
                                AppUpdateInfo(
                                    repoSlug = slug,
                                    currentVersion = cleanVersion(currentVersion),
                                    latestVersion = cleanLatest,
                                    isUpdateAvailable = updateAvailable,
                                    releaseTitle = "GitHub Tag $tag",
                                    releaseNotes = "Tagged version found in $slug. Open GitHub to review changes or download the APK.",
                                    publishedDate = "",
                                    releasePageUrl = "https://github.com/$slug/releases/tag/$tag",
                                    apkDownloadUrl = branchApk?.second,
                                    apkAssetName = branchApk?.first,
                                    apkSizeBytes = branchApk?.third,
                                )
                            )
                        }
                    }
                }
            }

            // 4. Live default-branch check (reads versionName from app/build.gradle.kts & APK from app/release_apk)
            val branchInfo = inspectDefaultBranch(slug, currentVersion)
            if (branchInfo != null) {
                return@withContext Result.success(branchInfo)
            }

            // Repo exists and is reachable on GitHub
            Result.success(
                AppUpdateInfo(
                    repoSlug = slug,
                    currentVersion = cleanVersion(currentVersion),
                    latestVersion = cleanVersion(currentVersion),
                    isUpdateAvailable = false,
                    releaseTitle = "Synced with GitHub ($slug)",
                    releaseNotes = "Connected to $slug. No newer release tag or version bump found yet.",
                    publishedDate = "",
                    releasePageUrl = "https://github.com/$slug",
                    apkDownloadUrl = null,
                    apkAssetName = null,
                    apkSizeBytes = null,
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Unable to reach GitHub API."))
        }
    }

    private fun resolveRepoSlug(rawInput: String, currentVersion: String): String? {
        val cleaned = rawInput.trim()
        normalizeRepoSlug(cleaned)?.let { return it }

        val queries = buildList {
            val shortName = extractShortRepoQuery(cleaned)
            if (shortName != null) {
                add(shortName)
                if (shortName.equals("velishield", ignoreCase = true)) {
                    add("veilshield")
                } else if (shortName.equals("veilshield", ignoreCase = true)) {
                    add("velishield")
                }
            } else {
                add("velishield")
                add("veilshield")
            }
        }.distinct()

        for (query in queries) {
            searchGitHubRepoByName(query, currentVersion)?.let { return it }
        }
        return null
    }

    private fun searchGitHubRepoByName(repoQuery: String, currentVersion: String): String? {
        val encoded = URLEncoder.encode("$repoQuery in:name", "UTF-8")
        val req = Request.Builder()
            .url("https://api.github.com/search/repositories?q=$encoded&sort=updated&order=desc&per_page=5")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "VeilShield/$currentVersion")
            .build()

        return runCatching {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val root = JSONObject(res.body?.string().orEmpty())
                val items = root.optJSONArray("items") ?: return@use null
                var fallbackSlug: String? = null
                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    val fullName = item.optString("full_name", "")
                    val name = item.optString("name", "")
                    if (fullName.isBlank() || !REPO_SLUG_REGEX.matches(fullName)) continue
                    if (fallbackSlug == null) fallbackSlug = fullName
                    if (name.equals(repoQuery, ignoreCase = true)) {
                        return@use fullName
                    }
                }
                fallbackSlug
            }
        }.getOrNull()
    }

    private fun inspectDefaultBranch(slug: String, currentVersion: String): AppUpdateInfo? {
        val repoReq = Request.Builder()
            .url("https://api.github.com/repos/$slug")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "VeilShield/$currentVersion")
            .build()

        var defaultBranch = "main"
        var pushedDate = ""
        val repoExists = runCatching {
            client.newCall(repoReq).execute().use { res ->
                if (!res.isSuccessful) return@use false
                val obj = JSONObject(res.body?.string().orEmpty())
                defaultBranch = obj.optString("default_branch", "main").ifBlank { "main" }
                pushedDate = obj.optString("pushed_at", "").take(10)
                true
            }
        }.getOrDefault(false)

        if (!repoExists) return null

        // Read app/build.gradle.kts from the default branch to extract versionName
        val gradleReq = Request.Builder()
            .url("https://raw.githubusercontent.com/$slug/$defaultBranch/app/build.gradle.kts")
            .header("User-Agent", "VeilShield/$currentVersion")
            .build()

        val remoteVersion = runCatching {
            client.newCall(gradleReq).execute().use { res ->
                if (!res.isSuccessful) return@use null
                extractVersionNameFromGradle(res.body?.string().orEmpty())
            }
        }.getOrNull()

        // Read latest commit summary
        val commitReq = Request.Builder()
            .url("https://api.github.com/repos/$slug/commits/$defaultBranch")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "VeilShield/$currentVersion")
            .build()

        var commitMsg = ""
        var commitSha = ""
        runCatching {
            client.newCall(commitReq).execute().use { res ->
                if (res.isSuccessful) {
                    val obj = JSONObject(res.body?.string().orEmpty())
                    commitSha = obj.optString("sha", "").take(7)
                    commitMsg = obj.optJSONObject("commit")
                        ?.optString("message", "")
                        ?.lineSequence()
                        ?.firstOrNull()
                        .orEmpty()
                }
            }
        }

        val branchApk = findBranchReleaseApk(slug, currentVersion, defaultBranch)
        val latest = cleanVersion(remoteVersion ?: currentVersion)
        val cleanCur = cleanVersion(currentVersion)
        val updateAvailable = remoteVersion != null && compareSemVer(latest, cleanCur) > 0

        val notes = buildString {
            if (commitMsg.isNotBlank()) {
                append("Latest commit")
                if (commitSha.isNotBlank()) append(" ($commitSha)")
                append(": $commitMsg")
            } else {
                append("Checked default branch '$defaultBranch' on GitHub ($slug).")
            }
            if (branchApk != null) {
                append("\nPackaged APK available: ${branchApk.first}")
            }
        }

        return AppUpdateInfo(
            repoSlug = slug,
            currentVersion = cleanCur,
            latestVersion = latest,
            isUpdateAvailable = updateAvailable,
            releaseTitle = if (updateAvailable) "New Version v$latest on GitHub" else "GitHub Branch ($defaultBranch)",
            releaseNotes = notes.take(420),
            publishedDate = pushedDate,
            releasePageUrl = "https://github.com/$slug",
            apkDownloadUrl = branchApk?.second,
            apkAssetName = branchApk?.first,
            apkSizeBytes = branchApk?.third,
        )
    }

    private fun findBranchReleaseApk(
        slug: String,
        currentVersion: String,
        branch: String = "HEAD",
    ): Triple<String, String, Long?>? {
        val req = Request.Builder()
            .url("https://api.github.com/repos/$slug/contents/app/release_apk")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "VeilShield/$currentVersion")
            .build()

        return runCatching {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val arr = JSONArray(res.body?.string().orEmpty())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        val size = obj.optLong("size", 0L).takeIf { it > 0L }
                        val rawUrl = "https://github.com/$slug/raw/$branch/app/release_apk/$name"
                        if (isTrustedGitHubUrl(rawUrl)) {
                            return@use Triple(name, rawUrl, size)
                        }
                    }
                }
                null
            }
        }.getOrNull()
    }

    companion object {
        const val DEFAULT_REPO_QUERY = "velishield"
        private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
        private val SHORT_REPO_REGEX = Regex("^[A-Za-z0-9_.-]{2,64}$")
        private val GRADLE_VERSION_REGEX = Regex("""versionName\s*=\s*"([^"]+)"""")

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

        fun extractShortRepoQuery(raw: String): String? {
            val trimmed = raw.trim()
                .removePrefix("https://github.com/")
                .removePrefix("http://github.com/")
                .removePrefix("github.com/")
                .removeSuffix(".git")
                .trim('/')
            if (trimmed.isBlank() || '/' in trimmed) return null
            return trimmed.takeIf { SHORT_REPO_REGEX.matches(it) }
        }

        fun extractVersionNameFromGradle(gradleText: String): String? {
            val match = GRADLE_VERSION_REGEX.find(gradleText) ?: return null
            return match.groupValues.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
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
                url.startsWith("https://objects.githubusercontent.com/", ignoreCase = true) ||
                url.startsWith("https://raw.githubusercontent.com/", ignoreCase = true)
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
