package com.example.ui.drawer

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.UserProfile
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.DeepMidnight
import com.example.ui.theme.ElectricCyan
import com.example.viewmodel.WorkspaceRoute

@Composable
fun DrawerMenuContent(
    profile: UserProfile,
    userEmail: String?,
    activeRoute: WorkspaceRoute,
    onSelectRoute: (WorkspaceRoute) -> Unit,
    onSignOut: () -> Unit
) {
    val entries = listOf(
        Triple(WorkspaceRoute.STAGE, Icons.Default.Home, "AI Stage"),
        Triple(WorkspaceRoute.PROFILE, Icons.Default.AccountCircle, "Profile"),
        Triple(WorkspaceRoute.CAMERA_VISION, Icons.Default.CameraAlt, "Camera Vision"),
        Triple(WorkspaceRoute.CHAT, Icons.AutoMirrored.Filled.Chat, "Chat"),
        Triple(WorkspaceRoute.VOICE_ENGINE, Icons.Default.GraphicEq, "Voice Engine"),
        Triple(WorkspaceRoute.AI_MODEL, Icons.Default.AutoAwesome, "AI Model"),
        Triple(WorkspaceRoute.CONVERSATION, Icons.Default.History, "Conversation"),
        Triple(WorkspaceRoute.PREFERENCES, Icons.Default.Tune, "Preferences"),
        Triple(WorkspaceRoute.REMINDERS, Icons.Default.NotificationsActive, "Reminders"),
        Triple(WorkspaceRoute.MESS_BAZAR, Icons.Default.ShoppingBag, "Mess Bazar"),
        Triple(WorkspaceRoute.LOAN_TRACKER, Icons.Default.SwapHoriz, "Loan Tracker"),
        Triple(WorkspaceRoute.ABOUT, Icons.Default.Info, "About")
    )

    ModalDrawerSheet(
        drawerContainerColor = DeepMidnight,
        drawerContentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.width(304.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Drawer Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp, horizontal = 4.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_icon_fg),
                    contentDescription = "Tohid AI Logo",
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.companionName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "YOUR AI COMPANION",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                    if (!userEmail.isNullOrBlank()) {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(color = CyberOutline.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 6.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                entries.forEach { (route, icon, title) ->
                    DrawerNavRow(
                        icon = icon,
                        title = title,
                        isSelected = route == activeRoute,
                        testTag = "drawer_item_${route.name.lowercase()}",
                        onClick = { onSelectRoute(route) }
                    )
                }
            }

            HorizontalDivider(color = CyberOutline.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))

            Surface(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                color = CoralAlert.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("sign_out_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign out",
                        tint = CoralAlert,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Sign out",
                        style = MaterialTheme.typography.titleMedium,
                        color = CoralAlert
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = ElectricCyan.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Powered by Gemini AI & Cloud Sync",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@Composable
private fun DrawerNavRow(
    icon: ImageVector,
    title: String,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) CyberSurfaceElevated else Color.Transparent)
            .clickable { onClick() }
            .minimumInteractiveComponentSize()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(20.dp)
        )
    }
}
