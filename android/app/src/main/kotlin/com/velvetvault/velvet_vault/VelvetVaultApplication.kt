package com.velvetvault.velvetvaultgame

import android.app.Application
import android.util.Log
import com.appsflyer.AppsFlyerLib
import com.appsflyer.share.AppsFlyerConversionListener

fun logGameEvent(
    application: android.content.Context,
    name: String,
    values: Map<String, Any>,
) {
    runCatching {
        AppsFlyerLib.getInstance().logEvent(application, name, values)
    }
}

class VelvetVaultApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        val conversionListener = object : AppsFlyerConversionListener {
            override fun onConversionDataSuccess(data: MutableMap<String, Any>?) {
                val status = data?.get("af_status")?.toString().orEmpty()
                val attribution = when {
                    status.equals("Organic", ignoreCase = true) -> "organic"
                    status.equals("Non-organic", ignoreCase = true) -> "non_organic"
                    else -> "unknown"
                }
                getSharedPreferences(ATTRIBUTION_PREFS, MODE_PRIVATE)
                    .edit()
                    .putString(ATTRIBUTION_TYPE, attribution)
                    .putString(MEDIA_SOURCE, data?.get("media_source")?.toString().orEmpty())
                    .putString(CAMPAIGN, data?.get("campaign")?.toString().orEmpty())
                    .apply()
                Log.d(TAG, "Install attribution resolved: $attribution")
            }

            override fun onConversionDataFail(error: String?) {
                Log.w(TAG, "AppsFlyer conversion data failed: $error")
            }

        }

        AppsFlyerLib.getInstance().apply {
            init(BuildConfig.APPSFLYER_DEV_KEY, conversionListener, this@VelvetVaultApplication)
            start()
        }
    }

    companion object {
        private const val TAG = "VelvetVaultAttribution"
        const val ATTRIBUTION_PREFS = "appsflyer_attribution"
        const val ATTRIBUTION_TYPE = "install_attribution"
        const val MEDIA_SOURCE = "media_source"
        const val CAMPAIGN = "campaign"
    }
}
