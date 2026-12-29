package com.example.core.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class AppUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val appVersionCode: Long = 1L,
    val appVersionName: String = "1.0.0",
    val deviceModel: String = "",
    val preferredLanguage: String = "ar",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppStatsSummary(
    @DocumentId val id: String = "",
    val totalUsers: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppReleaseInfo(
    @DocumentId val id: String = "",
    val versionCode: Long = 1L,
    val versionName: String = "1.0",
    val changelogAr: String = "",
    val changelogEn: String = "",
    val downloadUrl: String = "",
    val forceUpdate: Boolean = false,
    val sha256: String = "",
    val publishedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RouterAliasDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val macHash: String = "",
    val customName: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface CloudState<out T> {
    data object Loading : CloudState<Nothing>
    data class Success<T>(val data: T) : CloudState<T>
    data class Error(val message: String) : CloudState<Nothing>
}
