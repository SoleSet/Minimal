package com.example.platform.packages

import android.content.ComponentName
import android.os.UserHandle

data class InstalledApp(
    val componentKey: String,
    val packageName: String,
    val className: String,
    val originalLabel: String,
    val displayLabel: String,
    val userHandle: UserHandle?,
    val isWorkProfile: Boolean = false,
    val isPrivateSpace: Boolean = false,
    val installedAt: Long = 0L,
    val isFavorite: Boolean = false,
    val favoriteOrder: Int = 0,
    val isHidden: Boolean = false,
    val isInPrivateVault: Boolean = false,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L,
    val customIconKey: String? = null,
    val appCategory: Int = -1
) {
    val componentName: ComponentName
        get() = ComponentName(packageName, className)

    val sectionChar: Char
        get() {
            val first = displayLabel.trim().firstOrNull()?.uppercaseChar() ?: '#'
            return if (first in 'A'..'Z') first else '#'
        }
}

data class PrivateSpaceStatus(
    val isSupportedByOs: Boolean = false,
    val hasSystemPrivateProfile: Boolean = false,
    val isSystemPrivateLocked: Boolean = true,
    val isUnlocking: Boolean = false,
    val privateUserHandle: UserHandle? = null
)

data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val shortLabel: String,
    val longLabel: String,
    val userHandle: UserHandle
)

data class IconPackInfo(
    val packageName: String,
    val label: String
)

sealed class LaunchResult {
    data object Success : LaunchResult()
    data class Failure(val reason: String) : LaunchResult()
}

object AppSearchEngine {
    /**
     * Ranks applications by relevance:
     * 1. Exact label match (1000)
     * 2. Label starts with query (700)
     * 3. Any word in label starts with query (500)
     * 4. Label contains query (300)
     * 5. Package name contains query (150)
     * 6. Subsequence fuzzy match (80)
     * Plus usage frequency & favorite boosts for instant keyboard-first launching.
     */
    fun search(apps: List<InstalledApp>, rawQuery: String, includeHidden: Boolean = false): List<InstalledApp> {
        val query = rawQuery.trim().lowercase()
        val eligible = if (includeHidden) apps else apps.filterNot { it.isHidden }
        if (query.isEmpty()) return eligible

        return eligible.mapNotNull { app ->
            val score = scoreApp(app, query)
            if (score > 0) app to score else null
        }.sortedWith(
            compareByDescending<Pair<InstalledApp, Int>> { it.second }
                .thenBy { it.first.displayLabel.lowercase() }
        ).map { it.first }
    }

    fun scoreApp(app: InstalledApp, normalizedQuery: String): Int {
        if (normalizedQuery.isEmpty()) return 1
        val label = app.displayLabel.lowercase()
        val original = app.originalLabel.lowercase()
        val pkg = app.packageName.lowercase()

        var base = when {
            label == normalizedQuery || original == normalizedQuery -> 1000
            label.startsWith(normalizedQuery) -> 750
            original.startsWith(normalizedQuery) -> 700
            matchesWordPrefix(label, normalizedQuery) -> 550
            label.contains(normalizedQuery) -> 350
            original.contains(normalizedQuery) -> 300
            pkg.contains(normalizedQuery) -> 160
            isSubsequence(normalizedQuery, label) -> 90
            else -> 0
        }

        if (base == 0) return 0
        if (app.isFavorite) base += 35
        base += (app.launchCount.coerceAtMost(25) * 2)
        return base
    }

    private fun matchesWordPrefix(text: String, query: String): Boolean {
        return text.split(' ', '-', '_', '.').any { word ->
            word.isNotEmpty() && word.startsWith(query)
        }
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        if (needle.length > haystack.length) return false
        var ni = 0
        for (ch in haystack) {
            if (ni < needle.length && ch == needle[ni]) {
                ni++
            }
        }
        return ni == needle.length
    }
}
