package com.example.data.remote.firestore

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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
import java.util.UUID

object AiRateLimiter {
    private val timestamps = ArrayDeque<Long>()

    @Synchronized
    fun checkAndRecord(maxPerMinute: Long): Boolean {
        val now = System.currentTimeMillis()
        val cutoff = now - 60_000L
        while (timestamps.isNotEmpty() && timestamps.first() < cutoff) {
            timestamps.removeFirst()
        }
        val limit = maxPerMinute.coerceIn(1L, 1000L).toInt()
        if (timestamps.size >= limit) return false
        timestamps.addLast(now)
        return true
    }
}

class PlatformFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUser(): FirebaseUser =
        auth.currentUser ?: throw IllegalStateException("Please sign in with Google first.")

    private fun newDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    suspend fun ensureUserAndOwnerBootstrap(
        user: FirebaseUser,
        preferredTheme: String = "DARK",
        preferredLanguage: String = "Auto-Detect"
    ): Result<CloudUserProfile> {
        val uid = user.uid
        val userPath = "users/$uid"
        return try {
            val isOwner = GoogleAuthManager.isOwnerEmail(user.email, user.isEmailVerified)
            val userDocRef = db.collection("users").document(uid)
            val existingSnap = userDocRef.get().await()

            if (isOwner) {
                val adminRef = db.collection("admins").document(uid)
                val adminSnap = adminRef.get().await()
                if (!adminSnap.exists()) {
                    adminRef.set(
                        mapOf(
                            "userId" to uid,
                            "email" to (user.email ?: GoogleAuthManager.BOOTSTRAPPED_OWNER_EMAIL),
                            "role" to "OWNER",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                val sysRef = db.collection("system_config").document("platform_flags")
                if (!sysRef.get().await().exists()) {
                    sysRef.set(PlatformSystemConfig(updatedBy = uid).toCreateMap()).await()
                }
            }

            if (!existingSnap.exists()) {
                val profile = CloudUserProfile(
                    userId = uid,
                    displayName = user.displayName?.takeIf { it.isNotBlank() }
                        ?: user.email?.substringBefore("@")
                        ?: "Nehastyle User",
                    email = user.email ?: "$uid@google-user.local",
                    photoUrl = user.photoUrl?.toString(),
                    role = if (isOwner) "OWNER" else "USER",
                    status = "ACTIVE",
                    preferredTheme = preferredTheme,
                    preferredLanguage = preferredLanguage
                )
                userDocRef.set(profile.toCreateMap()).await()
                logAuditEvent(
                    eventType = "AUTH",
                    severity = "INFO",
                    details = "Account initialized (${profile.role})"
                )
                Result.success(profile.copy(id = uid))
            } else {
                val existingProfile = existingSnap.toObject(
                    CloudUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: CloudUserProfile(id = uid, userId = uid)
                Result.success(existingProfile)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<CloudUserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .wrapFirestoreCatch(OperationType.GET, "users/$uid", uid)

    fun observeSystemConfig(uid: String): Flow<PlatformSystemConfig> =
        db.collection("system_config").document("platform_flags")
            .snapshots()
            .map { snap ->
                snap.toObject(PlatformSystemConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: PlatformSystemConfig()
            }
            .wrapFirestoreCatch(OperationType.GET, "system_config/platform_flags", uid)

    fun observeAllUsersForAdmin(uid: String): Flow<List<CloudUserProfile>> =
        db.collection("users")
            .snapshots()
            .map { it.toObjects(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .wrapFirestoreCatch(OperationType.LIST, "users", uid)

    fun observeAuditLogs(uid: String, isAdmin: Boolean): Flow<List<CloudAuditLog>> {
        val query: Query = if (isAdmin) {
            db.collection("audit_logs").orderBy("createdAt", Query.Direction.DESCENDING).limit(60)
        } else {
            db.collection("audit_logs").whereEqualTo("userId", uid).limit(40)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(CloudAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
            }
            .wrapFirestoreCatch(OperationType.LIST, "audit_logs", uid)
    }

    fun observeUserTodos(uid: String): Flow<List<CloudTodoTask>> =
        db.collection("users").document(uid).collection("todos")
            .snapshots()
            .map { snap ->
                snap.toObjects(CloudTodoTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
            }
            .wrapFirestoreCatch(OperationType.LIST, "users/$uid/todos", uid)

    fun observeUserWorkflows(uid: String): Flow<List<CloudWorkflow>> =
        db.collection("users").document(uid).collection("workflows")
            .snapshots()
            .map { snap ->
                snap.toObjects(CloudWorkflow::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
            }
            .wrapFirestoreCatch(OperationType.LIST, "users/$uid/workflows", uid)

    fun observeStudioHistory(uid: String): Flow<List<CloudStudioHistory>> =
        db.collection("users").document(uid).collection("studio_history")
            .snapshots()
            .map { snap ->
                snap.toObjects(CloudStudioHistory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
            }
            .wrapFirestoreCatch(OperationType.LIST, "users/$uid/studio_history", uid)

    fun observeUserBackups(uid: String): Flow<List<CloudBackupSnapshot>> =
        db.collection("users").document(uid).collection("backups")
            .snapshots()
            .map { snap ->
                snap.toObjects(CloudBackupSnapshot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
            }
            .wrapFirestoreCatch(OperationType.LIST, "users/$uid/backups", uid)

    fun observeUserMemories(uid: String): Flow<List<CloudMemory>> =
        db.collection("users").document(uid).collection("memories")
            .snapshots()
            .map { snap ->
                snap.toObjects(CloudMemory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
            }
            .wrapFirestoreCatch(OperationType.LIST, "users/$uid/memories", uid)

    suspend fun updateUserThemeAndLanguage(theme: AppThemeMode, languageLabel: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val user = requireUser()
            path = "users/${user.uid}"
            db.collection("users").document(user.uid).update(
                mapOf(
                    "preferredTheme" to theme.name,
                    "preferredLanguage" to languageLabel.take(40).ifBlank { "Auto-Detect" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addTodo(title: String, notes: String? = null, priority: TodoPriority = TodoPriority.MEDIUM, dueLabel: String? = null): Result<Unit> {
        var path = "users/unknown/todos"
        return try {
            val user = requireUser()
            val cleanTitle = title.trim()
            require(cleanTitle.isNotBlank()) { "Task title cannot be blank." }
            val docId = newDocId("todo")
            path = "users/${user.uid}/todos/$docId"
            val item = CloudTodoTask(
                userId = user.uid,
                title = cleanTitle,
                notes = notes?.takeIf { it.isNotBlank() },
                priority = priority.name,
                dueLabel = dueLabel?.takeIf { it.isNotBlank() },
                completed = false
            )
            db.document(path).set(item.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTodoCompleted(todoId: String, completed: Boolean): Result<Unit> {
        var path = "users/unknown/todos/$todoId"
        return try {
            val user = requireUser()
            path = "users/${user.uid}/todos/$todoId"
            db.document(path).update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTodo(todoId: String): Result<Unit> {
        var path = "users/unknown/todos/$todoId"
        return try {
            val user = requireUser()
            path = "users/${user.uid}/todos/$todoId"
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveWorkflow(
        name: String,
        triggerPhrase: String,
        triggerType: String,
        actionSteps: String,
        requireConfirmation: Boolean
    ): Result<Unit> {
        var path = "users/unknown/workflows"
        return try {
            val user = requireUser()
            val cleanName = name.trim()
            val cleanSteps = actionSteps.trim()
            val normalizedType = CloudWorkflow.normalizeTriggerType(triggerType)
            val resolvedTrigger = triggerPhrase.trim().ifBlank {
                when (normalizedType) {
                    "SCHEDULE" -> "Scheduled trigger"
                    "APP_EVENT" -> "App event trigger"
                    else -> "Manual trigger"
                }
            }
            require(cleanName.isNotBlank() && cleanSteps.isNotBlank()) {
                "Workflow name and action steps are required."
            }
            val docId = newDocId("wf")
            path = "users/${user.uid}/workflows/$docId"
            val wf = CloudWorkflow(
                userId = user.uid,
                name = cleanName,
                triggerPhrase = resolvedTrigger,
                triggerType = normalizedType,
                actionSteps = cleanSteps,
                enabled = true,
                requireConfirmation = requireConfirmation,
                runCount = 0L
            )
            db.document(path).set(wf.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWorkflowEnabled(workflowId: String, enabled: Boolean): Result<Unit> {
        var path = "users/unknown/workflows/$workflowId"
        return try {
            val user = requireUser()
            path = "users/${user.uid}/workflows/$workflowId"
            db.document(path).update(
                mapOf("enabled" to enabled, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementWorkflowRun(workflowId: String): Result<Unit> {
        var path = "users/unknown/workflows/$workflowId"
        return try {
            val user = requireUser()
            path = "users/${user.uid}/workflows/$workflowId"
            db.document(path).update(
                mapOf(
                    "runCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkflow(workflowId: String): Result<Unit> {
        var path = "users/unknown/workflows/$workflowId"
        return try {
            val user = requireUser()
            path = "users/${user.uid}/workflows/$workflowId"
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStudioHistory(
        studioType: StudioType,
        prompt: String,
        resultSummary: String,
        modelUsed: String
    ): Result<Unit> {
        var path = "users/unknown/studio_history"
        return try {
            val user = requireUser()
            val docId = newDocId("studio")
            path = "users/${user.uid}/studio_history/$docId"
            val entry = CloudStudioHistory(
                userId = user.uid,
                studioType = studioType.name,
                prompt = prompt,
                resultSummary = resultSummary,
                modelUsed = modelUsed
            )
            db.document(path).set(entry.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncMemoryToCloud(category: String, content: String, source: String): Result<Unit> {
        var path = "users/unknown/memories"
        return try {
            val user = requireUser()
            val cleanContent = content.trim()
            require(cleanContent.isNotBlank()) { "Memory content cannot be blank." }
            val docId = newDocId("mem")
            path = "users/${user.uid}/memories/$docId"
            val mem = CloudMemory(userId = user.uid, category = category, content = cleanContent, source = source)
            db.document(path).set(mem.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createCloudBackupSnapshot(
        label: String,
        memoriesCount: Long,
        todosCount: Long,
        workflowsCount: Long,
        summary: String
    ): Result<Unit> {
        var path = "users/unknown/backups"
        return try {
            val user = requireUser()
            val docId = newDocId("bkp")
            path = "users/${user.uid}/backups/$docId"
            val bkp = CloudBackupSnapshot(
                userId = user.uid,
                label = label,
                memoriesCount = memoriesCount,
                todosCount = todosCount,
                workflowsCount = workflowsCount,
                summary = summary
            )
            db.document(path).set(bkp.toCreateMap()).await()
            logAuditEvent("BACKUP", "INFO", "Created backup snapshot: $label ($memoriesCount memories, $todosCount todos)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSystemConfigAsAdmin(updated: PlatformSystemConfig): Result<Unit> {
        val path = "system_config/platform_flags"
        return try {
            val user = requireUser()
            val docRef = db.document(path)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(updated.copy(updatedBy = user.uid).toCreateMap()).await()
            } else {
                docRef.update(
                    mapOf(
                        "updatedBy" to user.uid,
                        "defaultAiModel" to updated.defaultAiModel.take(120).ifBlank { "gemini-3.8-flash" },
                        "defaultVoiceName" to updated.defaultVoiceName.take(120).ifBlank { "Rachel (Female)" },
                        "imageStudioEnabled" to updated.imageStudioEnabled,
                        "videoStudioEnabled" to updated.videoStudioEnabled,
                        "codingStudioEnabled" to updated.codingStudioEnabled,
                        "voiceStudioEnabled" to updated.voiceStudioEnabled,
                        "deviceControlEnabled" to updated.deviceControlEnabled,
                        "maintenanceMode" to updated.maintenanceMode,
                        "emergencyStopped" to updated.emergencyStopped,
                        "maxRequestsPerMinute" to updated.maxRequestsPerMinute.coerceIn(1L, 1000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAuditEvent("ADMIN", if (updated.emergencyStopped) "CRITICAL" else "INFO", "Updated platform system config (emergencyStop=${updated.emergencyStopped}, maintenance=${updated.maintenanceMode})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserRoleOrStatusAsAdmin(
        targetUser: CloudUserProfile,
        newRole: UserRole,
        newStatus: AccountStatus
    ): Result<Unit> {
        val path = "users/${targetUser.userId}"
        return try {
            requireUser()
            db.document(path).update(
                mapOf(
                    "role" to newRole.name,
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (newRole == UserRole.ADMIN || newRole == UserRole.OWNER) {
                val adminRef = db.collection("admins").document(targetUser.userId)
                val adminPayload = mapOf(
                    "userId" to targetUser.userId,
                    "email" to targetUser.email,
                    "role" to if (newRole == UserRole.OWNER) "OWNER" else "ADMIN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!adminRef.get().await().exists()) {
                    adminRef.set(adminPayload).await()
                } else {
                    adminRef.update(
                        mapOf(
                            "role" to if (newRole == UserRole.OWNER) "OWNER" else "ADMIN",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                val adminRef = db.collection("admins").document(targetUser.userId)
                if (adminRef.get().await().exists()) {
                    adminRef.delete().await()
                }
            }
            logAuditEvent("ADMIN", "WARN", "Changed user ${targetUser.email} role=${newRole.name}, status=${newStatus.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun logAuditEvent(eventType: String, severity: String, details: String): Result<Unit> {
        var path = "audit_logs"
        return try {
            val user = auth.currentUser ?: return Result.success(Unit)
            val docId = newDocId("log")
            path = "audit_logs/$docId"
            val log = CloudAuditLog(
                userId = user.uid,
                actorEmail = user.email ?: "${user.uid}@google-user.local",
                eventType = eventType,
                severity = severity,
                details = details
            )
            db.document(path).set(log.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun <T> Flow<T>.wrapFirestoreCatch(
        operationType: OperationType,
        path: String,
        uid: String
    ): Flow<T> = this.catch { error ->
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val exceptionToLog = fsErr ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }
}
