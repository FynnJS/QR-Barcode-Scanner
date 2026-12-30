package com.gamingfynn.qrbarcodescanner.util

internal fun normalizeVersionTag(rawTag: String): String {
    val trimmed = rawTag.trim()
    return if (trimmed.length > 1 && (trimmed[0] == 'v' || trimmed[0] == 'V') && trimmed[1].isDigit()) {
        trimmed.substring(1).trim()
    } else {
        trimmed
    }
}

internal fun isNewerVersion(current: String, latest: String): Boolean {
    val currentVersion = SemVer.parse(normalizeVersionTag(current)) ?: return false
    val latestVersion = SemVer.parse(normalizeVersionTag(latest)) ?: return false
    return latestVersion > currentVersion
}

internal fun parseLocalizedReleaseNotes(body: String): Map<String, String> {
    if (body.isBlank()) return emptyMap()

    val lines = body.lines()
    val sections = linkedMapOf<String, MutableList<String>>()
    var currentLanguage: String? = null

    for (line in lines) {
        val normalized = line
            .trim()
            .trimStart('#')
            .trim()
            .lowercase()

        val detectedLanguage = when {
            normalized in setOf(
                "de",
                "deutsch",
                "german",
                "changelog de",
                "anderungen",
                "aenderungen",
                "änderungen"
            ) -> "de"
            normalized in setOf("en", "english", "englisch", "changelog en", "changes") -> "en"
            normalized.startsWith("[de]") || normalized.startsWith("de:") -> "de"
            normalized.startsWith("[en]") || normalized.startsWith("en:") -> "en"
            else -> null
        }

        if (detectedLanguage != null) {
            currentLanguage = detectedLanguage
            sections.getOrPut(detectedLanguage) { mutableListOf() }
        } else if (currentLanguage != null) {
            sections.getOrPut(currentLanguage) { mutableListOf() }.add(line)
        }
    }

    return sections
        .mapValues { (_, value) -> value.joinToString("\n").trim() }
        .filterValues { it.isNotBlank() }
}

private data class SemVer(
    val core: List<Int>,
    val prerelease: List<String>?
) : Comparable<SemVer> {
    override fun compareTo(other: SemVer): Int {
        val coreLength = maxOf(core.size, other.core.size)
        for (index in 0 until coreLength) {
            val left = core.getOrElse(index) { 0 }
            val right = other.core.getOrElse(index) { 0 }
            if (left != right) return left.compareTo(right)
        }

        val leftPrerelease = prerelease
        val rightPrerelease = other.prerelease
        if (leftPrerelease == null && rightPrerelease == null) return 0
        if (leftPrerelease == null) return 1
        if (rightPrerelease == null) return -1

        val prereleaseLength = minOf(leftPrerelease.size, rightPrerelease.size)
        for (index in 0 until prereleaseLength) {
            val comparison = comparePrereleaseIdentifier(leftPrerelease[index], rightPrerelease[index])
            if (comparison != 0) return comparison
        }
        return leftPrerelease.size.compareTo(rightPrerelease.size)
    }

    companion object {
        fun parse(value: String): SemVer? {
            if (value.isBlank()) return null

            val withoutBuildMetadata = value.substringBefore('+')
            val prereleaseSeparator = withoutBuildMetadata.indexOf('-')
            val corePart = if (prereleaseSeparator >= 0) {
                withoutBuildMetadata.substring(0, prereleaseSeparator)
            } else {
                withoutBuildMetadata
            }
            val prereleasePart = if (prereleaseSeparator >= 0) {
                withoutBuildMetadata.substring(prereleaseSeparator + 1)
            } else {
                null
            }

            val core = mutableListOf<Int>()
            for (part in corePart.split('.')) {
                if (part.isEmpty() || !part.all { it in '0'..'9' }) return null
                core += part.toIntOrNull() ?: return null
            }

            val prerelease = if (prereleasePart != null) {
                if (prereleasePart.isBlank()) return null
                val identifiers = prereleasePart.split('.')
                if (identifiers.any { identifier ->
                        identifier.isEmpty() || !identifier.all { character ->
                            character in '0'..'9' ||
                                character in 'a'..'z' ||
                                character in 'A'..'Z' ||
                                character == '-'
                        }
                    }
                ) {
                    return null
                }
                identifiers
            } else {
                null
            }

            return SemVer(core, prerelease)
        }

        private fun comparePrereleaseIdentifier(left: String, right: String): Int {
            val leftNumeric = left.all { it in '0'..'9' }
            val rightNumeric = right.all { it in '0'..'9' }
            return when {
                leftNumeric && rightNumeric -> compareNumericIdentifiers(left, right)
                leftNumeric -> -1
                rightNumeric -> 1
                else -> left.compareTo(right)
            }
        }

        private fun compareNumericIdentifiers(left: String, right: String): Int {
            val normalizedLeft = left.trimStart('0').ifEmpty { "0" }
            val normalizedRight = right.trimStart('0').ifEmpty { "0" }
            if (normalizedLeft.length != normalizedRight.length) {
                return normalizedLeft.length.compareTo(normalizedRight.length)
            }
            return normalizedLeft.compareTo(normalizedRight)
        }
    }
}
