package com.babycare.tummytime.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.babycare.tummytime.data.Caretaker
import com.babycare.tummytime.ui.components.CaretakerAvatar
import com.babycare.tummytime.viewmodel.MainViewModel
import java.io.ByteArrayOutputStream

private val PaletteChoices = listOf(
    0xFFFFB6C1L, 0xFFA7D8F5L, 0xFFFFD8B1L, 0xFFCDEAC0L,
    0xFFE0BBE4L, 0xFFFFF1B6L, 0xFFFFA6BDL, 0xFF8FCDFBL
)

@Composable
fun CaretakersScreen(vm: MainViewModel) {
    val caretakers by vm.caretakers.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Caretaker?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Family", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Caretakers who help with tummy time.",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }
            FilledIconButton(onClick = { showAdd = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add caretaker")
            }
        }
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(caretakers, key = { it.id }) { c ->
                CaretakerRow(c, vm, onEdit = { editing = c })
            }
        }
    }

    if (showAdd) {
        AddCaretakerDialog(
            onDismiss = { showAdd = false },
            onAdd = { name, color, photo ->
                vm.addCaretaker(name, color, photo)
                showAdd = false
            }
        )
    }

    editing?.let { c ->
        EditCaretakerDialog(
            caretaker = c,
            onDismiss = { editing = null },
            onSave = { name, color ->
                vm.updateCaretaker(c.id, name, color)
                editing = null
            },
            onDelete = {
                vm.deleteCaretaker(c.id)
                editing = null
            }
        )
    }
}

@Composable
private fun CaretakerRow(c: Caretaker, vm: MainViewModel, onEdit: () -> Unit) {
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val b64 = compressUriToBase64(context, uri)
            if (b64 != null) vm.updateCaretakerPhoto(c.id, b64)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable { onEdit() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                CaretakerAvatar(c, size = 60.dp)
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.PhotoCamera,
                        contentDescription = "Change photo",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(c.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (c.photoBase64 != null) "Tap photo icon to change" else "Tap photo icon to add a picture",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
private fun AddCaretakerDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Long, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(PaletteChoices.first()) }
    var photoB64 by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) photoB64 = compressUriToBase64(context, uri)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Caretaker") },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(Color(color))
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoB64 != null) {
                            val bmp = remember(photoB64) {
                                try {
                                    val bytes = Base64.decode(photoB64, Base64.DEFAULT)
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                } catch (e: Exception) { null }
                            }
                            if (bmp != null) {
                                androidx.compose.foundation.Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier.size(80.dp).clip(CircleShape),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            }
                        } else {
                            Icon(Icons.Filled.PhotoCamera, contentDescription = null, tint = Color.White)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Text("Color", fontSize = 12.sp)
                Row {
                    PaletteChoices.forEach { c ->
                        Box(
                            modifier = Modifier
                                .padding(4.dp)
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .clickable { color = c }
                                .then(
                                    if (c == color)
                                        Modifier.padding(2.dp)
                                    else Modifier
                                )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onAdd(name.trim(), color, photoB64) }
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditCaretakerDialog(
    caretaker: Caretaker,
    onDismiss: () -> Unit,
    onSave: (String, Long) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(caretaker.name) }
    var color by remember { mutableStateOf(caretaker.color) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Caretaker") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Text("Color", fontSize = 12.sp)
                Row {
                    PaletteChoices.forEach { c ->
                        Box(
                            modifier = Modifier
                                .padding(4.dp)
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .clickable { color = c }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onSave(name.trim(), color) }
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.width(4.dp))
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

private fun compressUriToBase64(context: android.content.Context, uri: Uri): String? {
    return try {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        val original = BitmapFactory.decodeStream(input)
        input.close()
        if (original == null) return null
        val targetSize = 256
        val ratio = targetSize.toFloat() / maxOf(original.width, original.height)
        val scaled = if (ratio < 1f) {
            val m = Matrix().apply { postScale(ratio, ratio) }
            Bitmap.createBitmap(original, 0, 0, original.width, original.height, m, true)
        } else original
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 75, out)
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    } catch (e: Exception) {
        null
    }
}
