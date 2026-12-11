package com.swamendu.incrm.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.swamendu.incrm.CardProfile
import com.swamendu.incrm.CardRenderer
import com.swamendu.incrm.CardTemplates
import com.swamendu.incrm.Prefs
import com.swamendu.incrm.S
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Business card designer. The preview is the exported bitmap, so what you see
 * on screen is exactly what gets shared.
 */
@Composable
fun CardPane(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    var active by remember { mutableStateOf("") }
    androidx.compose.runtime.LaunchedEffect(active) {
        if (active.isNotBlank()) {
            kotlinx.coroutines.delay(2500)
            active = ""
        }
    }
    var mode by remember { mutableStateOf("auto") }
    var tab by remember { mutableStateOf(0) }
    var profile by remember { mutableStateOf(Prefs.cardProfile(ctx)) }
    var photo by remember { mutableStateOf(CardRenderer.loadPhoto(profile.photoPath)) }
    var pickingLogo by remember { mutableStateOf(false) }
    var pickingWallpaper by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    fun persist(next: CardProfile) {
        profile = next
        Prefs.setCardProfile(ctx, next)
    }

    // dragging used to write the whole profile to disk and re-render on every
    // frame. Now the screen updates immediately and the file is written once,
    // a third of a second after the finger stops.
    var saveJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    fun drag(next: CardProfile) {
        profile = next
        saveJob?.cancel()
        saveJob = scope.launch {
            kotlinx.coroutines.delay(350)
            Prefs.setCardProfile(ctx, next)
        }
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) {
            val f = pendingCameraFile
            if (f != null && f.length() > 0) {
                if (pickingWallpaper) {
                    persist(profile.copy(wallpaperPath = f.absolutePath))
                    pickingWallpaper = false
                } else if (pickingLogo) {
                    persist(profile.copy(logoPath = f.absolutePath))
                } else {
                    photo = CardRenderer.loadPhoto(f.absolutePath)
                    persist(profile.copy(photoPath = f.absolutePath))
                }
                pickingLogo = false
            }
        }
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val f = withContext(Dispatchers.IO) {
                    runCatching {
                        val dir = File(ctx.cacheDir, "cards").apply { mkdirs() }
                        val out = File(dir, "picked_${System.currentTimeMillis()}.jpg")
                        ctx.contentResolver.openInputStream(uri)?.use { input ->
                            out.outputStream().use { output -> input.copyTo(output) }
                        }
                        out
                    }.getOrNull()
                }
                if (f != null) {
                    if (pickingWallpaper) {
                        persist(profile.copy(wallpaperPath = f.absolutePath))
                        pickingWallpaper = false
                    } else if (pickingLogo) {
                        persist(profile.copy(logoPath = f.absolutePath))
                    } else {
                        photo = CardRenderer.loadPhoto(f.absolutePath)
                        persist(profile.copy(photoPath = f.absolutePath))
                    }
                    pickingLogo = false
                } else toast(ctx, "Could not read that photo.")
            }
        }
    }

    val template = CardTemplates.byId(profile.templateId)
    val chosenTypeface = remember(profile.fontFamily, profile.nameBold, profile.nameItalic) {
        com.swamendu.incrm.CardFonts.typefaceFor(
            ctx, profile.fontFamily, profile.nameBold, profile.nameItalic
        )
    }
    val bitmap: Bitmap = remember(profile, photo, template.id, chosenTypeface) {
        CardRenderer.render(profile, template, photo, chosenTypeface)
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back", Modifier.size(20.dp)) }
            Column(Modifier.weight(1f)) {
                Text("Business card", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${CardTemplates.all.size} templates · ${template.name}",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = {
                persist(profile)
                focusManager.clearFocus()
                toast(ctx, "Card saved.")
            }) { Text("Save", fontSize = 12.5.sp, fontWeight = FontWeight.Bold) }
        }
        Hairline()

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp)) {

            /* preview */
            Surface(
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().aspectRatio(1.75f)
            ) {
                Box(Modifier.fillMaxSize()) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Card preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(profile.templateId) {
                            detectTransformGestures { centroid, pan, gestureZoom, _ ->
                                val width = size.width.toFloat()
                                val height = size.height.toFloat()
                                // one function decides what a touch grabs, in card
                                // coordinates, so it can be tested for every layout
                                val target = if (mode == "auto") CardRenderer.hitTest(
                                    profile, profile.templateId % 40,
                                    centroid.x / width * 1050f, centroid.y / height * 600f,
                                    1050f, 600f
                                ) else mode
                                val inLogo = target == "logo"
                                val onPhoto = target == "photo"
                                active = when {
                                    profile.logoPath.isNotBlank() && inLogo -> "logo"
                                    onPhoto -> "photo"
                                    else -> "words"
                                }
                                if (profile.logoPath.isNotBlank() && inLogo) {
                                    drag(
                                        profile.copy(
                                            logoOffsetX = (profile.logoOffsetX + pan.x / width).coerceIn(-0.45f, 0.45f),
                                            logoOffsetY = (profile.logoOffsetY + pan.y / height).coerceIn(-0.45f, 0.45f),
                                            logoScale = (profile.logoScale * gestureZoom).coerceIn(0.5f, 2.2f)
                                        )
                                    )
                                } else if (onPhoto) {
                                    drag(
                                        profile.copy(
                                            photoPanX = (profile.photoPanX - pan.x / 300f).coerceIn(-1f, 1f),
                                            photoPanY = (profile.photoPanY - pan.y / 200f).coerceIn(-1f, 1f),
                                            photoZoom = (profile.photoZoom * gestureZoom).coerceIn(1f, 3f)
                                        )
                                    )
                                } else {
                                    drag(
                                        profile.copy(
                                            textOffsetX = (profile.textOffsetX + pan.x / 1050f).coerceIn(-0.4f, 0.4f),
                                            textOffsetY = (profile.textOffsetY + pan.y / 600f).coerceIn(-0.4f, 0.4f),
                                            bodyScale = (profile.bodyScale * gestureZoom).coerceIn(0.6f, 1.8f)
                                        )
                                    )
                                }
                            }
                        }
                )
                if (active.isNotBlank()) {
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val photoLeft = profile.templateId % 40 in listOf(4, 8, 11)
                        val r = when (active) {
                            "logo" -> {
                                val lb = CardRenderer.logoBox(profile, profile.templateId % 40, 1050f, 600f)
                                val sx = w / 1050f
                                val sy = h / 600f
                                androidx.compose.ui.geometry.Rect(
                                    lb.left * sx, lb.top * sy, lb.right * sx, lb.bottom * sy
                                )
                            }
                            "photo" -> if (photoLeft)
                                androidx.compose.ui.geometry.Rect(0f, 0f, w * 0.46f, h)
                            else androidx.compose.ui.geometry.Rect(w * 0.58f, 0f, w, h)
                            else -> if (photoLeft)
                                androidx.compose.ui.geometry.Rect(w * 0.46f, 0f, w, h)
                            else androidx.compose.ui.geometry.Rect(0f, 0f, w * 0.58f, h)
                        }
                        drawRect(
                            color = androidx.compose.ui.graphics.Color(0xFF22D3EE),
                            topLeft = r.topLeft,
                            size = r.size,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
                        )
                    }
                }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for ((id, label) in listOf(
                    "auto" to "Auto", "photo" to "Photo", "words" to "Words", "logo" to "Logo"
                )) {
                    Chip(label, mode == id) { mode = id }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for ((id, label) in listOf(0 to "Design", 1 to "Style", 2 to "Details")) {
                    Chip(label, tab == id) { tab = id }
                }
            }

            if (active.isNotBlank()) {
                Text(
                    "Touching: " + when (active) {
                        "logo" -> "the logo"
                        "photo" -> "the photo"
                        else -> "the words"
                    },
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                "LAYOUT",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CardTemplates.layoutNames) { entry ->
                    val index = CardTemplates.layoutNames.indexOf(entry)
                    Chip(entry, template.layout == index) {
                        val palette = profile.templateId % CardTemplates.paletteCount
                        persist(profile.copy(templateId = index * CardTemplates.paletteCount + palette))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "COLOUR",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(CardTemplates.all.filter { it.layout == template.layout }) { t ->
                    val active = t.id == profile.templateId
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier
                                .size(if (active) 40.dp else 34.dp)
                                .clip(CircleShape)
                                .background(Color(t.background))
                                .clickable { persist(profile.copy(templateId = t.id)) }
                        ) {
                            Box(
                                Modifier.align(Alignment.BottomEnd).size(12.dp).clip(CircleShape)
                                    .background(Color(t.accent))
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            t.name.substringBefore(' '),
                            fontSize = 7.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            var fontMenu by remember { mutableStateOf(false) }
            val familyLabel = com.swamendu.incrm.CardFonts.labelFor(profile.fontFamily)
            val styleLabel = when {
                profile.nameBold && profile.nameItalic -> "Bold Italic"
                profile.nameBold -> "Bold"
                profile.nameItalic -> "Italic"
                else -> "Regular"
            }
            var bodyFontMenu by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(
                    onClick = { bodyFontMenu = true },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Text(
                        "Detail font: " + com.swamendu.incrm.CardFonts.labelFor(profile.bodyFont),
                        fontSize = 12.5.sp
                    )
                }
                androidx.compose.material3.DropdownMenu(
                    expanded = bodyFontMenu,
                    onDismissRequest = { bodyFontMenu = false },
                    modifier = Modifier.heightIn(max = 380.dp)
                ) {
                    for (fi in 0 until com.swamendu.incrm.CardFonts.totalCount) {
                        androidx.compose.material3.DropdownMenuItem(
                            text = {
                                Text(
                                    (if (fi == profile.bodyFont) "\u2713  " else "     ") +
                                        com.swamendu.incrm.CardFonts.labelFor(fi),
                                    fontSize = 13.sp
                                )
                            },
                            onClick = {
                                persist(profile.copy(bodyFont = fi))
                                bodyFontMenu = false
                            }
                        )
                    }
                }
            }

            Box {
                OutlinedButton(
                    onClick = { fontMenu = true },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Text("Font: $familyLabel · $styleLabel", fontSize = 12.5.sp)
                }
                androidx.compose.material3.DropdownMenu(
                    expanded = fontMenu,
                    onDismissRequest = { fontMenu = false },
                    modifier = Modifier.heightIn(max = 380.dp)
                ) {
                    for (fi in 0 until com.swamendu.incrm.CardFonts.totalCount) {
                        for ((si, pair) in com.swamendu.incrm.CardFonts.styles.withIndex()) {
                            val (sLabel, _) = pair
                            val bold = si == 1 || si == 3
                            val italic = si == 2 || si == 3
                            val active = profile.fontFamily == fi &&
                                profile.nameBold == bold && profile.nameItalic == italic
                            androidx.compose.material3.DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "Aa",
                                            fontSize = 15.sp,
                                            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                                            fontStyle = if (italic)
                                                androidx.compose.ui.text.font.FontStyle.Italic
                                            else androidx.compose.ui.text.font.FontStyle.Normal,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily(
                                                com.swamendu.incrm.CardFonts.typefaceFor(ctx, fi, bold, italic)
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.width(38.dp)
                                        )
                                        Text(
                                            "${com.swamendu.incrm.CardFonts.labelFor(fi)} · $sLabel",
                                            fontSize = 12.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                            color = if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                },
                                onClick = {
                                    persist(profile.copy(fontFamily = fi, nameBold = bold, nameItalic = italic))
                                    fontMenu = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                "Touch the photo to move it, touch the words to move them. Pinch either to resize.",
                fontSize = 9.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (profile.photoPanX != 0f || profile.photoPanY != 0f || profile.photoZoom != 1f) {
                TextButton(onClick = {
                    persist(profile.copy(photoPanX = 0f, photoPanY = 0f, photoZoom = 1f))
                }) { Text("Reset the photo", fontSize = 10.5.sp) }
            }
            if (profile.textOffsetX != 0f || profile.textOffsetY != 0f) {
                TextButton(onClick = {
                    persist(profile.copy(textOffsetX = 0f, textOffsetY = 0f))
                }) { Text("Reset the words", fontSize = 10.5.sp) }
            }
            if (profile.logoPath.isNotBlank() &&
                (profile.logoOffsetX != 0f || profile.logoOffsetY != 0f || profile.logoScale != 1f)
            ) {
                TextButton(onClick = {
                    persist(profile.copy(logoOffsetX = 0f, logoOffsetY = 0f, logoScale = 1f))
                }) { Text("Reset the logo", fontSize = 10.5.sp) }
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Photo zoom", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                for ((label, z) in listOf("1x" to 1f, "1.3x" to 1.3f, "1.7x" to 1.7f)) {
                    Chip(label, kotlin.math.abs(profile.photoZoom - z) < 0.01f) {
                        persist(profile.copy(photoZoom = z))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val f = withContext0(ctx, bitmap)
                        if (f != null) shareImage(ctx, f) else toast(ctx, "Could not build the image.")
                    },
                    modifier = Modifier.weight(1f).height(44.dp)
                ) { Text(S.get("u.share"), fontSize = 12.5.sp) }
                OutlinedButton(
                    onClick = {
                        val f = withContext0(ctx, bitmap)
                        if (f != null) {
                            openUrl(ctx, com.swamendu.incrm.Wa.sendUrl("", ""))
                            toast(ctx, "Image saved — attach it in the WhatsApp chat.")
                        } else toast(ctx, "Could not build the image.")
                    },
                    modifier = Modifier.weight(1f).height(44.dp)
                ) { Text("WhatsApp", fontSize = 12.5.sp) }
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        pickingLogo = false
                        val dir = File(ctx.cacheDir, "cards").apply { mkdirs() }
                        val f = File(dir, "shot_${System.currentTimeMillis()}.jpg")
                        pendingCameraFile = f
                        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
                        pendingCameraUri = uri
                        camera.launch(uri)
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(S.get("u.takePhoto"), fontSize = 12.sp) }
                OutlinedButton(
                    onClick = { pickingLogo = false; gallery.launch("image/*") },
                    modifier = Modifier.weight(1f)
                ) { Text("Choose photo", fontSize = 12.sp) }
            }

            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = {
                    pickingLogo = true
                    val dir = File(ctx.cacheDir, "cards").apply { mkdirs() }
                    val f = File(dir, "logo_${System.currentTimeMillis()}.jpg")
                    pendingCameraFile = f
                    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
                    pendingCameraUri = uri
                    camera.launch(uri)
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (profile.logoPath.isBlank()) "Add company logo (photo)" else "Replace company logo", fontSize = 12.sp) }
            OutlinedButton(
                onClick = { pickingLogo = true; gallery.launch("image/*") },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            ) { Text("Choose company logo (gallery)", fontSize = 12.sp) }

            if (profile.logoPath.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(
                        "Logo size",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(72.dp)
                    )
                    for ((l, v) in listOf("S" to 0.7f, "M" to 1.0f, "L" to 1.4f, "XL" to 1.9f)) {
                        Chip(l, kotlin.math.abs(profile.logoScale - v) < 0.01f) {
                            persist(profile.copy(logoScale = v))
                        }
                        Spacer(Modifier.width(4.dp))
                    }
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(
                        "Logo corner",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(72.dp)
                    )
                    Chip("Bottom left", profile.logoOffsetX < -0.05f) {
                        persist(profile.copy(logoOffsetX = -0.34f, logoOffsetY = 0f))
                    }
                    Spacer(Modifier.width(4.dp))
                    Chip("Bottom right", profile.logoOffsetX > 0.05f) {
                        persist(profile.copy(logoOffsetX = 0.34f, logoOffsetY = 0f))
                    }
                    Spacer(Modifier.width(4.dp))
                    Chip("Default", kotlin.math.abs(profile.logoOffsetX) <= 0.05f) {
                        persist(profile.copy(logoOffsetX = 0f, logoOffsetY = 0f))
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                if (profile.photoPath.isNotBlank()) {
                    OutlinedButton(
                        onClick = { photo = null; persist(profile.copy(photoPath = "")) },
                        modifier = Modifier.weight(1f)
                    ) { Text(S.get("u.removePhoto"), fontSize = 11.sp) }
                }
                if (profile.logoPath.isNotBlank()) {
                    OutlinedButton(
                        onClick = { persist(profile.copy(logoPath = "")) },
                        modifier = Modifier.weight(1f)
                    ) { Text(S.get("u.removeLogo"), fontSize = 11.sp) }
                }
            }
            if (profile.photoPath.isNotBlank() || profile.logoPath.isNotBlank() ||
                profile.wallpaperPath.isNotBlank() || profile.name.isNotBlank()
            ) {
                TextButton(
                    onClick = {
                        photo = null
                        persist(com.swamendu.incrm.CardProfile())
                        toast(ctx, "Card reset.")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(S.get("u.resetCard"), fontSize = 11.5.sp, color = MaterialTheme.colorScheme.error) }
            }
            if (tab == 1) {

            Spacer(Modifier.height(14.dp))
            SectionLabel("Style")
            Spacer(Modifier.height(6.dp))

            Text(S.get("u.photoSize"), fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                for ((label, v) in listOf("S" to 0.85f, "M" to 1.0f, "L" to 1.25f, "XL" to 1.55f)) {
                    Chip(label, kotlin.math.abs(profile.photoScale - v) < 0.01f) {
                        persist(profile.copy(photoScale = v))
                    }
                }
            }

            Text(S.get("u.nameSize"), fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                for ((label, v) in listOf("S" to 0.85f, "M" to 1.0f, "L" to 1.2f, "XL" to 1.4f)) {
                    Chip(label, kotlin.math.abs(profile.nameScale - v) < 0.01f) {
                        persist(profile.copy(nameScale = v))
                    }
                }
            }

            Text(S.get("u.detailSize"), fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                for ((label, v) in listOf("S" to 0.85f, "M" to 1.0f, "L" to 1.2f, "XL" to 1.45f)) {
                    Chip(label, kotlin.math.abs(profile.bodyScale - v) < 0.01f) {
                        persist(profile.copy(bodyScale = v))
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            for ((label, cur, apply) in listOf(
                Triple("Designation", profile.titleScale, { v: Float -> persist(profile.copy(titleScale = v)) }),
                Triple("Phone", profile.phoneScale, { v: Float -> persist(profile.copy(phoneScale = v)) }),
                Triple("Address", profile.addressScale, { v: Float -> persist(profile.copy(addressScale = v)) })
            )) {
                Column {
                    Text(
                        label,
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for ((l, v) in listOf("S" to 0.8f, "M" to 1.0f, "L" to 1.25f, "XL" to 1.5f)) {
                        Chip(l, kotlin.math.abs(cur - v) < 0.01f) { apply(v) }
                    }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("Background", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                for ((label, v) in listOf("None" to "", "Photo" to "pick", "Camera" to "shot")) {
                    Chip(label, if (v.isEmpty()) profile.wallpaperPath.isBlank() else false) {
                        when (v) {
                            "" -> persist(profile.copy(wallpaperPath = ""))
                            "pick" -> { pickingWallpaper = true; gallery.launch("image/*") }
                            else -> {
                                pickingWallpaper = true
                                val dir = File(ctx.cacheDir, "cards").apply { mkdirs() }
                                val f = File(dir, "wall_${System.currentTimeMillis()}.jpg")
                                pendingCameraFile = f
                                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
                                pendingCameraUri = uri
                                camera.launch(uri)
                            }
                        }
                    }
                }
            }
            if (profile.wallpaperPath.isNotBlank()) {
                Text("Darkening over the background", fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    for ((label, v) in listOf("Light" to 0.25f, "Medium" to 0.55f, "Strong" to 0.8f)) {
                        Chip(label, kotlin.math.abs(profile.wallpaperOverlay - v) < 0.02f) {
                            persist(profile.copy(wallpaperOverlay = v))
                        }
                    }
                }
            }
            }
            if (tab == 2) {

            Spacer(Modifier.height(14.dp))
            SectionLabel("Details")
            Field("Name", profile.name) { persist(profile.copy(name = it)) }
            Field("Designation", profile.title) { persist(profile.copy(title = it)) }
            Field("Phone", profile.phone) { persist(profile.copy(phone = it)) }
            Field("Email", profile.email) { persist(profile.copy(email = it)) }
            Field("Address", profile.address) { persist(profile.copy(address = it)) }
            Spacer(Modifier.height(16.dp))
            }
            Button(
                onClick = {
                    persist(profile)
                    focusManager.clearFocus()
                    toast(ctx, "Card saved.")
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Save card", fontSize = 13.5.sp) }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 10.5.sp) },
        singleLine = label != "Address",
        textStyle = MaterialTheme.typography.bodyMedium,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp)
    )
}

/** Writes the card to cache and returns the file, synchronously (fast enough). */
private fun withContext0(ctx: android.content.Context, bmp: Bitmap): File? = runCatching {
    val dir = File(ctx.cacheDir, "cards").apply { mkdirs() }
    val f = File(dir, "card_${System.currentTimeMillis()}.png")
    f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    f
}.getOrNull()

private fun shareImage(ctx: android.content.Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(android.content.Intent.createChooser(intent, "Share card"))
    }.onFailure { toast(ctx, "No app could take the image.") }
}
