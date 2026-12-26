/*
 * VelunaraWallpaperSheet.kt
 * Material 3 Expressive wallpaper selection sheet.
 * Features:
 * - Built-in image cropper matching specific home screen scale & aspect ratio.
 * - Device storage photo & video picker.
 * - Universal Stride Slider (VelunaraSlider) for fine-grain Dim and Frosted Glass Blur.
 * - Live wallpaper frosted glass real-time blur.
 * - Rich catalog of curated static and dynamic live wallpapers.
 *
 * Copyright (c) 2026 Velunara Browser
 */

package com.velunara.browser.ui.components

import com.velunara.browser.ui.theme.ExpressiveButtonShape
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.FilterChip
import com.velunara.browser.ui.kit.FilledTonalButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.velunara.browser.ui.theme.VelunaraText
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.velunara.browser.compose.composable.VelunaraContainedLoadingIndicator
import com.velunara.browser.wallpaper.VelunaraVideoThumbs
import com.velunara.browser.wallpaper.CommonsWallpaperCatalog
import androidx.activity.ComponentActivity
import android.content.ContextWrapper
import com.velunara.browser.compose.file.VelunaraFilePickerBridge
import com.velunara.browser.haptics.VelunaraHapticEngine
import com.velunara.browser.wallpaper.VelunaraWallpaperManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R

import android.graphics.Bitmap
import coil.request.ImageRequest
import com.velunara.browser.ui.containment.liquidGlassChrome

data class WallpaperPreset(
    val id: String,
    val title: String,
    val category: String,
    val thumbUrl: String,
    val fullUrl: String,
    val isVideo: Boolean = false,
    @androidx.annotation.StringRes val titleRes: Int = 0
)

val WALLPAPER_CATEGORIES = listOf(
    "All",
    "E-girl",
    "Gothic",
    "Anime",
    "Velunara",
    "Live Video",
    "Commons",
    "Nature",
    "Minimal & Dark",
    "Space & Neon",
    "Abstract",
    "City",
    "Mountains",
    "Ocean",
    "Flowers",
    "Technology"
)

private fun brandWallpaper(id: String, category: String, titleRes: Int): WallpaperPreset {
    val uri = "android.resource://" + com.velunara.browser.BuildConfig.APPLICATION_ID + "/drawable/velunara_wallpaper_$id"
    return WallpaperPreset("velunara_$id", category, category, uri, uri, titleRes = titleRes)
}

private fun animatedBrandWallpapers(
    theme: String,
    category: String,
    titles: List<Int>
): List<WallpaperPreset> = titles.mapIndexed { index, titleRes ->
    val uri = "velunara:animated:$theme:$index"
    WallpaperPreset("velunara_motion_${theme}_$index", category, category, uri, uri, titleRes = titleRes)
}

val PRESET_WALLPAPERS = listOf(
    brandWallpaper("violeta", "Velunara", R.string.design_wallpaper_violeta),
    brandWallpaper("egirl", "E-girl", R.string.design_wallpaper_egirl),
    brandWallpaper("gotico", "Gothic", R.string.design_wallpaper_gotico),
    brandWallpaper("anime", "Anime", R.string.design_wallpaper_anime),
    brandWallpaper("minimalista", "Minimal & Dark", R.string.design_wallpaper_minimalista),
    *animatedBrandWallpapers("egirl", "E-girl", listOf(
        R.string.wallpaper_egirl_motion_1, R.string.wallpaper_egirl_motion_2,
        R.string.wallpaper_egirl_motion_3, R.string.wallpaper_egirl_motion_4,
        R.string.wallpaper_egirl_motion_5
    )).toTypedArray(),
    *animatedBrandWallpapers("gothic", "Gothic", listOf(
        R.string.wallpaper_gothic_motion_1, R.string.wallpaper_gothic_motion_2,
        R.string.wallpaper_gothic_motion_3, R.string.wallpaper_gothic_motion_4,
        R.string.wallpaper_gothic_motion_5
    )).toTypedArray(),
    *animatedBrandWallpapers("anime", "Anime", listOf(
        R.string.wallpaper_anime_motion_1, R.string.wallpaper_anime_motion_2,
        R.string.wallpaper_anime_motion_3, R.string.wallpaper_anime_motion_4,
        R.string.wallpaper_anime_motion_5
    )).toTypedArray(),
    // Live Video & Animated Wallpapers (from omni-browser & velunara)
    WallpaperPreset(
        id = "w_live_ocean",
        title = "Ocean Waves",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=400",
        fullUrl = "https://videos.pexels.com/video-files/5853147/5853147-hd_2048_1080_30fps.mp4",
        isVideo = true
    ),
    WallpaperPreset(
        id = "w_live_sunset",
        title = "Sunset Horizon",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1506815444479-bfdb1e96c566?w=400",
        fullUrl = "https://videos.pexels.com/video-files/11335978/11335978-hd_1920_1080_30fps.mp4",
        isVideo = true
    ),
    WallpaperPreset(
        id = "w_live_aurora",
        title = "Northern Lights",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1531366936337-7c912a4589a7?w=400",
        fullUrl = "https://videos.pexels.com/video-files/856356/856356-hd_1920_1080_30fps.mp4",
        isVideo = true
    ),
    WallpaperPreset(
        id = "w_live_clouds",
        title = "Sky Clouds Flow",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1534088568595-a066f410bcda?w=400",
        fullUrl = "https://videos.pexels.com/video-files/854999/854999-hd_1920_1080_25fps.mp4",
        isVideo = true
    ),
    WallpaperPreset(
        id = "w_live_particles",
        title = "Cosmic Fluid",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=400",
        fullUrl = "https://videos.pexels.com/video-files/7191147/7191147-hd_1080_1920_25fps.mp4",
        isVideo = true
    ),
    WallpaperPreset(
        id = "w_live_sunlight",
        title = "Sunlight in Trees",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1448375240586-882707db888b?w=400",
        fullUrl = "https://videos.pexels.com/video-files/11265968/11265968-hd_1920_1080_25fps.mp4",
        isVideo = true
    ),
    WallpaperPreset(
        id = "w_live_skyscrapers",
        title = "City Skyscrapers",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1477959858617-67f85cf4f1df?w=400",
        fullUrl = "https://videos.pexels.com/video-files/12685044/12685044-hd_1920_1080_30fps.mp4",
        isVideo = true
    ),
    WallpaperPreset(
        id = "w_live_rainy_city",
        title = "Rainy Night City",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1519692933481-e162a57d6721?w=400",
        fullUrl = "https://videos.pexels.com/video-files/855432/855432-hd_1840_1034_25fps.mp4",
        isVideo = true
    ),
    WallpaperPreset(
        id = "w_live_abstract_colors",
        title = "Abstract Colors",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1550684848-fac1c5b4e853?w=400",
        fullUrl = "https://videos.pexels.com/video-files/10881637/10881637-hd_1920_1080_25fps.mp4",
        isVideo = true
    ),
    WallpaperPreset(
        id = "w_live_river_plants",
        title = "Plants by River",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1500382017468-9049fed747ef?w=400",
        fullUrl = "https://videos.pexels.com/video-files/1208094/1208094-hd_1920_1080_30fps.mp4",
        isVideo = true
    ),
    WallpaperPreset(
        id = "w_live_woods_walk",
        title = "Walking in Woods",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?w=400",
        fullUrl = "https://videos.pexels.com/video-files/8424070/8424070-hd_1920_1080_30fps.mp4",
        isVideo = true
    ),
    WallpaperPreset(
        id = "w_live_sea_waves",
        title = "Blue Sea Waves",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1505118380757-91f5f5632de0?w=400",
        fullUrl = "https://videos.pexels.com/video-files/5668625/5668625-hd_2048_1080_30fps.mp4",
        isVideo = true
    ),
    WallpaperPreset(
        id = "w_live_pinterest_city",
        title = "Pinterest City Clip",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1514565131-fce0801e5785?w=400",
        fullUrl = "https://v1.pinimg.com/videos/iht/hls/d0/b6/93/d0b69328b1f41ad0271fe4374baa688b.m3u8",
        isVideo = true
    ),
    WallpaperPreset(
        id = "w_live_matrix",
        title = "Matrix Code",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=400",
        fullUrl = "https://media.giphy.com/media/v1.Y2lkPTc5MGI3NjExdW9uaXZ4OWYwNGd1bmM1c3Q4ZGFzeXJ4NnM2azE5enptcW5vdDVzdiZlcD12MV9pbnRlcm5hbF9naWZfYnlfaWQmY3Q9Zw/L1R1tvI9svkIWwpVYr/giphy.gif",
        isVideo = false
    ),
    WallpaperPreset(
        id = "w_live_lofi",
        title = "Lo-Fi Cafe",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1501339847302-ac426a4a7cbb?w=400",
        fullUrl = "https://media.giphy.com/media/v1.Y2lkPTc5MGI3NjExOHpucjNlOWRxeWFvZmVudDFndDFjcHZtZ3d1NHEycDdmcDduYmsyeCZlcD12MV9pbnRlcm5hbF9naWZfYnlfaWQmY3Q9Zw/d480lR5b5h8k9X0M/giphy.gif",
        isVideo = false
    ),
    WallpaperPreset(
        id = "w_live_diy_gifts",
        title = "DIY Gift Ideas",
        category = "Live Video",
        thumbUrl = "https://images.unsplash.com/photo-1513519245088-0e12902e5a38?w=400",
        fullUrl = "android.resource://com.velunara.browser/raw/wallpaper_diy_gifts",
        isVideo = true
    ),

    // Nature Wallpapers
    WallpaperPreset(
        id = "w_ocean",
        title = "Turquoise Tide",
        category = "Nature",
        thumbUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=400",
        fullUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=1600"
    ),
    WallpaperPreset(
        id = "w_sunset",
        title = "Golden Coast",
        category = "Nature",
        thumbUrl = "https://images.unsplash.com/photo-1506815444479-bfdb1e96c566?w=400",
        fullUrl = "https://images.unsplash.com/photo-1506815444479-bfdb1e96c566?w=1600"
    ),
    WallpaperPreset(
        id = "w_forest",
        title = "Misty Forest",
        category = "Nature",
        thumbUrl = "https://images.unsplash.com/photo-1448375240586-882707db888b?w=400",
        fullUrl = "https://images.unsplash.com/photo-1448375240586-882707db888b?w=1600"
    ),
    WallpaperPreset(
        id = "w_mountains",
        title = "Alpine Peaks",
        category = "Nature",
        thumbUrl = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=400",
        fullUrl = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=1600"
    ),
    WallpaperPreset(
        id = "w_desert",
        title = "Dune Ripples",
        category = "Nature",
        thumbUrl = "https://images.unsplash.com/photo-1509316975850-ff9c5deb0cd9?w=400",
        fullUrl = "https://images.unsplash.com/photo-1509316975850-ff9c5deb0cd9?w=1600"
    ),
    WallpaperPreset(
        id = "w_meadow",
        title = "Wild Grassland",
        category = "Nature",
        thumbUrl = "https://images.unsplash.com/photo-1500382017468-9049fed747ef?w=400",
        fullUrl = "https://images.unsplash.com/photo-1500382017468-9049fed747ef?w=1600"
    ),

    // Minimal & Dark Wallpapers
    WallpaperPreset(
        id = "w_amoled_black",
        title = "Midnight Silk",
        category = "Minimal & Dark",
        thumbUrl = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=400",
        fullUrl = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=1600"
    ),
    WallpaperPreset(
        id = "w_monochrome_arch",
        title = "Minimal Shadow",
        category = "Minimal & Dark",
        thumbUrl = "https://images.unsplash.com/photo-1486406146926-c627a92ad1ab?w=400",
        fullUrl = "https://images.unsplash.com/photo-1486406146926-c627a92ad1ab?w=1600"
    ),
    WallpaperPreset(
        id = "w_carbon",
        title = "Dark Geometry",
        category = "Minimal & Dark",
        thumbUrl = "https://images.unsplash.com/photo-1550684847-75bdda21cc95?w=400",
        fullUrl = "https://images.unsplash.com/photo-1550684847-75bdda21cc95?w=1600"
    ),
    WallpaperPreset(
        id = "w_dark_texture",
        title = "Obsidian Mesh",
        category = "Minimal & Dark",
        thumbUrl = "https://images.unsplash.com/photo-1528459801416-a9e53bbf4e17?w=400",
        fullUrl = "https://images.unsplash.com/photo-1528459801416-a9e53bbf4e17?w=1600"
    ),
    WallpaperPreset(
        id = "w_dark_geometry",
        title = "Geometric Dark",
        category = "Minimal & Dark",
        thumbUrl = "https://images.unsplash.com/photo-1604871000636-074fa5117945?w=400",
        fullUrl = "https://images.unsplash.com/photo-1604871000636-074fa5117945?w=1600"
    ),

    // Space & Neon Wallpapers
    WallpaperPreset(
        id = "w_stars",
        title = "Cosmic Sky",
        category = "Space & Neon",
        thumbUrl = "https://images.unsplash.com/photo-1506703719100-a0f3a48c0f86?w=400",
        fullUrl = "https://images.unsplash.com/photo-1506703719100-a0f3a48c0f86?w=1600"
    ),
    WallpaperPreset(
        id = "w_nebula",
        title = "Deep Nebula",
        category = "Space & Neon",
        thumbUrl = "https://images.unsplash.com/photo-1451187580459-43490279c0fa?w=400",
        fullUrl = "https://images.unsplash.com/photo-1451187580459-43490279c0fa?w=1600"
    ),
    WallpaperPreset(
        id = "w_cyber_city",
        title = "Neon Tokyo",
        category = "Space & Neon",
        thumbUrl = "https://images.unsplash.com/photo-1508739773434-c26b3d09e071?w=400",
        fullUrl = "https://images.unsplash.com/photo-1508739773434-c26b3d09e071?w=1600"
    ),
    WallpaperPreset(
        id = "w_neon_geometry",
        title = "Cyber Glow",
        category = "Space & Neon",
        thumbUrl = "https://images.unsplash.com/photo-1563089145-599997674d42?w=400",
        fullUrl = "https://images.unsplash.com/photo-1563089145-599997674d42?w=1600"
    ),

    // Abstract Wallpapers
    WallpaperPreset(
        id = "w_abstract",
        title = "Prism Gradient",
        category = "Abstract",
        thumbUrl = "https://images.unsplash.com/photo-1550684848-fac1c5b4e853?w=400",
        fullUrl = "https://images.unsplash.com/photo-1550684848-fac1c5b4e853?w=1600"
    ),
    WallpaperPreset(
        id = "w_liquid_flow",
        title = "Fluid Swirl",
        category = "Abstract",
        thumbUrl = "https://images.unsplash.com/photo-1541701494587-cb58502866ab?w=400",
        fullUrl = "https://images.unsplash.com/photo-1541701494587-cb58502866ab?w=1600"
    ),
    WallpaperPreset(
        id = "w_gradient_aura",
        title = "Pastel Aura",
        category = "Abstract",
        thumbUrl = "https://images.unsplash.com/photo-1579546929518-9e396f3cc809?w=400",
        fullUrl = "https://images.unsplash.com/photo-1579546929518-9e396f3cc809?w=1600"
    ),
    WallpaperPreset(
        id = "w_paper_craft",
        title = "Silk Wave",
        category = "Abstract",
        thumbUrl = "https://images.unsplash.com/photo-1558591710-4b4a1ae0f04d?w=400",
        fullUrl = "https://images.unsplash.com/photo-1558591710-4b4a1ae0f04d?w=1600"
    ),

    // City Wallpapers
    WallpaperPreset(
        id = "w_city_lights",
        title = "Metropolis Pulse",
        category = "City",
        thumbUrl = "https://images.unsplash.com/photo-1477959858617-67f85cf4f1df?w=400",
        fullUrl = "https://images.unsplash.com/photo-1477959858617-67f85cf4f1df?w=1600"
    ),
    WallpaperPreset(
        id = "w_city_rain",
        title = "Rainy Boulevard",
        category = "City",
        thumbUrl = "https://images.unsplash.com/photo-1519692933481-e162a57d6721?w=400",
        fullUrl = "https://images.unsplash.com/photo-1519692933481-e162a57d6721?w=1600"
    ),
    WallpaperPreset(
        id = "w_city_skyline",
        title = "Urban Skyline",
        category = "City",
        thumbUrl = "https://images.unsplash.com/photo-1514565131-fce0801e5785?w=400",
        fullUrl = "https://images.unsplash.com/photo-1514565131-fce0801e5785?w=1600"
    ),
    WallpaperPreset(
        id = "w_city_night_traffic",
        title = "Night Traffic Trails",
        category = "City",
        thumbUrl = "https://images.unsplash.com/photo-1506521781263-d8422e82f27a?w=400",
        fullUrl = "https://images.unsplash.com/photo-1506521781263-d8422e82f27a?w=1600"
    ),

    // Mountains Wallpapers
    WallpaperPreset(
        id = "w_mountain_mist",
        title = "Misty Ridge",
        category = "Mountains",
        thumbUrl = "https://images.unsplash.com/photo-1486870591958-9b9d0d1dda99?w=400",
        fullUrl = "https://images.unsplash.com/photo-1486870591958-9b9d0d1dda99?w=1600"
    ),
    WallpaperPreset(
        id = "w_mountain_snow",
        title = "Summit Sunset",
        category = "Mountains",
        thumbUrl = "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?w=400",
        fullUrl = "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?w=1600"
    ),
    WallpaperPreset(
        id = "w_mountain_lake",
        title = "Alpine Reflection",
        category = "Mountains",
        thumbUrl = "https://images.unsplash.com/photo-1483921020237-2ff51e8e4b22?w=400",
        fullUrl = "https://images.unsplash.com/photo-1483921020237-2ff51e8e4b22?w=1600"
    ),
    WallpaperPreset(
        id = "w_mountain_dolomites",
        title = "Dolomite Peaks",
        category = "Mountains",
        thumbUrl = "https://images.unsplash.com/photo-1519681393784-d120267933ba?w=400",
        fullUrl = "https://images.unsplash.com/photo-1519681393784-d120267933ba?w=1600"
    ),

    // Ocean Wallpapers
    WallpaperPreset(
        id = "w_ocean_deep",
        title = "Pacific Waves",
        category = "Ocean",
        thumbUrl = "https://images.unsplash.com/photo-1505118380757-91f5f5632de0?w=400",
        fullUrl = "https://images.unsplash.com/photo-1505118380757-91f5f5632de0?w=1600"
    ),
    WallpaperPreset(
        id = "w_ocean_coast",
        title = "Seaside Horizons",
        category = "Ocean",
        thumbUrl = "https://images.unsplash.com/photo-1518837695005-2083093ee35b?w=400",
        fullUrl = "https://images.unsplash.com/photo-1518837695005-2083093ee35b?w=1600"
    ),
    WallpaperPreset(
        id = "w_ocean_aerial",
        title = "Aerial Coastline",
        category = "Ocean",
        thumbUrl = "https://images.unsplash.com/photo-1509233725247-49e657c54213?w=400",
        fullUrl = "https://images.unsplash.com/photo-1509233725247-49e657c54213?w=1600"
    ),

    // Flowers Wallpapers
    WallpaperPreset(
        id = "w_flower_bloom",
        title = "Spring Velunaras",
        category = "Flowers",
        thumbUrl = "https://images.unsplash.com/photo-1490750967868-88aa4486c946?w=400",
        fullUrl = "https://images.unsplash.com/photo-1490750967868-88aa4486c946?w=1600"
    ),
    WallpaperPreset(
        id = "w_flower_field",
        title = "Wild Flora",
        category = "Flowers",
        thumbUrl = "https://images.unsplash.com/photo-1465146344425-f00d5f5c8f07?w=400",
        fullUrl = "https://images.unsplash.com/photo-1465146344425-f00d5f5c8f07?w=1600"
    ),
    WallpaperPreset(
        id = "w_flower_cherry",
        title = "Cherry Blossom",
        category = "Flowers",
        thumbUrl = "https://images.unsplash.com/photo-1522383225653-ed111181a951?w=400",
        fullUrl = "https://images.unsplash.com/photo-1522383225653-ed111181a951?w=1600"
    ),

    // Technology Wallpapers
    WallpaperPreset(
        id = "w_tech_matrix",
        title = "Binary Flow",
        category = "Technology",
        thumbUrl = "https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=400",
        fullUrl = "https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=1600"
    ),
    WallpaperPreset(
        id = "w_tech_circuits",
        title = "Circuit Grid",
        category = "Technology",
        thumbUrl = "https://images.unsplash.com/photo-1518770660439-4636190af475?w=400",
        fullUrl = "https://images.unsplash.com/photo-1518770660439-4636190af475?w=1600"
    ),
    WallpaperPreset(
        id = "w_tech_server",
        title = "Data Core",
        category = "Technology",
        thumbUrl = "https://images.unsplash.com/photo-1558494949-ef010cbdcc31?w=400",
        fullUrl = "https://images.unsplash.com/photo-1558494949-ef010cbdcc31?w=1600"
    )
)

private class ThumbResult(val file: File?)

private fun WallpaperPreset.isGifPreset(): Boolean =
    !isVideo && (fullUrl.contains(".gif", ignoreCase = true) || fullUrl.contains("giphy.com", ignoreCase = true))

// Shown while a preview loads: a quiet tile with the app's adaptive contained loading indicator.
@Composable
private fun ThumbLoading() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        VelunaraContainedLoadingIndicator(size = 30.dp)
    }
}

// Shown when a preview cannot be loaded, instead of a wrong picture.
@Composable
private fun ThumbFallback(isVideo: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isVideo) Icons.Rounded.Movie else Icons.Rounded.BrokenImage,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.size(28.dp)
        )
    }
}

/**
 * One wallpaper preview. Videos show a real frame taken from the video itself (never a borrowed
 * photo), GIFs show their own first frame, and photos show their own thumbnail.
 */
@Composable
private fun WallpaperThumb(preset: WallpaperPreset) {
    val context = LocalContext.current
    if (preset.fullUrl.startsWith("velunara:animated:")) {
        com.velunara.browser.wallpaper.VelunaraProceduralWallpaper(
            preset.fullUrl, dim = 0f, blur = 0f, animate = false
        )
        return
    }
    if (preset.isVideo && preset.thumbUrl.startsWith("https://thumb.wikimedia.org/")) {
        AsyncImage(
            model = preset.thumbUrl,
            contentDescription = preset.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        return
    }
    if (preset.isVideo) {
        val result by produceState<ThumbResult?>(
            initialValue = VelunaraVideoThumbs.cached(context, preset.fullUrl)?.let { ThumbResult(it) },
            key1 = preset.fullUrl
        ) {
            value = ThumbResult(VelunaraVideoThumbs.get(context, preset.fullUrl))
        }
        val r = result
        when {
            r == null -> ThumbLoading()
            r.file == null -> ThumbFallback(isVideo = true)
            else -> SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(r.file)
                    .size(176, 260)
                    .crossfade(200)
                    .build(),
                contentDescription = if (preset.titleRes != 0) stringResource(preset.titleRes) else preset.title,
                contentScale = ContentScale.Crop,
                loading = { ThumbLoading() },
                error = { ThumbFallback(isVideo = true) },
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        val gif = preset.isGifPreset()
        val request = remember(preset.id) {
            ImageRequest.Builder(context)
                .data(if (gif) preset.fullUrl else preset.thumbUrl)
                .size(176, 260)
                .crossfade(200)
                .apply {
                    if (gif) {
                        decoderFactory(
                            if (android.os.Build.VERSION.SDK_INT >= 28) coil.decode.ImageDecoderDecoder.Factory()
                            else coil.decode.GifDecoder.Factory()
                        )
                    } else {
                        allowHardware(true)
                        bitmapConfig(Bitmap.Config.RGB_565)
                    }
                }
                .build()
        }
        SubcomposeAsyncImage(
            model = request,
            contentDescription = if (preset.titleRes != 0) stringResource(preset.titleRes) else preset.title,
            contentScale = ContentScale.Crop,
            loading = { ThumbLoading() },
            error = { ThumbFallback(isVideo = false) },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun wallpaperCategoryLabel(category: String): String = when (category) {
    "All" -> stringResource(R.string.design_wallpaper_all)
    "Live Video" -> stringResource(R.string.design_wallpaper_live)
    "Commons" -> stringResource(R.string.wallpaper_commons_category)
    "Nature" -> stringResource(R.string.design_wallpaper_nature)
    "Minimal & Dark" -> stringResource(R.string.design_wallpaper_minimalista)
    "Gothic" -> stringResource(R.string.design_wallpaper_gotico)
    else -> category
}


/**
 * Opens Velunara Wallpaper Studio. The Studio lives in VelunaraWallpaperStudio.kt; this wrapper is
 * kept so every existing entry point opens the new module.
 */
@androidx.compose.runtime.Composable
fun VelunaraWallpaperSheet(onDismissRequest: () -> Unit) {
    VelunaraWallpaperStudio(onDismissRequest = onDismissRequest)
}
