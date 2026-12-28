package com.xhalo.app.feature.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xhalo.app.BuildConfig
import com.xhalo.app.core.data.SettingsRepository
import com.xhalo.app.core.display.DisplayCapabilities
import com.xhalo.app.core.ui.ChevronLeftGlyph
import com.xhalo.app.core.ui.ShieldGlyph
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSettingsScreen(
    displayCaps: DisplayCapabilities,
    repository: SettingsRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = cs.background,
                    titleContentColor = cs.onBackground
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        ChevronLeftGlyph(cs.onSurface, Modifier.size(22.dp))
                    }
                },
                title = {
                    Text(
                        text = "XHalo Settings",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Hardware & Display",
                    modifier = Modifier.padding(start = 8.dp, top = 4.dp),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary
                )
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)
                ) {
                    Column {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Display panel profile") },
                            supportingContent = { Text(displayCaps.recommendation, style = MaterialTheme.typography.bodySmall) },
                            trailingContent = {
                                Surface(shape = RoundedCornerShape(50), color = cs.primaryContainer) {
                                    Text(
                                        text = if (displayCaps.supportsHdr) "HDR" else "Standard",
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onPrimaryContainer
                                    )
                                }
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outlineVariant)
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Supported refresh rates") },
                            supportingContent = { Text(displayCaps.supportedRatesHz.joinToString(" · ") { "$it Hz" }) }
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Privacy & Permissions",
                    modifier = Modifier.padding(start = 8.dp, top = 6.dp),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary
                )
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)
                ) {
                    Column {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = { ShieldGlyph(cs.tertiary, Modifier.size(20.dp)) },
                            headlineContent = { Text("0 runtime permissions by default") },
                            supportingContent = {
                                Text("No Camera, Location, Contacts, Microphone, Bluetooth, or Internet. POST_NOTIFICATIONS is only requested if you enable an opt-in live service (Charge + Landscape prompt or Live Power widget).")
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outlineVariant)
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Install-time permissions") },
                            supportingContent = {
                                Text("SET_ALARM only — required by OEM Clock apps (e.g. ColorOS) so tapping Next Alarm opens the Clock app.")
                            }
                        )
                    }
                }
            }

            item {
                Text(
                    text = "App & Data",
                    modifier = Modifier.padding(start = 8.dp, top = 6.dp),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary
                )
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)
                ) {
                    Column {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Version") },
                            supportingContent = {
                                Text(
                                    "v${BuildConfig.VERSION_NAME} (${BuildConfig.BUILD_TYPE} · code ${BuildConfig.VERSION_CODE})"
                                )
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outlineVariant)
                        ListItem(
                            modifier = Modifier.clickable {
                                scope.launch {
                                    repository.resetAll()
                                    Toast.makeText(context, "XHalo settings reset to defaults", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Reset all preferences", color = cs.error) },
                            supportingContent = { Text("Restores StandBy & Power settings to factory defaults") },
                            trailingContent = {
                                TextButton(onClick = {
                                    scope.launch {
                                        repository.resetAll()
                                        Toast.makeText(context, "XHalo settings reset to defaults", Toast.LENGTH_SHORT).show()
                                    }
                                }) {
                                    Text("Reset", color = cs.error)
                                }
                            }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
