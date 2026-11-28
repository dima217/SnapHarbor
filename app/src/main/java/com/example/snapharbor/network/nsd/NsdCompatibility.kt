package com.example.snapharbor.network.nsd

import android.os.Build
import android.os.ext.SdkExtensions

object NsdCompatibility {

    fun supportsServiceInfoCallback(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
                (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                SdkExtensions.getExtensionVersion(
                                    Build.VERSION_CODES.TIRAMISU
                                ) >= 7
                        )
    }
}