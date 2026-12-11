package lv.koranotis.app.ui.navigation

object Routes {
    const val LIBRARY = "library"
    const val CATEGORIES = "categories"
    const val CONCERTS = "concerts"
    const val CONCERT_DETAIL = "concert/{programId}"
    const val VIEWER = "viewer/{songId}?startPage={startPage}"
    const val EDIT = "edit/{songId}/{pageId}"
    const val SCAN = "scan"
    const val SCAN_CAMERA = "scan/camera"
    const val SCAN_CORNERS = "scan/corners"

    fun concertDetail(programId: Long) = "concert/$programId"
    fun viewer(songId: Long, startPage: Int = 0) = "viewer/$songId?startPage=$startPage"
    fun edit(songId: Long, pageId: Long) = "edit/$songId/$pageId"
}
