package com.example.ui.auth

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SpotifyBlack
import com.example.ui.theme.SpotifyCard
import com.example.ui.theme.SpotifyCardElevated
import com.example.ui.theme.SpotifyDeepBlack
import com.example.ui.theme.SpotifyGray
import com.example.ui.theme.SpotifyGreen
import com.example.ui.theme.SpotifyWhite
import com.example.ui.viewmodel.CloudSyncUiState

@Composable
fun AccountSignInScreen(
    isGuestMode: Boolean,
    userDisplayName: String?,
    userEmail: String?,
    cloudSyncState: CloudSyncUiState,
    bottomContentPadding: PaddingValues,
    onGoogleSignInCompleted: () -> Unit,
    onContinueAsGuest: () -> Unit,
    onSignOut: () -> Unit,
    onOpenThemePicker: () -> Unit
) {
    var statusMessage by remember { mutableStateOf<String?>(null) }
    val primaryAccent = MaterialTheme.colorScheme.primary
    val scrollState = rememberScrollState()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        lerp(SpotifyBlack, primaryAccent, 0.22f),
                        SpotifyBlack,
                        SpotifyDeepBlack
                    ),
                    startY = 0f,
                    endY = 720f
                )
            )
            .verticalScroll(scrollState)
            .padding(
                start = 20.dp,
                end = 20.dp,
                top = 18.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 28.dp
            )
            .testTag("auth_screen")
    ) {
        // Header badge
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(primaryAccent)
        ) {
            val initial = userDisplayName?.firstOrNull()?.uppercaseChar()?.toString()
            if (!isGuestMode && initial != null) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = SpotifyDeepBlack
                )
            } else {
                Icon(
                    imageVector = if (isGuestMode) Icons.Rounded.GraphicEq else Icons.Rounded.AccountCircle,
                    contentDescription = "الحساب وتسجيل الدخول",
                    tint = SpotifyDeepBlack,
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        Text(
            text = if (isGuestMode) "تسجيل الدخول والحساب" else (userDisplayName ?: "حساب Google"),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = SpotifyWhite,
            textAlign = TextAlign.Center
        )

        Text(
            text = if (isGuestMode) {
                "تعمل حالياً بوضع الضيف محلياً على جهازك — يمكنك الدخول بحساب Google في أي وقت أو الاستمرار كضيف."
            } else {
                userEmail.orEmpty().ifBlank { "حسابك متزامن مع السحابة" }
            },
            style = MaterialTheme.typography.bodyMedium,
            color = SpotifyGray,
            textAlign = TextAlign.Center
        )

        // Status Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SpotifyCardElevated,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                val (statusIcon, statusTitle, statusSubtitle) = when (cloudSyncState) {
                    CloudSyncUiState.GuestLocalOnly -> Triple(
                        Icons.Rounded.PersonOutline,
                        "وضع الضيف نشط (محلي)",
                        "أغانيك، تنزيلاتك، وألبوماتك محفوظة على جهازك وتعمل بدون إنترنت."
                    )
                    CloudSyncUiState.Syncing -> Triple(
                        Icons.Rounded.CloudSync,
                        "جاري المزامنة مع السحابة...",
                        "يتم تحديث مفضلتك وألبوماتك على حساب Google."
                    )
                    is CloudSyncUiState.Synced -> Triple(
                        Icons.Rounded.CloudDone,
                        "المزامنة السحابية مفعّلة",
                        "محفوظ سحابياً: ${cloudSyncState.savedTracksCount} أغنية و ${cloudSyncState.cloudAlbumsCount} ألبوم"
                    )
                    is CloudSyncUiState.Error -> Triple(
                        Icons.Rounded.CloudSync,
                        "تنبيه المزامنة",
                        cloudSyncState.message
                    )
                }
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = primaryAccent,
                    modifier = Modifier.size(28.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SpotifyWhite
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = statusSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = SpotifyGray
                    )
                }
            }
        }

        // Feedback / diagnostic banner for Google Sign-In
        if (!statusMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_error_banner")
            ) {
                Text(
                    text = statusMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Sign-In / Guest Mode Actions
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SpotifyCard,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "اختر طريقة الدخول",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = SpotifyWhite
                )

                if (isGuestMode) {
                    GoogleSignInButton(
                        text = "تسجيل الدخول بحساب Google",
                        onAuthSuccess = {
                            statusMessage = null
                            onGoogleSignInCompleted()
                        },
                        onAuthError = { msg -> statusMessage = msg },
                        onAuthCancelled = { reason -> statusMessage = reason }
                    )

                    OutlinedButton(
                        onClick = {
                            statusMessage = null
                            onContinueAsGuest()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("guest_mode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonOutline,
                            contentDescription = null,
                            tint = SpotifyWhite
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "المتابعة كضيف (وضع الضيف)",
                            style = MaterialTheme.typography.titleMedium,
                            color = SpotifyWhite
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            statusMessage = null
                            onContinueAsGuest()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("guest_mode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonOutline,
                            contentDescription = null,
                            tint = SpotifyWhite
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "التبديل إلى وضع الضيف",
                            style = MaterialTheme.typography.titleMedium,
                            color = SpotifyWhite
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            statusMessage = null
                            onSignOut()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "تسجيل الخروج والبقاء كضيف",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Theme shortcut & benefits card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SpotifyCard,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                AuthFeatureRow(
                    icon = Icons.Rounded.Public,
                    text = "بحث شامل في جميع أغاني العالم وفونك تيكتوك مجاناً"
                )
                AuthFeatureRow(
                    icon = Icons.Rounded.DownloadDone,
                    text = "تنزيل الأغاني والألبومات للاستماع بدون إنترنت"
                )
                AuthFeatureRow(
                    icon = Icons.Rounded.CloudDone,
                    text = "مزامنة مفضلتك وألبوماتك وثيمات Spicetify عبر السحابة عند تسجيل الدخول"
                )

                OutlinedButton(
                    onClick = onOpenThemePicker,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("account_theme_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = primaryAccent
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "تغيير ألوان Spicetify",
                        style = MaterialTheme.typography.titleSmall,
                        color = SpotifyWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SpotifyGreen,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = SpotifyWhite
        )
    }
}
