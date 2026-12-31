package com.devxman.aurastore.data.store

import com.devxman.aurastore.BuildConfig
import com.devxman.aurastore.data.model.AppCategory
import com.devxman.aurastore.data.model.AppListing
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Manages the AuraStore app catalog via Cloud Firestore (`apps` collection).
 * Automatically falls back to a rich curated preview catalog when Firebase
 * (`google-services.json`) has not been linked yet so the app runs smoothly right away.
 */
class AppCatalogRepository {

    val isFirebaseConfigured: Boolean
        get() = BuildConfig.FIREBASE_CONFIGURED

    private val firestore: FirebaseFirestore?
        get() = if (isFirebaseConfigured) runCatching { FirebaseFirestore.getInstance() }.getOrNull() else null

    private val demoAppsFlow = MutableStateFlow(sampleCatalog())

    fun observeApps(includeUnpublished: Boolean = false): Flow<List<AppListing>> {
        val db = firestore ?: return demoAppsFlow.asStateFlow()

        return callbackFlow {
            val registration = db.collection(COLLECTION_APPS)
                .orderBy("updatedAtMillis", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(demoAppsFlow.value)
                        return@addSnapshotListener
                    }
                    val apps = snapshot?.documents.orEmpty().mapNotNull { doc ->
                        runCatching {
                            AppListing(
                                id = doc.id,
                                name = doc.getString("name").orEmpty(),
                                packageName = doc.getString("packageName").orEmpty(),
                                developer = doc.getString("developer") ?: "DevX-Man",
                                tagline = doc.getString("tagline").orEmpty(),
                                description = doc.getString("description").orEmpty(),
                                changelog = doc.getString("changelog").orEmpty(),
                                category = AppCategory.fromString(doc.getString("category")),
                                versionName = doc.getString("versionName") ?: "1.0.0",
                                versionCode = doc.getLong("versionCode") ?: 1L,
                                minSdk = (doc.getLong("minSdk") ?: 26L).toInt(),
                                sizeBytes = doc.getLong("sizeBytes") ?: 0L,
                                driveFileId = doc.getString("driveFileId").orEmpty(),
                                iconUrl = doc.getString("iconUrl").orEmpty(),
                                screenshotUrls = (doc.get("screenshotUrls") as? List<*>)
                                    ?.mapNotNull { it as? String }
                                    .orEmpty(),
                                rating = (doc.getDouble("rating") ?: 4.8).toFloat(),
                                downloadsCount = doc.getLong("downloadsCount") ?: 0L,
                                isFeatured = doc.getBoolean("isFeatured") ?: false,
                                isPublished = doc.getBoolean("isPublished") ?: true,
                                isVerified = doc.getBoolean("isVerified") ?: true,
                                accentStartHex = doc.getString("accentStartHex") ?: "#22D3EE",
                                accentEndHex = doc.getString("accentEndHex") ?: "#6366F1",
                                updatedAtMillis = doc.getLong("updatedAtMillis") ?: 0L,
                                createdByEmail = doc.getString("createdByEmail").orEmpty()
                            )
                        }.getOrNull()
                    }.filter { includeUnpublished || it.isPublished }
                    trySend(apps)
                }

            awaitClose { registration.remove() }
        }
    }

    suspend fun publishOrUpdateApp(app: AppListing): Result<AppListing> = runCatching {
        val docId = app.id.ifBlank { UUID.randomUUID().toString() }
        val finalApp = app.copy(id = docId, updatedAtMillis = System.currentTimeMillis())

        val db = firestore
        if (db == null) {
            val current = demoAppsFlow.value.toMutableList()
            val index = current.indexOfFirst { it.id == docId }
            if (index >= 0) current[index] = finalApp else current.add(0, finalApp)
            demoAppsFlow.value = current
            return@runCatching finalApp
        }

        val payload = hashMapOf(
            "name" to finalApp.name,
            "packageName" to finalApp.packageName,
            "developer" to finalApp.developer,
            "tagline" to finalApp.tagline,
            "description" to finalApp.description,
            "changelog" to finalApp.changelog,
            "category" to finalApp.category.name,
            "versionName" to finalApp.versionName,
            "versionCode" to finalApp.versionCode,
            "minSdk" to finalApp.minSdk,
            "sizeBytes" to finalApp.sizeBytes,
            "driveFileId" to finalApp.driveFileId,
            "iconUrl" to finalApp.iconUrl,
            "screenshotUrls" to finalApp.screenshotUrls,
            "rating" to finalApp.rating.toDouble(),
            "downloadsCount" to finalApp.downloadsCount,
            "isFeatured" to finalApp.isFeatured,
            "isPublished" to finalApp.isPublished,
            "isVerified" to finalApp.isVerified,
            "accentStartHex" to finalApp.accentStartHex,
            "accentEndHex" to finalApp.accentEndHex,
            "updatedAtMillis" to finalApp.updatedAtMillis,
            "createdByEmail" to finalApp.createdByEmail
        )

        db.collection(COLLECTION_APPS).document(docId).set(payload).await()
        finalApp
    }

    suspend fun togglePublished(appId: String, published: Boolean): Result<Unit> = runCatching {
        val db = firestore
        if (db == null) {
            demoAppsFlow.value = demoAppsFlow.value.map {
                if (it.id == appId) it.copy(isPublished = published) else it
            }
            return@runCatching
        }
        db.collection(COLLECTION_APPS).document(appId)
            .update("isPublished", published, "updatedAtMillis", System.currentTimeMillis())
            .await()
    }

    suspend fun toggleFeatured(appId: String, featured: Boolean): Result<Unit> = runCatching {
        val db = firestore
        if (db == null) {
            demoAppsFlow.value = demoAppsFlow.value.map {
                if (it.id == appId) it.copy(isFeatured = featured) else it
            }
            return@runCatching
        }
        db.collection(COLLECTION_APPS).document(appId)
            .update("isFeatured", featured, "updatedAtMillis", System.currentTimeMillis())
            .await()
    }

    suspend fun deleteApp(appId: String): Result<Unit> = runCatching {
        val db = firestore
        if (db == null) {
            demoAppsFlow.value = demoAppsFlow.value.filterNot { it.id == appId }
            return@runCatching
        }
        db.collection(COLLECTION_APPS).document(appId).delete().await()
    }

    suspend fun incrementDownloads(appId: String) {
        val db = firestore
        if (db == null) {
            demoAppsFlow.value = demoAppsFlow.value.map {
                if (it.id == appId) it.copy(downloadsCount = it.downloadsCount + 1) else it
            }
            return
        }
        runCatching {
            db.collection(COLLECTION_APPS).document(appId)
                .update("downloadsCount", FieldValue.increment(1L))
                .await()
        }
    }

    companion object {
        const val COLLECTION_APPS = "apps"

        fun sampleCatalog(): List<AppListing> = listOf(
            AppListing(
                id = "demo-nova-player",
                name = "Nova Player Pro",
                packageName = "com.devxman.novaplayer",
                developer = "DevX-Man Labs",
                tagline = "Spatial audio & lossless 4K glass player",
                description = "Experience ultra-smooth 120Hz media playback with hardware-accelerated HDR decoding, adaptive frosted mini-player, floating PiP, and zero ads. Built exclusively for AuraStore with instant in-app updates.",
                changelog = "• Added 10-band studio equalizer\n• Improved HDR10 tone mapping\n• Reduced battery consumption by 18%",
                category = AppCategory.MEDIA,
                versionName = "2.4.1",
                versionCode = 241,
                minSdk = 26,
                sizeBytes = 28_400_000L,
                driveFileId = "DEMO_NOVA_PLAYER",
                rating = 4.9f,
                downloadsCount = 14_820L,
                isFeatured = true,
                accentStartHex = "#22D3EE",
                accentEndHex = "#6366F1"
            ),
            AppListing(
                id = "demo-prism-launcher",
                name = "Prism Launcher",
                packageName = "com.devxman.prism",
                developer = "DevX-Man Studio",
                tagline = "Fluid glass gestures & adaptive dock",
                description = "A featherweight home screen replacement featuring translucent icon folders, dynamic aurora wallpaper tinting, silky spring physics, and customizable widget stacks.",
                changelog = "• New frosted folder blur presets\n• Faster app drawer indexing\n• Foldable & tablet grid support",
                category = AppCategory.UTILITIES,
                versionName = "1.9.0",
                versionCode = 190,
                minSdk = 26,
                sizeBytes = 16_200_000L,
                driveFileId = "DEMO_PRISM_LAUNCHER",
                rating = 4.8f,
                downloadsCount = 9_450L,
                isFeatured = true,
                accentStartHex = "#A855F7",
                accentEndHex = "#EC4899"
            ),
            AppListing(
                id = "demo-pulse-code",
                name = "Pulse Code Studio",
                packageName = "com.devxman.pulsecode",
                developer = "DevX-Man",
                tagline = "Mobile IDE with git diff & live preview",
                description = "Write Kotlin, Python, TypeScript, and Compose snippets right on your phone with blazing-fast syntax highlighting, terminal tabs, and one-tap GitHub sync.",
                changelog = "• Added Kotlin 2.0 snippets\n• Improved hardware keyboard shortcuts\n• Dark OLED glass theme refinement",
                category = AppCategory.DEV,
                versionName = "3.1.2",
                versionCode = 312,
                minSdk = 26,
                sizeBytes = 34_800_000L,
                driveFileId = "DEMO_PULSE_CODE",
                rating = 4.9f,
                downloadsCount = 6_310L,
                isFeatured = true,
                accentStartHex = "#34D399",
                accentEndHex = "#0EA5E9"
            ),
            AppListing(
                id = "demo-drift-rush",
                name = "Neon Drift Rush",
                packageName = "com.devxman.neondrift",
                developer = "Aurora Arcade",
                tagline = "120 FPS synthwave street racing",
                description = "Tear through rain-slick neon highways with responsive tilt/touch drift physics, customizable hypercars, and zero pay-to-win walls.",
                changelog = "• New Tokyo Skyway night track\n• 120Hz frame pacing optimizations",
                category = AppCategory.GAMES,
                versionName = "1.5.0",
                versionCode = 150,
                minSdk = 26,
                sizeBytes = 68_500_000L,
                driveFileId = "DEMO_DRIFT_RUSH",
                rating = 4.7f,
                downloadsCount = 22_900L,
                isFeatured = false,
                accentStartHex = "#F472B6",
                accentEndHex = "#8B5CF6"
            ),
            AppListing(
                id = "demo-zen-notes",
                name = "FlowNotes Glass",
                packageName = "com.devxman.flownotes",
                developer = "DevX-Man",
                tagline = "Fast encrypted markdown notes & tasks",
                description = "Capture thoughts instantly with voice-to-markdown, frosted sticky cards, offline encryption, and automatic cloud sync.",
                changelog = "• Added checklist progress badges\n• Faster fuzzy search",
                category = AppCategory.PRODUCTIVITY,
                versionName = "2.0.3",
                versionCode = 203,
                minSdk = 26,
                sizeBytes = 12_900_000L,
                driveFileId = "DEMO_FLOW_NOTES",
                rating = 4.8f,
                downloadsCount = 11_240L,
                isFeatured = false,
                accentStartHex = "#38BDF8",
                accentEndHex = "#34D399"
            ),
            AppListing(
                id = "demo-volt-tools",
                name = "Volt Device Suite",
                packageName = "com.devxman.volt",
                developer = "DevX-Man Tools",
                tagline = "Real-time FPS, battery health & network radar",
                description = "All-in-one hardware inspector and optimizer with live thermals overlay, charging wattage graph, Wi-Fi channel scanner, and APK backup tool.",
                changelog = "• Live charging speed wattage gauge\n• Improved thermal sensors on Android 15",
                category = AppCategory.TOOLS,
                versionName = "4.0.1",
                versionCode = 401,
                minSdk = 26,
                sizeBytes = 9_600_000L,
                driveFileId = "DEMO_VOLT_TOOLS",
                rating = 4.9f,
                downloadsCount = 18_600L,
                isFeatured = false,
                accentStartHex = "#FBBF24",
                accentEndHex = "#F97316"
            )
        )
    }
}
