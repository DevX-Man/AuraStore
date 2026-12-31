package com.devxman.aurastore.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devxman.aurastore.ui.components.GlassBadge
import com.devxman.aurastore.ui.components.GlassCard
import com.devxman.aurastore.ui.components.GlassPrimaryButton
import com.devxman.aurastore.ui.components.GlassSecondaryButton
import com.devxman.aurastore.ui.theme.AuroraCyan
import com.devxman.aurastore.ui.theme.AuroraEmerald
import com.devxman.aurastore.ui.theme.AuroraIndigo
import com.devxman.aurastore.ui.theme.AuroraViolet
import com.devxman.aurastore.ui.theme.TextPrimary
import com.devxman.aurastore.ui.theme.TextSecondary
import com.devxman.aurastore.ui.theme.TextTertiary

@Composable
fun AuthScreen(
    isFirebaseConfigured: Boolean,
    isSigningIn: Boolean,
    onGoogleSignInClick: () -> Unit,
    onPreviewModeClick: () -> Unit
) {
    val floatAnim = rememberInfiniteTransition(label = "logo_float")
    val offsetY by floatAnim.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_y"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Top floating glass prism brand mark
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .offset(y = offsetY.dp)
                    .size(104.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                AuroraCyan.copy(alpha = 0.28f),
                                AuroraIndigo.copy(alpha = 0.24f),
                                AuroraViolet.copy(alpha = 0.22f)
                            )
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.65f),
                                AuroraCyan.copy(alpha = 0.35f),
                                AuroraViolet.copy(alpha = 0.25f)
                            )
                        ),
                        shape = RoundedCornerShape(30.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "AuraStore",
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "AuraStore",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Next-gen frosted glass app store.\nDirect in-app APK downloads powered by Drive.",
                style = MaterialTheme.typography.bodyLarge.copy(color = TextSecondary),
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Feature highlights glass card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            FeatureRow(
                icon = Icons.Rounded.DownloadForOffline,
                accent = AuroraCyan,
                title = "100% In-App Transfers",
                subtitle = "Download & install APKs inside AuraStore — zero browser redirects."
            )
            Spacer(modifier = Modifier.height(14.dp))
            FeatureRow(
                icon = Icons.Rounded.CloudDone,
                accent = AuroraViolet,
                title = "Google Drive Cloud Storage",
                subtitle = "Fast, reliable APK hosting with automatic integrity checks."
            )
            Spacer(modifier = Modifier.height(14.dp))
            FeatureRow(
                icon = Icons.Rounded.VerifiedUser,
                accent = AuroraEmerald,
                title = "Firebase Verified Sign-In",
                subtitle = "Seamless Google account authentication & protected catalog."
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Sign-in CTA card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            borderAccent = AuroraCyan,
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Get Started",
                    style = MaterialTheme.typography.titleLarge
                )
                GlassBadge(
                    text = if (isFirebaseConfigured) "Firebase Live" else "Preview Build",
                    color = if (isFirebaseConfigured) AuroraEmerald else AuroraCyan
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isFirebaseConfigured) {
                    "Sign in with your Google account to browse, download, and install curated apps."
                } else {
                    "Add app/google-services.json to enable live Firebase Google Sign-In, or explore the full glassy UI in Preview Mode right now."
                },
                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
            )

            Spacer(modifier = Modifier.height(18.dp))

            GlassPrimaryButton(
                text = if (isSigningIn) "Signing in…" else "Continue with Google",
                icon = Icons.Rounded.Login,
                loading = isSigningIn,
                onClick = onGoogleSignInClick,
                modifier = Modifier.fillMaxWidth()
            )

            if (!isFirebaseConfigured) {
                Spacer(modifier = Modifier.height(12.dp))
                GlassSecondaryButton(
                    text = "Explore Store (Preview Mode)",
                    icon = Icons.Rounded.RocketLaunch,
                    onClick = onPreviewModeClick,
                    accentColor = AuroraCyan,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Protected by Firebase Auth & Encrypted HTTPS",
            style = MaterialTheme.typography.bodySmall.copy(color = TextTertiary),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.42f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
            )
        }
    }
}
