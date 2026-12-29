package com.example.core.data.cloud

import android.os.Build
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    companion object {
        const val ADMIN_EMAIL = "ahmed.salahovich29@gmail.com"
        const val DEFAULT_UPDATE_HUB_URL =
            "https://ais-pre-dyxiw47wk7bd6p5idzrth3-468840643866.europe-west1.run.app"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    /**
     * Registers this user's profile and atomically increments app_stats/summary.totalUsers
     * exactly once per unique Google account (enforced server-side via install_registry existsAfter).
     */
    suspend fun syncUserAndRegisterInstall(preferredLanguage: String): Result<Unit> {
        var path = "users"
        return try {
            val user = auth.currentUser ?: error("User not signed in")
            val uid = user.uid
            val deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(100)
            val displayName = (user.displayName ?: "").take(100)
            val lang = if (preferredLanguage == "en") "en" else "ar"

            // 1. Upsert user profile (preserving createdAt if already exists)
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val existingUser = userRef.get().await()
            if (!existingUser.exists()) {
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName,
                        "appVersionCode" to BuildConfig.VERSION_CODE.toLong(),
                        "appVersionName" to BuildConfig.VERSION_NAME.take(32),
                        "deviceModel" to deviceModel,
                        "preferredLanguage" to lang,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userRef.update(
                    mapOf(
                        "displayName" to displayName,
                        "appVersionCode" to BuildConfig.VERSION_CODE.toLong(),
                        "appVersionName" to BuildConfig.VERSION_NAME.take(32),
                        "deviceModel" to deviceModel,
                        "preferredLanguage" to lang,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 2. Atomic unique install registration + global counter increment
            val installRef = db.collection("install_registry").document(uid)
            path = installRef.path
            val installSnap = installRef.get().await()
            if (!installSnap.exists()) {
                val statsRef = db.collection("app_stats").document("summary")
                val statsSnap = statsRef.get().await()
                val batch = db.batch()
                batch.set(
                    installRef,
                    mapOf(
                        "userId" to uid,
                        "appVersionCode" to BuildConfig.VERSION_CODE.toLong(),
                        "deviceModel" to deviceModel,
                        "installedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (!statsSnap.exists()) {
                    batch.set(
                        statsRef,
                        mapOf(
                            "totalUsers" to 1L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.update(
                        statsRef,
                        mapOf(
                            "totalUsers" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeAppStats(): Flow<AppStatsSummary?> = flow {
        val uid = requireUserId()
        val path = "app_stats/summary"
        emitAll(
            db.collection("app_stats").document("summary")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AppStatsSummary::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeLatestRelease(): Flow<AppReleaseInfo?> = flow {
        val uid = requireUserId()
        val path = "app_releases/latest"
        emitAll(
            db.collection("app_releases").document("latest")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AppReleaseInfo::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchLatestReleaseOnce(): Result<AppReleaseInfo?> {
        val path = "app_releases/latest"
        return try {
            requireUserId()
            val snap = db.collection("app_releases").document("latest").get().await()
            val release = if (snap.exists()) {
                snap.toObject(
                    AppReleaseInfo::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else null
            Result.success(release)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun publishRelease(
        versionCode: Long,
        versionName: String,
        changelogAr: String,
        changelogEn: String,
        downloadUrl: String,
        forceUpdate: Boolean,
        sha256: String = ""
    ): Result<Unit> {
        val path = "app_releases/latest"
        return try {
            val uid = requireUserId()
            require(isCurrentUserAdmin()) { "Only the verified app owner can publish updates." }
            require(versionCode in 1L..1_000_000L) { "Invalid versionCode" }
            require(versionName.trim().length in 1..32) { "Invalid versionName" }
            require(downloadUrl.trim().startsWith("https://") && downloadUrl.trim().length in 8..500) {
                "Update URL must start with https://"
            }

            val payload = mutableMapOf<String, Any>(
                "versionCode" to versionCode,
                "versionName" to versionName.trim(),
                "changelogAr" to changelogAr.trim().take(2000),
                "changelogEn" to changelogEn.trim().take(2000),
                "downloadUrl" to downloadUrl.trim(),
                "forceUpdate" to forceUpdate,
                "publishedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanHash = sha256.trim().take(128)
            if (cleanHash.isNotEmpty()) {
                payload["sha256"] = cleanHash
            }

            val docRef = db.collection("app_releases").document("latest")
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(payload).await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun backupDeviceAlias(macHash: String, customName: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val safeId = macHash.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64)
            require(safeId.length >= 4) { "Invalid device alias key" }
            val cleanName = customName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Custom name cannot be empty" }
            val docRef = db.collection("users").document(uid)
                .collection("router_aliases").document("mac_$safeId")
            path = docRef.path
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "customName" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "macHash" to safeId,
                        "customName" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
