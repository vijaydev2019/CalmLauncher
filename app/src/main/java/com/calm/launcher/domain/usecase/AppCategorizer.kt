package com.calm.launcher.domain.usecase

import com.calm.launcher.domain.model.AppCategory
import com.calm.launcher.domain.model.AppCategory.*

/**
 * Offline, rule-based categorisation. Order of precedence:
 * 1. Games (FLAG_IS_GAME)
 * 2. Category declared by the app itself (ApplicationInfo.category)
 * 3. Keyword rules on package name + label
 * 4. Other
 */
object AppCategorizer {
    // Mirrors android.content.pm.ApplicationInfo.CATEGORY_* so this class has no Android dependency.
    private const val CAT_GAME = 0
    private const val CAT_AUDIO = 1
    private const val CAT_VIDEO = 2
    private const val CAT_IMAGE = 3
    private const val CAT_SOCIAL = 4
    private const val CAT_MAPS = 6
    private const val CAT_PRODUCTIVITY = 7

    private val rules: List<Pair<AppCategory, List<String>>> = listOf(
        FINANCE to listOf("bank", "paytm", "phonepe", "paisa", "gpay", "wallet", "upi", "finance", "invest", "stock", "zerodha", "groww", "paypal", "mutualfund"),
        SHOPPING to listOf("mshop", "flipkart", "shop", "myntra", "meesho", "ebay", "walmart", "aliexpress", "bigbasket", "blinkit", "zepto", "swiggy", "zomato", "instamart", "nykaa", "ajio", "etsy", "olx"),
        NAVIGATION to listOf("maps", "waze", "navigation", "navigator", "gps", "mapmyindia", "komoot"),
        TRAVEL to listOf("booking", "airbnb", "irctc", "makemytrip", "goibibo", "cleartrip", "tripadvisor", "expedia", "skyscanner", "flight", "hotel", "railway", "olacabs", "uber", "redbus", "ixigo", "travel"),
        PHOTOGRAPHY to listOf("camera", "gallery", "photo", "snapseed", "lightroom", "picsart", "vsco", "selfie"),
        COMMUNICATION to listOf("whatsapp", "telegram", "signal", "messag", "mms", "sms", "dialer", "phone", "contacts", "gmail", "android.gm", "mail", "outlook", "skype", "zoom", "meet", "viber", "discord", "truecaller", "wechat"),
        SOCIAL to listOf("facebook", "instagram", "twitter", "reddit", "snapchat", "linkedin", "pinterest", "tiktok", "threads", "tumblr", "mastodon", "bluesky", "quora", "sharechat"),
        ENTERTAINMENT to listOf("youtube", "netflix", "spotify", "music", "video", "hotstar", "avod", "jiocinema", "podcast", "audible", "twitch", "soundcloud", "gaana", "wynk", "vlc", "player", "movie", "cinema", "radio"),
        PRODUCTIVITY to listOf("docs", "sheets", "slides", "office", "word", "excel", "powerpoint", "notes", "keep", "calendar", "drive", "notion", "todo", "task", "onenote", "evernote", "trello", "slack", "onedrive", "dropbox", "pdf"),
        HEALTH_FITNESS to listOf("health", "fitness", "fitbit", "yoga", "meditation", "sleep", "workout", "strava", "healthifyme", "pedometer"),
        EDUCATION to listOf("duolingo", "coursera", "udemy", "khanacademy", "byju", "unacademy", "classroom", "dictionary", "quiz", "vedantu", "education", "study"),
        TOOLS to listOf("calculator", "clock", "settings", "files", "filemanager", "flashlight", "torch", "vending", "vpn", "scanner", "browser", "chrome", "firefox", "launcher", "keyboard", "inputmethod", "recorder", "compass", "translate", "weather", "wallpaper", "packageinstaller", "antivirus", "cleaner", "battery", "backup", "terminal"),
    )

    fun categorize(packageName: String, label: String, systemCategory: Int, isGame: Boolean): AppCategory {
        if (isGame || systemCategory == CAT_GAME) return GAMES
        fromSystem(systemCategory)?.let { return it }
        val haystack = "$packageName $label".lowercase()
        for ((category, keywords) in rules) {
            if (keywords.any { haystack.contains(it) }) return category
        }
        return OTHER
    }

    private fun fromSystem(c: Int): AppCategory? = when (c) {
        CAT_AUDIO, CAT_VIDEO -> ENTERTAINMENT
        CAT_IMAGE -> PHOTOGRAPHY
        CAT_SOCIAL -> SOCIAL
        CAT_MAPS -> NAVIGATION
        CAT_PRODUCTIVITY -> PRODUCTIVITY
        else -> null
    }
}
