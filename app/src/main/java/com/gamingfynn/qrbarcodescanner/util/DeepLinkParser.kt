package com.gamingfynn.qrbarcodescanner.util

private const val DEEP_LINK_SCHEME = "qrscanner://"

internal fun deepLinkTarget(rawData: String?): String? {
    val data = rawData?.trim().orEmpty()
    if (!data.startsWith(DEEP_LINK_SCHEME, ignoreCase = true)) return null
    val target = data
        .substringAfter("://")
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')
        .lowercase()
    return target.takeIf { it == "scan" || it == "generate" }
}
