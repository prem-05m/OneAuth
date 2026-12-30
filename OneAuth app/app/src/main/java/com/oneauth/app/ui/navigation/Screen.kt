package com.oneauth.app.ui.navigation
sealed class Screen(val route: String) {
    object Lock : Screen("lock")
    object Auth : Screen("auth")
    object Passwords : Screen("passwords")
    object Settings : Screen("settings")
    object ScanQr : Screen("scan_qr")
    object Backup : Screen("backup")
    object Restore : Screen("restore")
    object SyncPC : Screen("sync_pc")
    object ShareSecret : Screen("share_secret/{accountId}") {
        fun createRoute(accountId: String) = "share_secret/$accountId"
    }
    object ImportShared : Screen("import_shared?data={data}") {
        fun createRoute(data: String) = "import_shared?data=$data"
    }
}
