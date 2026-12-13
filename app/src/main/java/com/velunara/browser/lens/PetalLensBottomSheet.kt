package com.velunara.browser.lens

import com.velunara.browser.ui.kit.IconButton
import com.velunara.browser.ui.kit.FilledTonalButton
import com.velunara.browser.ui.kit.Button
import android.net.Uri
import com.velunara.browser.ui.theme.VelunaraText
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.velunara.browser.R
import com.velunara.browser.compose.composable.VelunaraContainedLoadingIndicator
import com.velunara.browser.compose.mlkit.VelunaraImageScannerBridge
import com.velunara.browser.media.MediaFilterType
import com.velunara.browser.media.MediaItem
import com.velunara.browser.media.VelunaraMediaPickerManager
import com.velunara.browser.scanner.ScannerHost
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.containment.velunaraGroupSurfaceColor
import com.velunara.browser.ui.glass.rememberGlassSheen
import com.velunara.browser.ui.glass.rememberVelunaraGlassWallpaper
import com.velunara.browser.ui.theme.ExpressiveButtonShape
import com.velunara.browser.view.VelunaraToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Velunara Lens Sheet: allows scanning with camera or selecting images from device gallery to decode barcodes / QR codes directly using Velunara's local scanner.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraLensBottomSheet(
    autoSnapCamera: Boolean = false,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var mediaItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var hasPermission by remember { mutableStateOf(VelunaraMediaPickerManager.hasMediaPermissions(context)) }
    var isLoading by remember { mutableStateOf(false) }
    var showVelunaraScanner by rememberSaveable { mutableStateOf(false) }

    fun refreshGallery() {
        if (VelunaraMediaPickerManager.hasMediaPermissions(context)) {
            hasPermission = true
            coroutineScope.launch {
                isLoading = true
                val items = withContext(Dispatchers.IO) {
                    VelunaraMediaPickerManager.queryMedia(context, MediaFilterType.PHOTOS).distinctBy { it.uri.toString() }
                }
                mediaItems = items
                isLoading = false
            }
        } else {
            hasPermission = false
        }
    }

    LaunchedEffect(Unit) {
        refreshGallery()
    }

    fun openImageWithScanner(uri: Uri) {
        VelunaraImageScannerBridge.show(context, uri.toString())
        onDismissRequest()
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            openImageWithScanner(uri)
        }
    }

    val galleryChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            openImageWithScanner(uri)
        }
    }

    fun launchSafeGalleryPicker() {
        try {
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: Throwable) {
            try {
                galleryChooserLauncher.launch("image/*")
            } catch (_: Throwable) {
                VelunaraToast.show(context, "Unable to launch photo picker", Toast.LENGTH_SHORT)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val isGranted = perms.values.any { it }
        if (isGranted) {
            refreshGallery()
        } else {
            VelunaraToast.show(context, "Media permission is required to browse gallery photos", Toast.LENGTH_SHORT)
        }
    }

    // Auto-trigger snap camera feature if requested from widget or shortcut
    var didTriggerAutoCamera by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(autoSnapCamera) {
        if (autoSnapCamera && !didTriggerAutoCamera) {
            didTriggerAutoCamera = true
            (context as? androidx.activity.ComponentActivity)?.let {
                VelunaraLensBridge.showVelunaraScannerDirectly(it)
                onDismissRequest()
            }
        }
    }

    if (showVelunaraScanner) {
        LaunchedEffect(Unit) {
            (context as? androidx.activity.ComponentActivity)?.let {
                VelunaraLensBridge.showVelunaraScannerDirectly(it)
                onDismissRequest()
            }
            showVelunaraScanner = false
        }
    }

    val isLiquidGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val sheetShape = BottomSheetDefaults.ExpandedShape
    val glassWallpaper = rememberVelunaraGlassWallpaper()
    val sheetSheen = rememberGlassSheen(isLiquidGlass)
    val sheetDark = MaterialTheme.colorScheme.background.luminance() < .5f

    Surface(
        shape = sheetShape,
        color = if (isLiquidGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        CompositionLocalProvider(
            com.velunara.browser.ui.glass.LocalVelunaraGlassWallpaper provides
                (if (isLiquidGlass) glassWallpaper else com.velunara.browser.ui.glass.LocalVelunaraGlassWallpaper.current)
        ) {
            Box(Modifier.fillMaxWidth()) {
                if (isLiquidGlass) {
                    com.velunara.browser.ui.containment.VelunaraSheetGlassBackdrop(glassWallpaper, Modifier.matchParentSize())
                    Box(
                        Modifier
                            .matchParentSize()
                            .then(
                                if (!glassWallpaper.ready) Modifier.background(
                                    if (sheetDark) Color(0xE61A1C1E) else Color(0xE6F2F4F7), sheetShape
                                ) else Modifier
                            )
                            .liquidGlassChrome(sheetShape, enabled = true, sheenIntensity = sheetSheen)
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = ExpressiveButtonShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CenterFocusWeak,
                                        contentDescription = stringResource(R.string.ui_velunara_qr_scanner),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.ui_velunara_qr_scanner),
                                    style = VelunaraText.sheetTitle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.ui_select_a_photo_or_snap),
                                    style = VelunaraText.pageSubtitle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismissRequest,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.ui_close),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Action Buttons Row: Snap Photo & System File Picker
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Snap Photo Card
                        com.velunara.browser.ui.containment.VelunaraActionCard(
                            onClick = { showVelunaraScanner = true },
                            shape = com.velunara.browser.ui.containment.VelunaraContainmentShapes.HeroInner,
                            containerColor = if (isLiquidGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.weight(1f).height(84.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoCamera,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.ui_snap_photo),
                                        style = VelunaraText.cardTitle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.ui_use_camera),
                                        style = VelunaraText.cardBody,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Gallery File Picker Card
                        com.velunara.browser.ui.containment.VelunaraActionCard(
                            onClick = { launchSafeGalleryPicker() },
                            shape = com.velunara.browser.ui.containment.VelunaraContainmentShapes.HeroInner,
                            containerColor = if (isLiquidGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.weight(1f).height(84.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.secondary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FolderOpen,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.ui_android_system_picker),
                                        style = VelunaraText.cardTitle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.ui_photos_picker),
                                        style = VelunaraText.cardBody,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            try {
                                galleryChooserLauncher.launch("image/*")
                            } catch (_: Exception) {
                                VelunaraToast.show(context, "Cannot open gallery", Toast.LENGTH_SHORT)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().then(
                            if (isLiquidGlass) Modifier.liquidGlassChrome(RoundedCornerShape(16.dp), enabled = true) else Modifier
                        ),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (isLiquidGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ui_gallery_chooser))
                    }

                    // Builtin Photos Gallery Grid
                    if (!hasPermission) {
                        val permShape = RoundedCornerShape(20.dp)
                        Surface(
                            shape = permShape,
                            color = if (isLiquidGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth().then(
                                if (isLiquidGlass) Modifier.liquidGlassChrome(permShape, enabled = true) else Modifier
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = stringResource(R.string.ui_photo_gallery_access),
                                    style = VelunaraText.cardTitle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.ui_allow_velunara_browser_to_display),
                                    style = VelunaraText.cardBody,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = {
                                        permissionLauncher.launch(VelunaraMediaPickerManager.getRequiredMediaPermissions())
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.ui_grant_photo_access), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else if (isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            VelunaraContainedLoadingIndicator(size = 40.dp)
                        }
                    } else if (mediaItems.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = stringResource(R.string.ui_no_indexed_photos_found_in),
                                    style = VelunaraText.emptyState,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.ui_you_can_browse_your_device),
                                    style = VelunaraText.cardBody,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { launchSafeGalleryPicker() },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.ui_browse_photos_files), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.ui_recent_photos),
                            style = VelunaraText.sectionHeader,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.align(Alignment.Start)
                        )

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                        ) {
                            itemsIndexed(mediaItems, key = { index, item -> "${item.uri}_$index" }) { _, item ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            openImageWithScanner(item.uri)
                                        }
                                ) {
                                    AsyncImage(
                                        model = item.uri,
                                        contentDescription = item.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}
