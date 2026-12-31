package com.gamingfynn.qrbarcodescanner.ui.components

import com.gamingfynn.qrbarcodescanner.domain.model.ScanContent

sealed interface ScanAction {
    data class OpenBrowser(val url: String) : ScanAction
    data class CopyText(val text: String) : ScanAction
    data class SearchWeb(val query: String) : ScanAction
    data class CopyWifi(val wifi: ScanContent.Wifi) : ScanAction
    data class ConnectWifi(val wifi: ScanContent.Wifi) : ScanAction
    data class AddContact(val contact: ScanContent.Contact) : ScanAction
    data class SendEmail(val email: ScanContent.Email) : ScanAction
    data class Dial(val number: String) : ScanAction
}
