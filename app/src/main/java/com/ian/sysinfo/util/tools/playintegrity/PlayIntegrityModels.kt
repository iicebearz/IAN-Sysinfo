package com.ian.sysinfo.util.tools.playintegrity

import com.google.gson.annotations.SerializedName

data class PlayIntegrityResponse(
    @SerializedName("requestDetails") val requestDetails: RequestDetails? = null,
    @SerializedName("appIntegrity") val appIntegrity: AppIntegrity? = null,
    @SerializedName("deviceIntegrity") val deviceIntegrity: DeviceIntegrity? = null,
    @SerializedName("accountDetails") val accountDetails: AccountDetails? = null,
    @SerializedName("environmentDetails") val environmentDetails: EnvironmentDetails? = null,
)

data class RequestDetails(
    @SerializedName("requestPackageName") val requestPackageName: String? = null,
    @SerializedName("timestampMillis") val timestampMillis: Long? = null,
    @SerializedName("nonce") val nonce: String? = null,
)

data class AppIntegrity(
    @SerializedName("appRecognitionVerdict") val appRecognitionVerdict: String? = null,
    @SerializedName("packageName") val packageName: String? = null,
    @SerializedName("certificateSha256Digest") val certificateSha256Digest: List<String> = emptyList(),
    @SerializedName("versionCode") val versionCode: String? = null,
)

data class DeviceIntegrity(
    @SerializedName("deviceRecognitionVerdict") val deviceRecognitionVerdict: List<String> = emptyList(),
    @SerializedName("recentDeviceActivity") val recentDeviceActivity: RecentDeviceActivity? = null,
)

data class RecentDeviceActivity(
    @SerializedName("deviceActivityLevel") val deviceActivityLevel: String? = null,
)

data class AccountDetails(
    @SerializedName("appLicensingVerdict") val appLicensingVerdict: String? = null,
)

data class EnvironmentDetails(
    @SerializedName("playProtectVerdict") val playProtectVerdict: String? = null,
)

sealed class PlayIntegrityResult {
    data class Success(val response: PlayIntegrityResponse) : PlayIntegrityResult()
    data class Error(val message: String) : PlayIntegrityResult()
    data object Loading : PlayIntegrityResult()
    data object Idle : PlayIntegrityResult()
}
