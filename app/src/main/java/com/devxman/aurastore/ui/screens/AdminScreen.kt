package com.devxman.aurastore.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.devxman.aurastore.data.AdminConfig
import com.devxman.aurastore.data.model.AppCategory
import com.devxman.aurastore.data.model.AppListing
import com.devxman.aurastore.data.model.ParsedApkMetadata
import com.devxman.aurastore.data.model.UploadState
import com.devxman.aurastore.data.model.UserSession
import com.devxman.aurastore.data.model.formatBytes
import com.devxman.aurastore.data.model.formatSpeed
import com.devxman.aurastore.ui.components.AppIconArtwork
import com.devxman.aurastore.ui.components.GlassBadge
import com.devxman.aurastore.ui.components.GlassCard
import com.devxman.aurastore.ui.components.GlassLinearProgress
import com.devxman.aurastore.ui.components.GlassPill
import com.devxman.aurastore.ui.components.GlassPrimaryButton
import com.devxman.aurastore.ui.components.GlassSecondaryButton
import com.devxman.aurastore.ui.theme.AuroraAmber
import com.devxman.aurastore.ui.theme.AuroraCyan
import com.devxman.aurastore.ui.theme.AuroraEmerald
import com.devxman.aurastore.ui.theme.AuroraIndigo
import com.devxman.aurastore.ui.theme.AuroraRed
import com.devxman.aurastore.ui.theme.AuroraViolet
import com.devxman.aurastore.ui.theme.MidnightBase
import com.devxman.aurastore.ui.theme.TextPrimary
import com.devxman.aurastore.ui.theme.TextSecondary
import com.devxman.aurastore.ui.theme.TextTertiary
import com.devxman.aurastore.ui.theme.parseHexColor

private val accentPresets = listOf(
    "#22D3EE" to "#6366F1",
    "#A855F7" to "#EC4899",
    "#34D399" to "#0EA5E9",
    "#FBBF24" to "#F97316",
    "#38BDF8" to "#818CF8",
    "#F472B6" to "#8B5CF6"
)

/**
 * Admin Control Panel — strictly restricted to AdminConfig.ADMIN_EMAIL.
 * Never rendered in navigation or reachable by any non-admin user.
 */
@Composable
fun AdminScreen(
    session: UserSession,
    allApps: List<AppListing>,
    parsedApk: ParsedApkMetadata?,
    uploadState: UploadState,
    onConnectDrive: () -> Unit,
    onApkPicked: (Uri) -> Unit,
    onClearParsedApk: () -> Unit,
    onPublishApp: (
        apkUri: Uri?,
        iconUri: Uri?,
        driveLinkOrId: String,
        name: String,
        packageName: String,
        developer: String,
        tagline: String,
        description: String,
        changelog: String,
        category: AppCategory,
        versionName: String,
        versionCode: Long,
        minSdk: Int,
        sizeBytes: Long,
        isFeatured: Boolean,
        isPublished: Boolean,
        accentStartHex: String,
        accentEndHex: String
    ) -> Unit,
    onCancelUpload: () -> Unit,
    onResetUploadState: () -> Unit,
    onTogglePublished: (AppListing) -> Unit,
    onToggleFeatured: (AppListing) -> Unit,
    onDeleteApp: (AppListing, Boolean) -> Unit
) {
    // Hard UI defense-in-depth guard
    if (!AdminConfig.isAdmin(session.email)) return

    var useDirectUpload by remember { mutableStateOf(true) }
    var pickedApkUri by remember { mutableStateOf<Uri?>(null) }
    var pickedIconUri by remember { mutableStateOf<Uri?>(null) }
    var driveLinkInput by remember { mutableStateOf("") }

    var name by remember { mutableStateOf("") }
    var packageName by remember { mutableStateOf("") }
    var developer by remember { mutableStateOf("DevX-Man") }
    var versionName by remember { mutableStateOf("1.0.0") }
    var versionCodeText by remember { mutableStateOf("1") }
    var minSdkText by remember { mutableStateOf("26") }
    var sizeMbText by remember { mutableStateOf("") }
    var tagline by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var changelog by remember { mutableStateOf("Initial release hosted on AuraStore via Google Drive.") }
    var selectedCategory by remember { mutableStateOf(AppCategory.TOOLS) }
    var isFeatured by remember { mutableStateOf(true) }
    var isPublished by remember { mutableStateOf(true) }
    var selectedAccentIndex by remember { mutableStateOf(0) }

    var appPendingDelete by remember { mutableStateOf<AppListing?>(null) }
    var alsoDeleteFromDrive by remember { mutableStateOf(true) }

    // Auto-fill form when an APK is parsed on-device
    LaunchedEffect(parsedApk) {
        if (parsedApk != null) {
            name = parsedApk.appName
            packageName = parsedApk.packageName
            versionName = parsedApk.versionName
            versionCodeText = parsedApk.versionCode.toString()
            minSdkText = parsedApk.minSdk.toString()
            sizeMbText = String.format("%.1f", parsedApk.sizeBytes / (1024.0 * 1024.0))
        }
    }

    // Clear form automatically after successful upload
    LaunchedEffect(uploadState) {
        if (uploadState is UploadState.Completed) {
            pickedApkUri = null
            pickedIconUri = null
            driveLinkInput = ""
            name = ""
            packageName = ""
            versionName = "1.0.0"
            versionCodeText = "1"
            sizeMbText = ""
            tagline = ""
            description = ""
        }
    }

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pickedApkUri = uri
            onApkPicked(uri)
        }
    }

    val iconPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pickedIconUri = uri
        }
    }

    val totalDownloads = allApps.sumOf { it.downloadsCount }
    val totalStorageBytes = allApps.sumOf { it.sizeBytes }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 118.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(listOf(AuroraEmerald.copy(0.35f), AuroraCyan.copy(0.28f)))
                            )
                            .border(1.dp, AuroraEmerald.copy(0.55f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, null, tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Admin Studio", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            session.email,
                            style = MaterialTheme.typography.labelSmall.copy(color = AuroraEmerald),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                GlassBadge(text = "Owner Only", color = AuroraEmerald)
            }
        }

        // Stats Grid
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminStatCard(
                    label = "Hosted Apps",
                    value = "${allApps.size}",
                    accent = AuroraCyan,
                    modifier = Modifier.weight(1f)
                )
                AdminStatCard(
                    label = "Downloads",
                    value = "$totalDownloads",
                    accent = AuroraViolet,
                    modifier = Modifier.weight(1f)
                )
                AdminStatCard(
                    label = "Drive Used",
                    value = formatBytes(totalStorageBytes),
                    accent = AuroraEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Google Drive Direct Connection Card
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                tintColor = if (session.hasDriveAccess) AuroraEmerald else AuroraCyan,
                borderAccent = if (session.hasDriveAccess) AuroraEmerald else AuroraCyan,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (session.hasDriveAccess) Icons.Rounded.CloudDone else Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            tint = if (session.hasDriveAccess) AuroraEmerald else AuroraCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (session.hasDriveAccess) "Google Drive Linked" else "Connect Google Drive",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Folder: ${AdminConfig.DRIVE_FOLDER_NAME} • In-App Upload",
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    GlassSecondaryButton(
                        text = if (session.hasDriveAccess) "Refresh" else "Link",
                        accentColor = if (session.hasDriveAccess) AuroraEmerald else AuroraCyan,
                        onClick = onConnectDrive
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        // Publish / Upload New APK Card
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Text("Host & Publish APK", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Everything uploads straight to Google Drive from inside AuraStore — zero browser redirects.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(14.dp))

                // Mode Switch Pills
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPill(
                        text = "Upload APK",
                        icon = Icons.Rounded.FolderOpen,
                        selected = useDirectUpload,
                        onClick = { useDirectUpload = true }
                    )
                    GlassPill(
                        text = "Drive Link / ID",
                        icon = Icons.Rounded.Link,
                        selected = !useDirectUpload,
                        onClick = { useDirectUpload = false }
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))

                if (useDirectUpload) {
                    GlassSecondaryButton(
                        text = if (parsedApk != null) "Selected: ${parsedApk.fileName}" else "Pick .apk File from Phone",
                        icon = Icons.Rounded.FolderOpen,
                        accentColor = if (parsedApk != null) AuroraEmerald else AuroraCyan,
                        onClick = {
                            apkPickerLauncher.launch(
                                arrayOf(
                                    "application/vnd.android.package-archive",
                                    "application/octet-stream",
                                    "*/*"
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (parsedApk != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(AuroraEmerald.copy(alpha = 0.12f))
                                .border(1.dp, AuroraEmerald.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            parsedApk.iconBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "APK Icon",
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(parsedApk.appName, style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary))
                                Text(
                                    "${parsedApk.packageName} • v${parsedApk.versionName} • ${formatBytes(parsedApk.sizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = AuroraEmerald),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = {
                                pickedApkUri = null
                                onClearParsedApk()
                            }) {
                                Icon(Icons.Rounded.Cancel, "Clear APK", tint = TextSecondary)
                            }
                        }
                    }
                } else {
                    GlassTextField(
                        value = driveLinkInput,
                        onValueChange = { driveLinkInput = it },
                        label = "Google Drive Share Link or File ID"
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Optional custom icon picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassSecondaryButton(
                        text = if (pickedIconUri != null) "Custom Icon Ready" else "Optional Icon Image",
                        icon = Icons.Rounded.Image,
                        accentColor = if (pickedIconUri != null) AuroraEmerald else TextSecondary,
                        onClick = { iconPickerLauncher.launch(arrayOf("image/*")) },
                        modifier = Modifier.weight(1f)
                    )
                    if (pickedIconUri != null) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, AuroraEmerald, RoundedCornerShape(14.dp))
                        ) {
                            SubcomposeAsyncImage(
                                model = pickedIconUri,
                                contentDescription = "Icon preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                GlassTextField(value = name, onValueChange = { name = it }, label = "App Name *")
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassTextField(
                        value = packageName,
                        onValueChange = { packageName = it },
                        label = "Package Name",
                        modifier = Modifier.weight(1.4f)
                    )
                    GlassTextField(
                        value = versionName,
                        onValueChange = { versionName = it },
                        label = "Version",
                        modifier = Modifier.weight(0.9f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassTextField(
                        value = developer,
                        onValueChange = { developer = it },
                        label = "Developer",
                        modifier = Modifier.weight(1.3f)
                    )
                    GlassTextField(
                        value = sizeMbText,
                        onValueChange = { sizeMbText = it },
                        label = "Size (MB)",
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                GlassTextField(value = tagline, onValueChange = { tagline = it }, label = "Short Tagline")
                Spacer(modifier = Modifier.height(10.dp))
                GlassTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Full Description",
                    singleLine = false,
                    minLines = 2
                )
                Spacer(modifier = Modifier.height(10.dp))
                GlassTextField(
                    value = changelog,
                    onValueChange = { changelog = it },
                    label = "What's New / Changelog",
                    singleLine = false,
                    minLines = 2
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text("Category", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AppCategory.entries.filter { it != AppCategory.ALL }) { cat ->
                        GlassPill(
                            text = cat.label,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Glass Theme Glow", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    accentPresets.forEachIndexed { idx, (s, e) ->
                        val active = idx == selectedAccentIndex
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(parseHexColor(s), parseHexColor(e)))
                                )
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) Color.White else Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape
                                )
                                .clickable { selectedAccentIndex = idx }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Feature in Hero Carousel", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isFeatured,
                        onCheckedChange = { isFeatured = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AuroraCyan)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Publish Immediately", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isPublished,
                        onCheckedChange = { isPublished = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AuroraEmerald)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Live Upload Progress or Publish CTA
                when (uploadState) {
                    is UploadState.Preparing -> {
                        GlassPrimaryButton(
                            text = uploadState.status,
                            loading = true,
                            onClick = {},
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    is UploadState.Uploading -> {
                        val pct = (uploadState.progress * 100).toInt()
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${uploadState.stage} • $pct%",
                                    style = MaterialTheme.typography.labelLarge.copy(color = AuroraCyan)
                                )
                                Text(
                                    formatSpeed(uploadState.speedBytesPerSec),
                                    style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            GlassLinearProgress(progress = uploadState.progress, height = 10.dp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "${formatBytes(uploadState.bytesSent)} / ${formatBytes(uploadState.totalBytes)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            GlassSecondaryButton(
                                text = "Cancel Upload",
                                icon = Icons.Rounded.Cancel,
                                accentColor = AuroraRed,
                                onClick = onCancelUpload,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    is UploadState.Completed -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(AuroraEmerald.copy(alpha = 0.16f))
                                .border(1.dp, AuroraEmerald.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = AuroraEmerald)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${uploadState.appName} is live!", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Drive ID: ${uploadState.driveFileId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(onClick = onResetUploadState) {
                                Text("New", color = AuroraEmerald)
                            }
                        }
                    }

                    else -> {
                        if (uploadState is UploadState.Failed) {
                            Text(
                                text = uploadState.message,
                                style = MaterialTheme.typography.bodySmall.copy(color = AuroraRed)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        val (accentStart, accentEnd) = accentPresets[selectedAccentIndex]
                        GlassPrimaryButton(
                            text = if (useDirectUpload) "Upload to Drive & Publish" else "Publish App to Store",
                            icon = Icons.Rounded.CloudUpload,
                            gradientColors = listOf(AuroraEmerald, AuroraCyan),
                            onClick = {
                                val computedBytes = parsedApk?.sizeBytes
                                    ?: ((sizeMbText.toDoubleOrNull() ?: 0.0) * 1024.0 * 1024.0).toLong()
                                onPublishApp(
                                    if (useDirectUpload) pickedApkUri else null,
                                    pickedIconUri,
                                    if (!useDirectUpload) driveLinkInput else "",
                                    name,
                                    packageName,
                                    developer,
                                    tagline,
                                    description,
                                    changelog,
                                    selectedCategory,
                                    versionName,
                                    versionCodeText.toLongOrNull() ?: 1L,
                                    minSdkText.toIntOrNull() ?: 26,
                                    computedBytes,
                                    isFeatured,
                                    isPublished,
                                    accentStart,
                                    accentEnd
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }

        // Manage Hosted Apps List
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Manage Hosted Apps", style = MaterialTheme.typography.titleLarge)
                GlassBadge(text = "${allApps.size}", color = AuroraCyan)
            }
        }

        items(allApps, key = { "admin_${it.id}" }) { app ->
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIconArtwork(app = app, size = 48.dp, cornerRadius = 14.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "v${app.versionName} • ${app.sizeFormatted} • ${app.downloadsCount} dl",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = if (app.isPublished) "Published" else "Hidden",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (app.isPublished) AuroraEmerald else TextTertiary
                            )
                        )
                    }
                    IconButton(onClick = { onToggleFeatured(app) }) {
                        Icon(
                            imageVector = if (app.isFeatured) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "Feature",
                            tint = if (app.isFeatured) AuroraAmber else TextTertiary
                        )
                    }
                    IconButton(onClick = { onTogglePublished(app) }) {
                        Icon(
                            imageVector = if (app.isPublished) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = "Toggle visibility",
                            tint = if (app.isPublished) AuroraCyan else TextTertiary
                        )
                    }
                    IconButton(onClick = {
                        alsoDeleteFromDrive = !app.isDemoOnly
                        appPendingDelete = app
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete",
                            tint = AuroraRed
                        )
                    }
                }
            }
        }
    }

    // Delete confirmation dialog
    appPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { appPendingDelete = null },
            containerColor = MidnightBase,
            title = { Text("Delete ${target.name}?", color = TextPrimary) },
            text = {
                Column {
                    Text(
                        "This removes the app from the AuraStore catalog immediately.",
                        color = TextSecondary
                    )
                    if (!target.isDemoOnly && !session.isDemoMode) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = alsoDeleteFromDrive,
                                onCheckedChange = { alsoDeleteFromDrive = it },
                                colors = CheckboxDefaults.colors(checkedColor = AuroraRed)
                            )
                            Text("Also delete APK from Google Drive", color = TextPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteApp(target, alsoDeleteFromDrive)
                        appPendingDelete = null
                    }
                ) {
                    Text("Delete", color = AuroraRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { appPendingDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AdminStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        tintColor = accent,
        contentPadding = PaddingValues(12.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            ),
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
            maxLines = 1
        )
    }
}

@Composable
private fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        singleLine = singleLine,
        minLines = minLines,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AuroraCyan,
            unfocusedBorderColor = Color.White.copy(alpha = 0.20f),
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedContainerColor = Color.White.copy(alpha = 0.08f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
            cursorColor = AuroraCyan,
            focusedLabelColor = AuroraCyan,
            unfocusedLabelColor = TextTertiary
        ),
        modifier = modifier.fillMaxWidth()
    )
}
