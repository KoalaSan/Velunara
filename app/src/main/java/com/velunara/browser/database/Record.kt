package com.velunara.browser.database

/**
 * @deprecated Legacy Velunara Browser model class. Use [HistoryBookmarkItem] instead.
 */
@Deprecated("Legacy Velunara Browser model class. Use HistoryBookmarkItem instead.")
open class Record : HistoryBookmarkItem {
    constructor() : super()
    constructor(title: String?, url: String?, time: Long, iconColor: Long) : super(title, url, time, iconColor)
    constructor(title: String?, url: String?, filename: String?, ordinal: Int) : super(title, url, filename, ordinal)
}
