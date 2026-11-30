package com.congtranv.foldablenodered.dashboard.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.congtranv.foldablenodered.dashboard.model.DashboardProfile
import org.json.JSONArray
import org.json.JSONObject

class ProfileRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadProfiles(): List<DashboardProfile> {
        val raw = prefs.getString(KEY_PROFILES, null)
        if (raw.isNullOrBlank()) {
            val defaults = listOf(
                DashboardProfile(
                    id = "default-pi3",
                    name = "Pi 3 Dashboard",
                    url = "http://100.64.0.1:1880/ui",
                    zoomPercent = 100
                ),
                DashboardProfile(
                    id = "default-pi3-v2",
                    name = "Pi 3 Dashboard 2.0",
                    url = "http://raspberrypi:1880/dashboard",
                    zoomPercent = 100
                )
            )
            saveProfiles(defaults)
            return defaults
        }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        DashboardProfile(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            url = obj.getString("url"),
                            zoomPercent = obj.optInt("zoomPercent", 100)
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun saveProfiles(profiles: List<DashboardProfile>) {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("url", p.url)
                    put("zoomPercent", p.zoomPercent)
                }
            )
        }
        prefs.edit().putString(KEY_PROFILES, arr.toString()).apply()
    }

    fun getSelectedProfileId(): String? = prefs.getString(KEY_SELECTED_ID, null)

    fun setSelectedProfileId(id: String) {
        prefs.edit().putString(KEY_SELECTED_ID, id).apply()
    }

    fun isKeepScreenOn(): Boolean = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)

    fun setKeepScreenOn(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, enabled).apply()
    }

    fun isVpnActive(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        return cm.allNetworks.any { network ->
            val caps = cm.getNetworkCapabilities(network) ?: return@any false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        }
    }

    companion object {
        private const val PREFS_NAME = "nodered_foldable_prefs"
        private const val KEY_PROFILES = "profiles_json"
        private const val KEY_SELECTED_ID = "selected_profile_id"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
    }
}
