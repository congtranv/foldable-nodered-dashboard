package com.congtranv.foldablenodered.dashboard.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.congtranv.foldablenodered.dashboard.data.ProfileRepository
import com.congtranv.foldablenodered.dashboard.model.DashboardProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    activity: Activity,
    repository: ProfileRepository,
    keepScreenOn: Boolean,
    isFullscreen: Boolean,
    onToggleKeepScreenOn: () -> Unit,
    onToggleFullscreen: () -> Unit
) {
    val posture by rememberDevicePosture(activity)
    var profiles by remember { mutableStateOf(repository.loadProfiles()) }
    var selectedId by remember {
        mutableStateOf(
            repository.getSelectedProfileId() ?: profiles.firstOrNull()?.id ?: ""
        )
    }
    val selectedProfile = profiles.find { it.id == selectedId } ?: profiles.first()

    var isLoading by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isVpnActive by remember { mutableStateOf(repository.isVpnActive()) }

    var showEditDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<DashboardProfile?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isVpnActive = repository.isVpnActive()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val controller = remember { WebViewController() }
    val webView = rememberPersistentWebView(
        controller = controller,
        initialUrl = selectedProfile.url,
        zoomPercent = selectedProfile.zoomPercent,
        onLoadingChanged = { loading, prog ->
            isLoading = loading
            progress = prog
        },
        onErrorChanged = { errorMessage = it }
    )

    BackHandler(enabled = controller.canGoBack()) {
        controller.goBack()
    }

    val selectProfile: (DashboardProfile) -> Unit = { profile ->
        selectedId = profile.id
        repository.setSelectedProfileId(profile.id)
        errorMessage = null
    }

    val webPane = remember {
        movableContentOf {
            DashboardWebViewPane(
                webView = webView,
                url = selectedProfile.url,
                zoomPercent = selectedProfile.zoomPercent,
                isLoading = isLoading,
                progress = progress,
                errorMessage = errorMessage,
                isVpnActive = isVpnActive,
                onRetry = {
                    isVpnActive = repository.isVpnActive()
                    errorMessage = null
                    controller.loadUrl(selectedProfile.url)
                },
                onEditUrl = {
                    editingProfile = selectedProfile
                    showEditDialog = true
                }
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        when (val currentPosture = posture) {
            is DevicePosture.BookPosture -> {
                BookModeLayout(
                    hingeBounds = currentPosture.hingeBounds,
                    profiles = profiles,
                    selectedProfile = selectedProfile,
                    isVpnActive = isVpnActive,
                    keepScreenOn = keepScreenOn,
                    isFullscreen = isFullscreen,
                    onSelectProfile = selectProfile,
                    onAddProfile = {
                        editingProfile = null
                        showEditDialog = true
                    },
                    onEditProfile = {
                        editingProfile = selectedProfile
                        showEditDialog = true
                    },
                    onReload = {
                        isVpnActive = repository.isVpnActive()
                        controller.reload()
                    },
                    onBack = { controller.goBack() },
                    onToggleKeepScreenOn = onToggleKeepScreenOn,
                    onToggleFullscreen = onToggleFullscreen,
                    webContent = { webPane() }
                )
            }

            is DevicePosture.TabletopPosture -> {
                TabletopModeLayout(
                    hingeBounds = currentPosture.hingeBounds,
                    profiles = profiles,
                    selectedProfile = selectedProfile,
                    isVpnActive = isVpnActive,
                    keepScreenOn = keepScreenOn,
                    isFullscreen = isFullscreen,
                    onSelectProfile = selectProfile,
                    onAddProfile = {
                        editingProfile = null
                        showEditDialog = true
                    },
                    onEditProfile = {
                        editingProfile = selectedProfile
                        showEditDialog = true
                    },
                    onReload = {
                        isVpnActive = repository.isVpnActive()
                        controller.reload()
                    },
                    onBack = { controller.goBack() },
                    onToggleKeepScreenOn = onToggleKeepScreenOn,
                    onToggleFullscreen = onToggleFullscreen,
                    webContent = { webPane() }
                )
            }

            DevicePosture.Expanded -> {
                ExpandedLayout(
                    profiles = profiles,
                    selectedProfile = selectedProfile,
                    isVpnActive = isVpnActive,
                    keepScreenOn = keepScreenOn,
                    isFullscreen = isFullscreen,
                    onSelectProfile = selectProfile,
                    onAddProfile = {
                        editingProfile = null
                        showEditDialog = true
                    },
                    onEditProfile = {
                        editingProfile = selectedProfile
                        showEditDialog = true
                    },
                    onReload = {
                        isVpnActive = repository.isVpnActive()
                        controller.reload()
                    },
                    onToggleKeepScreenOn = onToggleKeepScreenOn,
                    onToggleFullscreen = onToggleFullscreen,
                    webContent = { webPane() }
                )
            }

            DevicePosture.Compact -> {
                CompactLayout(
                    selectedProfile = selectedProfile,
                    isVpnActive = isVpnActive,
                    keepScreenOn = keepScreenOn,
                    isFullscreen = isFullscreen,
                    onEditProfile = {
                        editingProfile = selectedProfile
                        showEditDialog = true
                    },
                    onAddProfile = {
                        editingProfile = null
                        showEditDialog = true
                    },
                    onReload = {
                        isVpnActive = repository.isVpnActive()
                        controller.reload()
                    },
                    onToggleKeepScreenOn = onToggleKeepScreenOn,
                    onToggleFullscreen = onToggleFullscreen,
                    webContent = { webPane() }
                )
            }
        }
    }

    if (showEditDialog) {
        val target = editingProfile
        ProfileEditDialog(
            initial = target,
            onDismiss = { showEditDialog = false },
            onSave = { saved ->
                val updated = if (target == null) {
                    profiles + saved
                } else {
                    profiles.map { if (it.id == saved.id) saved else it }
                }
                profiles = updated
                repository.saveProfiles(updated)
                selectProfile(saved)
                errorMessage = null
                controller.loadUrl(saved.url)
                showEditDialog = false
            },
            onDelete = if (target != null && profiles.size > 1) {
                {
                    val updated = profiles.filterNot { it.id == target.id }
                    profiles = updated
                    repository.saveProfiles(updated)
                    if (selectedId == target.id) {
                        selectProfile(updated.first())
                    }
                    showEditDialog = false
                }
            } else {
                null
            }
        )
    }
}

@Composable
private fun BookModeLayout(
    hingeBounds: android.graphics.Rect,
    profiles: List<DashboardProfile>,
    selectedProfile: DashboardProfile,
    isVpnActive: Boolean,
    keepScreenOn: Boolean,
    isFullscreen: Boolean,
    onSelectProfile: (DashboardProfile) -> Unit,
    onAddProfile: () -> Unit,
    onEditProfile: () -> Unit,
    onReload: () -> Unit,
    onBack: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onToggleFullscreen: () -> Unit,
    webContent: @Composable () -> Unit
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val leftPaneWidth = with(density) { hingeBounds.left.toDp() }.coerceIn(220.dp, maxWidth * 0.45f)
        val hingeWidth = with(density) { hingeBounds.width().toDp() }.coerceAtLeast(12.dp)

        Row(modifier = Modifier.fillMaxSize()) {
            Surface(
                modifier = Modifier
                    .width(leftPaneWidth)
                    .fillMaxHeight(),
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Node-RED",
                            style = MaterialTheme.typography.titleLarge
                        )
                        VpnStatusChip(isVpnActive = isVpnActive)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        FilledTonalIconButton(onClick = onReload) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reload")
                        }
                        FilledTonalIconButton(onClick = onToggleFullscreen) {
                            Icon(
                                if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = "Fullscreen"
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Dashboards",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row {
                            IconButton(onClick = onEditProfile) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                            }
                            IconButton(onClick = onAddProfile) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add")
                            }
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(profiles, key = { it.id }) { profile ->
                            val selected = profile.id == selectedProfile.id
                            Card(
                                onClick = { onSelectProfile(profile) },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = profile.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = profile.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(hingeWidth))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                webContent()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TabletopModeLayout(
    hingeBounds: android.graphics.Rect,
    profiles: List<DashboardProfile>,
    selectedProfile: DashboardProfile,
    isVpnActive: Boolean,
    keepScreenOn: Boolean,
    isFullscreen: Boolean,
    onSelectProfile: (DashboardProfile) -> Unit,
    onAddProfile: () -> Unit,
    onEditProfile: () -> Unit,
    onReload: () -> Unit,
    onBack: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onToggleFullscreen: () -> Unit,
    webContent: @Composable () -> Unit
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val topPaneHeight = with(density) { hingeBounds.top.toDp() }.coerceIn(180.dp, maxHeight * 0.7f)
        val hingeHeight = with(density) { hingeBounds.height().toDp() }.coerceAtLeast(12.dp)

        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topPaneHeight)
            ) {
                webContent()
            }

            Spacer(modifier = Modifier.height(hingeHeight))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VpnStatusChip(isVpnActive = isVpnActive)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalIconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                            }
                            FilledTonalIconButton(onClick = onReload) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Reload")
                            }
                            FilledTonalIconButton(onClick = onEditProfile) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                            }
                            FilledTonalIconButton(onClick = onAddProfile) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add")
                            }
                            FilledTonalIconButton(onClick = onToggleFullscreen) {
                                Icon(
                                    if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = "Fullscreen"
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        profiles.forEach { profile ->
                            FilterChip(
                                selected = profile.id == selectedProfile.id,
                                onClick = { onSelectProfile(profile) },
                                label = { Text(profile.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpandedLayout(
    profiles: List<DashboardProfile>,
    selectedProfile: DashboardProfile,
    isVpnActive: Boolean,
    keepScreenOn: Boolean,
    isFullscreen: Boolean,
    onSelectProfile: (DashboardProfile) -> Unit,
    onAddProfile: () -> Unit,
    onEditProfile: () -> Unit,
    onReload: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onToggleFullscreen: () -> Unit,
    webContent: @Composable () -> Unit
) {
    var showSwitcher by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                if (!isFullscreen) {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable(enabled = profiles.size > 1) {
                                            showSwitcher = true
                                        }
                                    ) {
                                        Text(
                                            text = selectedProfile.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (profiles.size > 1) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDropDown,
                                                contentDescription = "Switch Dashboard"
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showSwitcher,
                                        onDismissRequest = { showSwitcher = false }
                                    ) {
                                        profiles.forEach { profile ->
                                            DropdownMenuItem(
                                                text = { Text(profile.name) },
                                                onClick = {
                                                    onSelectProfile(profile)
                                                    showSwitcher = false
                                                }
                                            )
                                        }
                                    }
                                }
                                VpnStatusChip(isVpnActive = isVpnActive)
                            }
                        },
                        actions = {
                            IconButton(onClick = onReload) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Reload")
                            }
                            IconButton(onClick = onEditProfile) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                            }
                            IconButton(onClick = onAddProfile) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add")
                            }
                            IconButton(onClick = onToggleFullscreen) {
                                Icon(Icons.Rounded.Fullscreen, contentDescription = "Fullscreen")
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                webContent()
            }
        }

        if (isFullscreen) {
            SmallFloatingActionButton(
                onClick = onToggleFullscreen,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit Fullscreen")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompactLayout(
    selectedProfile: DashboardProfile,
    isVpnActive: Boolean,
    keepScreenOn: Boolean,
    isFullscreen: Boolean,
    onEditProfile: () -> Unit,
    onAddProfile: () -> Unit,
    onReload: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onToggleFullscreen: () -> Unit,
    webContent: @Composable () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                if (!isFullscreen) {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = selectedProfile.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isVpnActive) "Tailscale Connected" else "Tailscale Off",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isVpnActive) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = onReload,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "Reload",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onEditProfile,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Edit",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onAddProfile,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = "Add",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onToggleFullscreen,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Fullscreen,
                                    contentDescription = "Fullscreen",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                webContent()
            }
        }

        if (isFullscreen) {
            SmallFloatingActionButton(
                onClick = onToggleFullscreen,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit Fullscreen")
            }
        }
    }
}

@Composable
private fun VpnStatusChip(isVpnActive: Boolean) {
    AssistChip(
        onClick = {},
        label = { Text(if (isVpnActive) "Tailscale ON" else "VPN OFF") },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.VpnKey,
                contentDescription = null,
                tint = if (isVpnActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            labelColor = if (isVpnActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
    )
}
