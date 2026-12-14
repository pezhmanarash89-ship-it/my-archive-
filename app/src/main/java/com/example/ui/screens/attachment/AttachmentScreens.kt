package com.example.ui.screens.attachment

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.entity.AttachmentEntity
import com.example.domain.model.AttachmentType
import com.example.ui.components.ArchiveTopBar
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.viewmodel.ArchiveViewModel
import com.example.util.JalaliCalendar
import com.example.util.PersianFormatter
import com.example.util.RecordExporter
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttachmentGalleryScreen(
    recordId: Long?,
    transactionId: Long?,
    viewModel: ArchiveViewModel,
    onBack: () -> Unit,
    onOpenImageViewer: (Long) -> Unit
) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val attachmentsFlow = remember(recordId, transactionId) {
        when {
            recordId != null -> viewModel.observeAttachmentsForRecord(recordId)
            transactionId != null -> viewModel.observeAttachmentsForTransaction(transactionId)
            else -> viewModel.allActiveAttachments
        }
    }
    val attachments by attachmentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var renamingAttachment by remember { mutableStateOf<AttachmentEntity?>(null) }
    var editingCaptionAttachment by remember { mutableStateOf<AttachmentEntity?>(null) }
    var deletingAttachment by remember { mutableStateOf<AttachmentEntity?>(null) }

    val imageFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            viewModel.addAttachmentFromUri(
                recordId = recordId,
                transactionId = transactionId,
                uri = uri,
                forcedType = AttachmentType.IMAGE
            )
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        uris.forEach { uri ->
            viewModel.addAttachmentFromUri(
                recordId = recordId,
                transactionId = transactionId,
                uri = uri,
                forcedType = AttachmentType.IMAGE
            )
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            viewModel.addAttachmentFromUri(
                recordId = recordId,
                transactionId = transactionId,
                uri = uri
            )
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        if (success && file != null && file.exists()) {
            viewModel.addAttachmentFromFile(
                recordId = recordId,
                transactionId = transactionId,
                file = file,
                displayName = "عکس_${System.currentTimeMillis()}.jpg",
                mimeType = "image/jpeg"
            )
        }
        pendingCameraFile = null
    }

    val isScoped = recordId != null || transactionId != null

    Scaffold(
        topBar = {
            ArchiveTopBar(
                title = if (isScoped) "مدیریت پیوست‌ها" else "گالری همه پیوست‌ها",
                onBack = onBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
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
                                .onFailure {
                                    scope.launch { snackbarHostState.showSnackbar("امکان باز کردن انتخابگر تصویر وجود ندارد") }
                                }
                        }
                    },
                    modifier = Modifier.testTag("pick_images_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("گالری", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = {
                        runCatching { imageFilePickerLauncher.launch(arrayOf("image/*")) }
                            .onFailure {
                                scope.launch { snackbarHostState.showSnackbar("امکان باز کردن فایل‌منیجر تصویر وجود ندارد") }
                            }
                    },
                    modifier = Modifier.testTag("pick_image_files_button")
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("فایل عکس", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = {
                        runCatching {
                            val file = viewModel.storageManager.createCameraTempFile()
                            pendingCameraFile = file
                            val uri: Uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                file
                            )
                            cameraLauncher.launch(uri)
                        }.onFailure {
                            pendingCameraFile = null
                            scope.launch { snackbarHostState.showSnackbar("دوربین در دسترس نیست؛ از گالری یا فایل عکس استفاده کنید") }
                        }
                    },
                    modifier = Modifier.testTag("camera_capture_button")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("دوربین", maxLines = 1)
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
                            scope.launch { snackbarHostState.showSnackbar("امکان باز کردن فایل‌منیجر وجود ندارد") }
                        }
                    },
                    modifier = Modifier.testTag("pick_documents_button")
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("سند", maxLines = 1)
                }
            }

            if (attachments.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.AttachFile,
                    title = "پیوستی وجود ندارد",
                    subtitle = if (isScoped) "می‌توانید از گالری، فایل عکس، دوربین یا سند اضافه کنید."
                    else "می‌توانید مستقیماً اینجا تصویر یا سند اضافه کنید؛ پیوست‌های رکوردها و تراکنش‌ها نیز در اینجا نمایش داده می‌شوند."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(attachments, key = { it.id }) { att ->
                        val isImage = att.attachmentType == AttachmentType.IMAGE.name
                        val thumb = viewModel.storageManager.resolveThumbnailOrOriginal(
                            att.storedRelativePath,
                            att.thumbnailRelativePath
                        )
                        val fullFile = viewModel.storageManager.resolveFile(att.storedRelativePath)
                        val fileMissing = !fullFile.exists()

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (fileMissing) {
                                        scope.launch { snackbarHostState.showSnackbar("فایل پیوست در حافظه یافت نشد") }
                                    } else if (isImage) {
                                        onOpenImageViewer(att.id)
                                    } else {
                                        val ok = RecordExporter.openAttachment(context, fullFile, att.mimeType)
                                        if (!ok) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("برنامه‌ای برای باز کردن این فرمت نصب نیست")
                                            }
                                        }
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isImage && thumb.exists()) {
                                    AsyncImage(
                                        model = thumb,
                                        contentDescription = att.fileName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Description,
                                            contentDescription = att.fileName,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = att.fileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (att.caption.isNotBlank()) {
                                        Text(
                                            text = att.caption,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${PersianFormatter.formatFileSize(att.fileSizeBytes, prefs.numeralMode)} • ${
                                            JalaliCalendar.format(att.createdAt, prefs.dateFormat, prefs.numeralMode)
                                        }",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (fileMissing) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!isImage && !fileMissing) {
                                    IconButton(onClick = {
                                        RecordExporter.openAttachment(context, fullFile, att.mimeType)
                                    }) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = "باز کردن سند")
                                    }
                                }
                                IconButton(onClick = { renamingAttachment = att }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "تغییر نام")
                                }
                                IconButton(onClick = { editingCaptionAttachment = att }) {
                                    Icon(Icons.Rounded.Info, contentDescription = "توضیح تصویر")
                                }
                                IconButton(onClick = { deletingAttachment = att }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "حذف پیوست",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renamingAttachment?.let { target ->
        var newName by remember(target) { mutableStateOf(target.fileName) }
        AlertDialog(
            onDismissRequest = { renamingAttachment = null },
            title = { Text("تغییر نام پیوست") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("نام جدید") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameAttachment(target.id, newName)
                    renamingAttachment = null
                }) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { renamingAttachment = null }) { Text("انصراف") }
            }
        )
    }

    editingCaptionAttachment?.let { target ->
        var caption by remember(target) { mutableStateOf(target.caption) }
        AlertDialog(
            onDismissRequest = { editingCaptionAttachment = null },
            title = { Text("توضیح / کپشن پیوست") },
            text = {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("توضیح کوتاه") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateAttachmentCaption(target.id, caption)
                    editingCaptionAttachment = null
                }) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { editingCaptionAttachment = null }) { Text("انصراف") }
            }
        )
    }

    deletingAttachment?.let { target ->
        ConfirmationDialog(
            title = "حذف پیوست",
            message = "آیا از حذف «${target.fileName}» اطمینان دارید؟",
            confirmText = "حذف",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteAttachment(target.id)
                deletingAttachment = null
            },
            onDismiss = { deletingAttachment = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageViewerScreen(
    attachmentId: Long,
    viewModel: ArchiveViewModel,
    onBack: () -> Unit
) {
    val allAttachments by viewModel.allActiveAttachments.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val attachment = remember(allAttachments, attachmentId) {
        allAttachments.firstOrNull { it.id == attachmentId }
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var showCaptionDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = attachment?.fileName ?: "نمایشگر تصویر",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    if (attachment != null) {
                        IconButton(onClick = { showCaptionDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "ویرایش توضیح", tint = Color.White)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black.copy(alpha = 0.75f))
            )
        },
        containerColor = Color.Black
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            val file = attachment?.let { viewModel.storageManager.resolveFile(it.storedRelativePath) }
            if (attachment == null || file == null || !file.exists()) {
                Text(
                    text = "فایل تصویر در دسترس نیست",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                AsyncImage(
                    model = file,
                    contentDescription = attachment.fileName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = newScale
                                offset = if (newScale > 1f) {
                                    Offset(offset.x + pan.x, offset.y + pan.y)
                                } else {
                                    Offset.Zero
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.5f
                                    }
                                }
                            )
                        }
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                )

                // Metadata & caption footer
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(16.dp)
                ) {
                    if (attachment.caption.isNotBlank()) {
                        Text(
                            text = attachment.caption,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = "${PersianFormatter.formatFileSize(attachment.fileSizeBytes, prefs.numeralMode)} • ${
                            JalaliCalendar.format(attachment.createdAt, prefs.dateFormat, prefs.numeralMode)
                        } • ${attachment.mimeType}",
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }

    if (showCaptionDialog && attachment != null) {
        var caption by remember(attachment) { mutableStateOf(attachment.caption) }
        AlertDialog(
            onDismissRequest = { showCaptionDialog = false },
            title = { Text("ویرایش توضیح تصویر") },
            text = {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("کپشن تصویر") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateAttachmentCaption(attachment.id, caption)
                    showCaptionDialog = false
                }) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { showCaptionDialog = false }) { Text("انصراف") }
            }
        )
    }
}
