package org.mirrorlibrary.app.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.mirrorlibrary.app.LibraryViewModel
import org.mirrorlibrary.app.data.AppSettings
import org.mirrorlibrary.app.ui.theme.CrimsonPro
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme

@Composable
fun Avatar(settings: AppSettings, sizeDp: Int) {
    val t = LocalMirrorTheme.current
    val version = settings.profileImageVersion
    val bitmap = remember(version) {
        if (version > 0 && settings.profileImageFile.exists()) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                BitmapFactory.decodeFile(settings.profileImageFile.absolutePath, opts)?.asImageBitmap()
            }.getOrNull()
        } else null
    }
    Box(
        Modifier.size(sizeDp.dp).clip(CircleShape).background(t.surface)
            .border(1.5.dp, t.gold.copy(alpha = 0.7f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap, contentDescription = "Profile picture", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Filled.Person, contentDescription = null, tint = t.gold, modifier = Modifier.size((sizeDp * 0.55f).dp))
        }
    }
}

@Composable
fun ProfileScreen(vm: LibraryViewModel, onBack: () -> Unit) {
    val t = LocalMirrorTheme.current
    val settings = vm.settings
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.saveProfileImage(uri)
    }
    var editingName by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(screenBrush())) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(top = insetTop(96)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(132.dp)) {
                Avatar(settings, 132)
                Box(
                    Modifier.align(Alignment.BottomEnd).size(38.dp).clip(CircleShape).background(t.gold)
                        .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Edit, contentDescription = "Edit profile picture", tint = t.skyTop, modifier = Modifier.size(20.dp)) }
            }
            Spacer(Modifier.height(20.dp))
            Text("PROFILE", style = MaterialTheme.typography.labelLarge, color = t.gold)
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.clip(CircleShape).clickable { editingName = true }.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(settings.profileName, style = MaterialTheme.typography.headlineMedium, color = t.onSurface)
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Filled.Edit, contentDescription = "Edit name", tint = t.onSurfaceDim, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(28.dp))
            Text(
                "Your profile lives only on this device. There are no accounts and nothing is uploaded.",
                style = MaterialTheme.typography.bodyMedium, color = t.onSurfaceDim, textAlign = TextAlign.Center,
            )
        }
        BackButton(onBack, Modifier.padding(start = 16.dp, top = insetTop(8)))
    }

    if (editingName) {
        var draft by remember { mutableStateOf(settings.profileName) }
        AlertDialog(
            onDismissRequest = { editingName = false },
            containerColor = t.surface,
            title = { Text("Your name", style = MaterialTheme.typography.titleLarge, color = t.onSurface) },
            text = {
                BasicTextField(
                    value = draft, onValueChange = { draft = it.take(40) }, singleLine = true,
                    textStyle = TextStyle(color = t.onSurface, fontFamily = CrimsonPro, fontSize = 20.sp),
                    cursorBrush = SolidColor(t.gold),
                    modifier = Modifier.fillMaxWidth().border(1.dp, t.gold.copy(alpha = 0.5f), CircleShape).padding(horizontal = 18.dp, vertical = 12.dp),
                )
            },
            confirmButton = {
                TextButton(onClick = { settings.updateProfileName(draft); editingName = false }) { Text("Save", color = t.gold) }
            },
            dismissButton = { TextButton(onClick = { editingName = false }) { Text("Cancel", color = t.onSurfaceDim) } },
        )
    }
}
