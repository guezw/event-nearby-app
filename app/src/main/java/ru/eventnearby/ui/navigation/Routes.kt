package ru.eventnearby.ui.navigation

object Routes {
    const val LOGIN = "login"
    const val MAIN = "main"
    const val MAP = "map"
    const val FEED = "feed"
    const val FAVORITES = "favorites"
    const val PROFILE = "profile"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val ADMIN = "admin"
    const val CREATE_EVENT = "create_event"
    const val PICK_LOCATION = "pick_location"


    fun eventDetails(id: Int) = "event/$id"
    const val EVENT_DETAILS_PATTERN = "event/{eventId}"
}