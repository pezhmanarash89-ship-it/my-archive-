package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.local.entity.AttachmentEntity
import com.example.data.storage.AttachmentStorageManager
import com.example.domain.model.AttachmentType
import java.io.File

sealed class PendingAttachment {
    data class FromUri(
        val uri: Uri,
        val forcedType: AttachmentType?
    ) : PendingAttachment()

    data class FromCameraFile(
        val file: File,
        val displayName: String
    ) : PendingAttachment()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttachmentPickerCard(
    title: String,
    storageManager: AttachmentStorageManager,
    existingAttachments: List<AttachmentEntity>,
    pendingAttachments: List<PendingAttachment>,
    onAddPending: (List<PendingAttachment>) -> Unit,
    onRemovePending: (Int) -> Unit,
    onDeleteExisting: (Long) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val imageFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddPending(uris.map { PendingAttachment.FromUri(it, AttachmentType.IMAGE) })
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddPending(uris.map { PendingAttachment.FromUri(it, AttachmentType.IMAGE) })
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddPending(uris.map { PendingAttachment.FromUri(it, null) })
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        if (success && file != null && file.exists()) {
            onAddPending(
                listOf(
                    PendingAttachment.FromCameraFile(
                        file = file,
                        displayName = "عکس_${System.currentTimeMillis()}.jpg"
                    )
                )
            )
        }
        pendingCameraFile = null
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val launched = runCatching {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }.isSuccess
                        if (!launched) {
                            runCatching { imageFilePickerLauncher.launch(arrayOf("image/*")) }
                                .onFailure { onMessage("امکان باز کردن انتخابگر تصویر وجود ندارد") }
                        }
                    },
                    modifier = Modifier.testTag("form_pick_gallery_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("گالری تصاویر")
                }

                FilledTonalButton(
                    onClick = {
                        runCatching {
                            imageFilePickerLauncher.launch(arrayOf("image/*"))
                        }.onFailure {
                            onMessage("امکان باز کردن فایل‌منیجر تصویر وجود ندارد")
                        }
                    },
                    modifier = Modifier.testTag("form_pick_image_file_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("فایل تصویر")
                }

                FilledTonalButton(
                    onClick = {
                        runCatching {
                            val file = storageManager.createCameraTempFile()
                            pendingCameraFile = file
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                file
                            )
                            cameraLauncher.launch(uri)
                        }.onFailure {
                            pendingCameraFile = null
                            onMessage("دوربین در دسترس نیست؛ از گالری یا فایل تصویر استفاده کنید")
                        }
                    },
                    modifier = Modifier.testTag("form_camera_button")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("دوربین")
                }

                FilledTonalButton(
                    onClick = {
                        runCatching {
                            documentPickerLauncher.launch(
                                arrayOf(
                                    "application/pdf",
                                    "text/plain",
                                    "application/msword",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "application/vnd.ms-excel",
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "*/*"
                                )
                            )
                        }.onFailure {
                            onMessage("امکان باز کردن انتخابگر فایل وجود ندارد")
                        }
                    },
                    modifier = Modifier.testTag("form_pick_document_button")
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("سند / فایل")
                }
            }

            if (existingAttachments.isNotEmpty() || pendingAttachments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(existingAttachments, key = { _, a -> "ex_${a.id}" }) { _, att ->
                        val isImage = att.attachmentType == AttachmentType.IMAGE.name
                        val thumb = storageManager.resolveThumbnailOrOriginal(
                            att.storedRelativePath,
                            att.thumbnailRelativePath
                        )
                        AttachmentThumbTile(
                            model = if (isImage && thumb.exists()) thumb else null,
                            label = att.fileName,
                            onRemove = { onDeleteExisting(att.id) }
                        )
                    }
                    itemsIndexed(pendingAttachments) { idx, item ->
                        val model: Any? = when (item) {
                            is PendingAttachment.FromUri -> {
                                val mime = context.contentResolver.getType(item.uri) ?: ""
                                if (item.forcedType == AttachmentType.IMAGE || mime.startsWith("image/")) item.uri else null
                            }
                            is PendingAttachment.FromCameraFile -> item.file
                        }
                        val label = when (item) {
                            is PendingAttachment.FromUri -> "پیوست جدید"
                            is PendingAttachment.FromCameraFile -> item.displayName
                        }
                        AttachmentThumbTile(
                            model = model,
                            label = label,
                            onRemove = { onRemovePending(idx) }
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "می‌توانید همین‌جا یک یا چند تصویر، عکس دوربین یا سند اضافه کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AttachmentThumbTile(
    model: Any?,
    label: String,
    onRemove: () -> Unit
) {
    Column(modifier = Modifier.width(96.dp)) {
        Box(
            modifier = Modifier
                .size(96.dp, 84.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "حذف پیوست",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
