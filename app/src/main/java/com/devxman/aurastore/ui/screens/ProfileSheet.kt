package com.devxman.aurastore.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.devxman.aurastore.data.model.UserSession
import com.devxman.aurastore.data.model.formatBytes
import com.devxman.aurastore.ui.components.GlassBadge
import com.devxman.aurastore.ui.components.GlassCard
import com.devxman.aurastore.ui.components.GlassSecondaryButton
import com.devxman.aurastore.ui.theme.AuroraCyan
import com.devxman.aurastore.ui.theme.AuroraEmerald
import com.devxman.aurastore.ui.theme.AuroraRed
import com.devxman.aurastore.ui.theme.MidnightBase
import com.devxman.aurastore.ui.theme.TextPrimary
import com.devxman.aurastore.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileBottomSheet(
    session: UserSession,
    isFirebaseConfigured: Boolean,
    cachedApkBytes: Long,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MidnightBase.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(
                        2.dp,
                        if (session.isAdmin) AuroraEmerald else AuroraCyan,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!session.photoUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = session.photoUrl,
                        contentDescription = "Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        error = {
                            Icon(Icons.Rounded.Person, null, tint = TextPrimary, modifier = Modifier.size(34.dp))
                        }
                    )
                } else {
                    Text(
                        text = session.displayName.firstOrNull()?.uppercase() ?: "A",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(text = session.displayName, style = MaterialTheme.typography.titleLarge)
            Text(
                text = session.email,
                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassBadge(
                    text = if (isFirebaseConfigured && !session.isDemoMode) "Google Verified" else "Preview Mode",
                    color = if (isFirebaseConfigured && !session.isDemoMode) AuroraEmerald else AuroraCyan
                )
                // Admin badge is STRICTLY invisible to non-admins
                if (session.isAdmin) {
                    GlassBadge(text = "Store Admin", color = AuroraEmerald)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CloudDone, null, tint = AuroraCyan, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Cached APKs", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(formatBytes(cachedApkBytes), style = MaterialTheme.typography.labelLarge)
                }

                // Admin Drive info is ONLY visible to admin
                if (session.isAdmin) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AdminPanelSettings, null, tint = AuroraEmerald, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Google Drive Upload", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            if (session.hasDriveAccess) "Connected" else "Tap Admin Tab",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = if (session.hasDriveAccess) AuroraEmerald else AuroraCyan
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            GlassSecondaryButton(
                text = "Sign Out",
                icon = Icons.Rounded.Logout,
                accentColor = AuroraRed,
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
