package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.shopSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "shop_settings")

data class ShopSettings(
    val shopName: String = "PhoneCare Hub मोबाइल शॉप",
    val shopTagline: String = "नए व सेकंड-हैंड फोन • फास्ट रिपेयरिंग सेंटर",
    val phoneNumber: String = "+91 98765 43210",
    val whatsappNumber: String = "919876543210",
    val shopAddress: String = "मेन मार्केट रोड, शॉप नं. 12, जयपुर",
    val billFooterNote: String = "खरीदे गए सामान पर वारंटी बिल के साथ लागू। रिपेयर पार्ट्स पर 30 दिन की वारंटी।",
)

class ShopSettingsRepository(private val context: Context) {
    private object Keys {
        val SHOP_NAME = stringPreferencesKey("shop_name")
        val SHOP_TAGLINE = stringPreferencesKey("shop_tagline")
        val PHONE_NUMBER = stringPreferencesKey("phone_number")
        val WHATSAPP_NUMBER = stringPreferencesKey("whatsapp_number")
        val SHOP_ADDRESS = stringPreferencesKey("shop_address")
        val BILL_FOOTER = stringPreferencesKey("bill_footer")
    }

    val settingsFlow: Flow<ShopSettings> = context.shopSettingsDataStore.data.map { prefs ->
        val defaults = ShopSettings()
        ShopSettings(
            shopName = prefs[Keys.SHOP_NAME] ?: defaults.shopName,
            shopTagline = prefs[Keys.SHOP_TAGLINE] ?: defaults.shopTagline,
            phoneNumber = prefs[Keys.PHONE_NUMBER] ?: defaults.phoneNumber,
            whatsappNumber = prefs[Keys.WHATSAPP_NUMBER] ?: defaults.whatsappNumber,
            shopAddress = prefs[Keys.SHOP_ADDRESS] ?: defaults.shopAddress,
            billFooterNote = prefs[Keys.BILL_FOOTER] ?: defaults.billFooterNote,
        )
    }

    suspend fun saveSettings(settings: ShopSettings) {
        context.shopSettingsDataStore.edit { prefs ->
            prefs[Keys.SHOP_NAME] = settings.shopName.trim()
            prefs[Keys.SHOP_TAGLINE] = settings.shopTagline.trim()
            prefs[Keys.PHONE_NUMBER] = settings.phoneNumber.trim()
            prefs[Keys.WHATSAPP_NUMBER] = settings.whatsappNumber.filter { it.isDigit() }
            prefs[Keys.SHOP_ADDRESS] = settings.shopAddress.trim()
            prefs[Keys.BILL_FOOTER] = settings.billFooterNote.trim()
        }
    }
}
