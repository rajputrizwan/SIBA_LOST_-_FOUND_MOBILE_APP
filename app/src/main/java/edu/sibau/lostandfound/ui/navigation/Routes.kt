package edu.sibau.lostandfound.ui.navigation

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val HOME = "home"
    const val ADD_ITEM = "add_item"
    const val ITEM_DETAIL = "item_detail/{itemId}"
    const val EDIT_ITEM = "edit_item/{itemId}"
    const val SEARCH = "search"
    const val SAVED_ITEMS = "saved_items"
    const val MY_POSTS = "my_posts"
    const val PROFILE = "profile"
    const val EDIT_PROFILE = "edit_profile"
    const val ADMIN = "admin"
    const val REPORTED_POSTS = "reported_posts"
    const val ABOUT = "about"

    fun itemDetail(itemId: String) = "item_detail/$itemId"
    fun editItem(itemId: String) = "edit_item/$itemId"
}
