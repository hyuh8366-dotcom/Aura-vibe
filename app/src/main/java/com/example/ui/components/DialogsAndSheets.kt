package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AlbumWithTracks
import com.example.data.model.TrackEntity
import com.example.ui.theme.SpotifyCard
import com.example.ui.theme.SpotifyCardElevated
import com.example.ui.theme.SpotifyDeepBlack
import com.example.ui.theme.SpotifyGray
import com.example.ui.theme.SpotifyGreen
import com.example.ui.theme.SpotifyWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportMusicSheet(
    onDismiss: () -> Unit,
    onPickPhoneFiles: () -> Unit,
    onPickPhoneFolder: () -> Unit,
    onOpenUrlDialog: () -> Unit,
    onOpenCreateAlbum: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SpotifyCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 28.dp)
                .testTag("import_music_sheet")
        ) {
            Text(
                text = "إضافة إلى Vibe Aura",
                style = MaterialTheme.typography.titleLarge,
                color = SpotifyWhite,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )

            ListItem(
                headlineContent = { Text("اختيار أغاني من الهاتف", color = SpotifyWhite) },
                supportingContent = { Text("MP3, M4A, WAV, FLAC وغيرها من جهازك", color = SpotifyGray) },
                leadingContent = { Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = SpotifyGreen) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clickable {
                        onDismiss()
                        onPickPhoneFiles()
                    }
                    .testTag("import_phone_files_item")
            )

            ListItem(
                headlineContent = { Text("استيراد مجلد موسيقى كامل", color = SpotifyWhite) },
                supportingContent = { Text("إضافة جميع الأغاني داخل مجلد من الهاتف دفعة واحدة", color = SpotifyGray) },
                leadingContent = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = SpotifyGreen) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clickable {
                        onDismiss()
                        onPickPhoneFolder()
                    }
                    .testTag("import_phone_folder_item")
            )

            ListItem(
                headlineContent = { Text("إضافة أغنية عبر رابط مباشر", color = SpotifyWhite) },
                supportingContent = { Text("أضف رابط صوت لتشغيله وتنزيله بدون نت", color = SpotifyGray) },
                leadingContent = { Icon(Icons.Rounded.Link, contentDescription = null, tint = SpotifyGreen) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clickable {
                        onDismiss()
                        onOpenUrlDialog()
                    }
                    .testTag("import_url_item")
            )

            ListItem(
                headlineContent = { Text("إنشاء ألبوم جديد", color = SpotifyWhite) },
                supportingContent = { Text("اجمع أغانيك المفضلة في ألبوم ونزّله بالكامل بدون نت", color = SpotifyGray) },
                leadingContent = { Icon(Icons.Rounded.Album, contentDescription = null, tint = SpotifyGreen) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clickable {
                        onDismiss()
                        onOpenCreateAlbum()
                    }
                    .testTag("create_album_from_sheet_item")
            )
        }
    }
}

@Composable
fun CreateAlbumDialog(
    pickedCoverUri: Uri?,
    onPickCoverImage: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, coverUri: String?, coverKey: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedPreset by remember { mutableStateOf("chill") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpotifyCardElevated,
        title = { Text("إنشاء ألبوم جديد", color = SpotifyWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الألبوم") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpotifyGreen,
                        focusedLabelColor = SpotifyGreen,
                        focusedTextColor = SpotifyWhite,
                        unfocusedTextColor = SpotifyWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("album_name_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("وصف مختصر (اختياري)") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpotifyGreen,
                        focusedLabelColor = SpotifyGreen,
                        focusedTextColor = SpotifyWhite,
                        unfocusedTextColor = SpotifyWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("اختر غلافاً فنياً أو صورة من الهاتف", style = MaterialTheme.typography.labelLarge, color = SpotifyGray)

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(listOf("chill", "energy", "focus", "night")) { key ->
                        val selected = pickedCoverUri == null && selectedPreset == key
                        CoverArtwork(
                            artworkUri = null,
                            defaultCoverKey = key,
                            contentDescription = key,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .size(56.dp)
                                .then(
                                    if (selected) Modifier.border(2.dp, SpotifyGreen, RoundedCornerShape(10.dp))
                                    else Modifier
                                )
                                .clickable { selectedPreset = key }
                        )
                    }
                }

                OutlinedButton(
                    onClick = onPickCoverImage,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, tint = SpotifyGreen)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (pickedCoverUri != null) "تم اختيار صورة غلاف ✓" else "اختيار صورة غلاف من الهاتف",
                        color = SpotifyWhite
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SpotifyGreen,
                    contentColor = SpotifyDeepBlack
                ),
                onClick = {
                    onConfirm(name, description, pickedCoverUri?.toString(), selectedPreset)
                },
                modifier = Modifier.testTag("confirm_create_album_button")
            ) {
                Text("إنشاء")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = SpotifyGray)
            }
        }
    )
}

@Composable
fun DirectUrlDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, artist: String, url: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    val isValidUrl = url.trim().startsWith("http://") || url.trim().startsWith("https://")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpotifyCardElevated,
        title = { Text("إضافة أغنية عبر رابط", color = SpotifyWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("اسم الأغنية") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpotifyGreen,
                        focusedTextColor = SpotifyWhite,
                        unfocusedTextColor = SpotifyWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("اسم الفنان") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpotifyGreen,
                        focusedTextColor = SpotifyWhite,
                        unfocusedTextColor = SpotifyWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("رابط MP3 / M4A / OGG") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SpotifyGreen,
                        focusedTextColor = SpotifyWhite,
                        unfocusedTextColor = SpotifyWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("url_input_field")
                )
            }
        },
        confirmButton = {
            Button(
                enabled = isValidUrl,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SpotifyGreen,
                    contentColor = SpotifyDeepBlack
                ),
                onClick = { onConfirm(title, artist, url) },
                modifier = Modifier.testTag("confirm_add_url_button")
            ) {
                Text("إضافة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = SpotifyGray)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTrackToAlbumSheet(
    track: TrackEntity,
    albums: List<AlbumWithTracks>,
    existingAlbumIds: List<Long>,
    onDismiss: () -> Unit,
    onSelectAlbum: (AlbumWithTracks) -> Unit,
    onCreateNewAlbum: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SpotifyCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
                .testTag("add_to_album_sheet")
        ) {
            Text(
                text = "إضافة \"${track.title}\" إلى ألبوم",
                style = MaterialTheme.typography.titleLarge,
                color = SpotifyWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )

            ListItem(
                headlineContent = { Text("إنشاء ألبوم جديد لهذه الأغنية", color = SpotifyGreen) },
                leadingContent = { Icon(Icons.Rounded.Add, contentDescription = null, tint = SpotifyGreen) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable {
                    onDismiss()
                    onCreateNewAlbum()
                }
            )

            LazyColumn(modifier = Modifier.height(280.dp)) {
                items(albums, key = { it.album.id }) { item ->
                    val alreadyAdded = item.album.id in existingAlbumIds
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectAlbum(item)
                                onDismiss()
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        CoverArtwork(
                            artworkUri = item.album.coverUri,
                            defaultCoverKey = item.album.defaultCoverKey,
                            contentDescription = item.album.name,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.album.name, style = MaterialTheme.typography.titleMedium, color = SpotifyWhite)
                            Text("${item.totalCount} أغاني", style = MaterialTheme.typography.bodyMedium, color = SpotifyGray)
                        }
                        if (alreadyAdded) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "مضافة بالفعل", tint = SpotifyGreen)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTracksToAlbumPickerSheet(
    albumName: String,
    allTracks: List<TrackEntity>,
    alreadyInAlbumIds: Set<Long>,
    onDismiss: () -> Unit,
    onAddSelected: (List<Long>) -> Unit
) {
    val selectedIds = remember { mutableStateListOf<Long>() }
    val candidates = remember(allTracks, alreadyInAlbumIds) {
        allTracks.filter { it.id !in alreadyInAlbumIds }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SpotifyCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
                .testTag("batch_add_tracks_sheet")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "أضف أغاني إلى $albumName",
                    style = MaterialTheme.typography.titleLarge,
                    color = SpotifyWhite,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Button(
                    enabled = selectedIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SpotifyGreen,
                        contentColor = SpotifyDeepBlack
                    ),
                    onClick = {
                        onAddSelected(selectedIds.toList())
                        onDismiss()
                    }
                ) {
                    Text("إضافة (${selectedIds.size})")
                }
            }

            if (candidates.isEmpty()) {
                Text(
                    text = "جميع أغاني مكتبتك مضافة بالفعل في هذا الألبوم!",
                    style = MaterialTheme.typography.bodyLarge,
                    color = SpotifyGray,
                    modifier = Modifier.padding(24.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(candidates, key = { it.id }) { track ->
                        val checked = track.id in selectedIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedIds.remove(track.id) else selectedIds.add(track.id)
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (it) selectedIds.add(track.id) else selectedIds.remove(track.id)
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = SpotifyGreen,
                                    checkmarkColor = SpotifyDeepBlack
                                )
                            )
                            CoverArtwork(
                                artworkUri = track.artworkUri,
                                defaultCoverKey = track.defaultCoverKey,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, color = SpotifyWhite, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text(track.artist, color = SpotifyGray, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
