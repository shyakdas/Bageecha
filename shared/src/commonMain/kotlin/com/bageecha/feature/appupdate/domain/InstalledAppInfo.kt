package com.bageecha.feature.appupdate.domain

import com.bageecha.core.config.RemoteNumber
import com.bageecha.core.config.RemoteText

/**
 * The installed build and which remote settings hold its platform's minimum version and store link.
 * [versionCode] is Android's versionCode or iOS's CFBundleVersion.
 */
data class InstalledAppInfo(
    val versionName: String,
    val versionCode: Int,
    val minSupportedVersionCode: RemoteNumber,
    val storeUrl: RemoteText,
) {
    companion object {
        fun android(versionName: String, versionCode: Int) = InstalledAppInfo(
            versionName = versionName,
            versionCode = versionCode,
            minSupportedVersionCode = RemoteNumber.MinSupportedVersionCodeAndroid,
            storeUrl = RemoteText.StoreUrlAndroid,
        )

        fun ios(versionName: String, versionCode: Int) = InstalledAppInfo(
            versionName = versionName,
            versionCode = versionCode,
            minSupportedVersionCode = RemoteNumber.MinSupportedVersionCodeIos,
            storeUrl = RemoteText.StoreUrlIos,
        )
    }
}
