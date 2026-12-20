package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AccountDataSource
import com.example.data.model.AiOutputRecord
import com.example.data.model.AiToolType
import com.example.data.model.ConnectionStatus
import com.example.data.model.ContentItem
import com.example.data.model.ContentLanguage
import com.example.data.model.ContentStatus
import com.example.data.model.GrowthNotification
import com.example.data.model.NotificationCategory
import com.example.data.model.TikTokAccount
import com.example.data.model.ViralUserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ViralGrowRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your ViralGrow AI workspace.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    suspend fun ensureUserProfile(): Result<Unit> {
        val current = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
        val uid = current.uid
        val path = "users/$uid"
        return try {
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "email" to (current.email ?: "").take(200),
                    "displayName" to (current.displayName ?: "Creator").take(160),
                    "photoUrl" to current.photoUrl?.toString()?.take(1000),
                    "preferredLanguage" to ContentLanguage.ENGLISH.name,
                    "demoModeEnabled" to true,
                    "remindersEnabled" to true,
                    "weeklyReportEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userDoc(uid).set(payload).await()
                // Seed one transparent welcome notification on first login
                addNotificationInternal(
                    uid = uid,
                    title = "Welcome to ViralGrow AI",
                    message = "Demo Mode is active with clearly labeled sample metrics. Add your TikTok username anytime — it stays Unverified until authorized OAuth succeeds.",
                    category = NotificationCategory.SYSTEM
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(): Flow<ViralUserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(ViralUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logIfActiveFirestoreError(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun updatePreferences(
        preferredLanguage: ContentLanguage? = null,
        demoModeEnabled: Boolean? = null,
        remindersEnabled: Boolean? = null,
        weeklyReportEnabled: Boolean? = null,
        activeAccountId: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            preferredLanguage?.let { updates["preferredLanguage"] = it.name }
            demoModeEnabled?.let { updates["demoModeEnabled"] = it }
            remindersEnabled?.let { updates["remindersEnabled"] = it }
            weeklyReportEnabled?.let { updates["weeklyReportEnabled"] = it }
            activeAccountId?.takeIf { it.isNotBlank() && it.length <= 128 }?.let {
                updates["activeAccountId"] = it
            }
            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeTikTokAccounts(): Flow<List<TikTokAccount>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/tiktok_accounts"
        emitAll(
            userDoc(uid).collection("tiktok_accounts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TikTokAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfActiveFirestoreError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addTikTokAccount(
        rawUsername: String,
        displayName: String,
        niche: String,
        bio: String?,
        markPendingOAuth: Boolean = false
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tiktok_accounts"
        return try {
            val uid = requireUserId()
            val cleaned = rawUsername.trim().replace(" ", "")
            val normalized = if (cleaned.startsWith("@")) cleaned else "@$cleaned"
            require(normalized.length in 2..64) { "Username must be between 2 and 64 characters." }
            val cleanDisplay = displayName.trim().ifBlank { normalized.removePrefix("@") }.take(100)
            val cleanNiche = niche.trim().ifBlank { "General Creator" }.take(80)
            val cleanBio = bio?.trim()?.takeIf { it.isNotEmpty() }?.take(300)

            val status = if (markPendingOAuth) ConnectionStatus.PENDING_OAUTH else ConnectionStatus.UNVERIFIED
            val docRef = userDoc(uid).collection("tiktok_accounts").document()
            docPath = docRef.path

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "username" to normalized,
                "displayName" to cleanDisplay,
                "niche" to cleanNiche,
                "bio" to cleanBio,
                "connectionStatus" to status.name,
                "dataSource" to AccountDataSource.NONE.name,
                "followersCount" to 0L,
                "followingCount" to 0L,
                "totalLikes" to 0L,
                "totalViews" to 0L,
                "totalComments" to 0L,
                "engagementRate" to 0.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            addNotificationInternal(
                uid = uid,
                title = "Added $normalized",
                message = "Profile saved as ${status.badge}. Analytics stay empty (never fabricated) until official TikTok OAuth connects.",
                category = NotificationCategory.ACCOUNT
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun requestOAuthHandshake(accountId: String, username: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tiktok_accounts/$accountId"
        return try {
            val uid = requireUserId()
            require(accountId.isNotBlank() && !accountId.startsWith("demo_")) {
                "Add a real account profile before requesting TikTok OAuth."
            }
            val docRef = userDoc(uid).collection("tiktok_accounts").document(accountId)
            docPath = docRef.path
            // Never claim CONNECTED without a real server-side TikTok OAuth token exchange
            docRef.update(
                mapOf(
                    "connectionStatus" to ConnectionStatus.PENDING_OAUTH.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            addNotificationInternal(
                uid = uid,
                title = "OAuth Pending for $username",
                message = "Official TikTok OAuth requires your server-side Client Key, Secret, and approved Redirect URI. Account stays unverified until OAuth succeeds.",
                category = NotificationCategory.ACCOUNT
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeTikTokAccount(accountId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tiktok_accounts/$accountId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("tiktok_accounts").document(accountId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeContentItems(): Flow<List<ContentItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/content_items"
        emitAll(
            userDoc(uid).collection("content_items")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ContentItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.scheduledDateIso.ifBlank { "9999-99-99" } }
                }
                .catch { error ->
                    logIfActiveFirestoreError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveContentItem(
        accountId: String,
        accountUsername: String,
        title: String,
        hook: String?,
        caption: String?,
        description: String?,
        hashtags: List<String>,
        language: ContentLanguage,
        status: ContentStatus,
        scheduledDateIso: String,
        scheduledTimeLabel: String,
        reminderEnabled: Boolean,
        niche: String?
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/content_items"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(160)
            require(cleanTitle.isNotEmpty()) { "Title cannot be empty." }
            val cleanAccountId = accountId.ifBlank { "general" }.take(128)
            val cleanUsername = accountUsername.ifBlank { "@creator" }.take(64)
            val cleanTags = hashtags.map { it.trim() }.filter { it.isNotEmpty() }.take(25)

            val docRef = userDoc(uid).collection("content_items").document()
            docPath = docRef.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "accountId" to cleanAccountId,
                "accountUsername" to cleanUsername,
                "title" to cleanTitle,
                "hook" to hook?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
                "caption" to caption?.trim()?.takeIf { it.isNotEmpty() }?.take(2200),
                "description" to description?.trim()?.takeIf { it.isNotEmpty() }?.take(2200),
                "hashtags" to cleanTags.takeIf { it.isNotEmpty() },
                "language" to language.name,
                "status" to status.name,
                "scheduledDateIso" to scheduledDateIso.trim().take(32),
                "scheduledTimeLabel" to scheduledTimeLabel.trim().take(32),
                "reminderEnabled" to reminderEnabled,
                "niche" to niche?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()

            if (reminderEnabled && status == ContentStatus.SCHEDULED) {
                addNotificationInternal(
                    uid = uid,
                    title = "Reminder Scheduled: $cleanTitle",
                    message = "Planned for $scheduledDateIso at $scheduledTimeLabel ($cleanUsername).",
                    category = NotificationCategory.REMINDER
                )
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateContentItemStatus(
        itemId: String,
        newStatus: ContentStatus,
        reminderEnabled: Boolean? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/content_items/$itemId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("content_items").document(itemId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            reminderEnabled?.let { updates["reminderEnabled"] = it }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteContentItem(itemId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/content_items/$itemId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("content_items").document(itemId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeAiOutputs(): Flow<List<AiOutputRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/ai_outputs"
        emitAll(
            userDoc(uid).collection("ai_outputs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AiOutputRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logIfActiveFirestoreError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveAiOutput(
        accountId: String?,
        accountUsername: String?,
        toolType: AiToolType,
        language: ContentLanguage,
        promptSummary: String,
        resultText: String,
        modelName: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ai_outputs"
        return try {
            val uid = requireUserId()
            val cleanResult = resultText.trim().take(12000)
            require(cleanResult.isNotEmpty()) { "AI output is empty." }
            val docRef = userDoc(uid).collection("ai_outputs").document()
            docPath = docRef.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "accountId" to accountId?.takeIf { it.isNotBlank() }?.take(128),
                "accountUsername" to accountUsername?.takeIf { it.isNotBlank() }?.take(64),
                "toolType" to toolType.name,
                "language" to language.name,
                "promptSummary" to promptSummary.trim().take(500),
                "resultText" to cleanResult,
                "modelName" to modelName.take(80),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAiOutput(outputId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ai_outputs/$outputId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("ai_outputs").document(outputId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeNotifications(): Flow<List<GrowthNotification>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/notifications"
        emitAll(
            userDoc(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GrowthNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logIfActiveFirestoreError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    private suspend fun addNotificationInternal(
        uid: String,
        title: String,
        message: String,
        category: NotificationCategory
    ) {
        val docRef = userDoc(uid).collection("notifications").document()
        val payload = mapOf(
            "userId" to uid,
            "title" to title.trim().take(140),
            "message" to message.trim().take(600),
            "category" to category.name,
            "read" to false,
            "createdAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("notifications").document(notificationId)
            docPath = docRef.path
            docRef.update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("notifications").document(notificationId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun logIfActiveFirestoreError(
        error: Throwable,
        uid: String,
        op: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
