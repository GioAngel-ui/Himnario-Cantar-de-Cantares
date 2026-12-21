package com.example.ui.screens

import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AnnouncementStory
import com.example.data.remote.R2UploadResult
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class StoryColorPreset(
    val name: String,
    val bgStart: String,
    val bgEnd: String,
    val textColor: String
)

private val StoryPresets = listOf(
    StoryColorPreset("Templo", "#172A46", "#2D4A73", "#FFFFFF"),
    StoryColorPreset("Vino", "#6E1D24", "#3B0E13", "#FFF8EE"),
    StoryColorPreset("Esmeralda", "#114B3E", "#0B2923", "#FFFFFF"),
    StoryColorPreset("Ámbar", "#7A480B", "#3B2204", "#FFF9ED"),
    StoryColorPreset("Púrpura", "#42215B", "#1F0E2E", "#FFFFFF"),
    StoryColorPreset("Noche", "#121622", "", "#FFFFFF"),
    StoryColorPreset("Pergamino", "#FAF4E6", "#EBDAC0", "#1F1812")
)

private val DurationOptions = listOf(
    12 to "12h",
    24 to "24h",
    36 to "36h",
    48 to "48h",
    72 to "72h",
    168 to "7 días"
)

@Composable
internal fun AdminStoriesTab(
    stories: List<AnnouncementStory>,
    isLoading: Boolean,
    workerUrl: String,
    onSaveWorkerUrl: (String) -> Unit,
    onRefreshStories: () -> Unit,
    onEditStory: (AnnouncementStory) -> Unit,
    onToggleActive: (AnnouncementStory, Boolean) -> Unit,
    onDeleteStory: (AnnouncementStory) -> Unit
) {
    var workerCardExpanded by remember { mutableStateOf(workerUrl.isBlank()) }
    var workerDraft by remember(workerUrl) { mutableStateOf(workerUrl) }
    var storyPendingDelete by remember { mutableStateOf<AnnouncementStory?>(null) }

    if (storyPendingDelete != null) {
        val target = storyPendingDelete!!
        AlertDialog(
            onDismissRequest = { storyPendingDelete = null },
            title = { Text("¿Eliminar historia?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Se eliminará “${target.title.ifBlank { target.text.take(48).ifBlank { "este aviso" } }}” de Firestore para todos los usuarios."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        storyPendingDelete = null
                        onDeleteStory(target)
                    },
                    modifier = Modifier.testTag("confirm_delete_story_button")
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { storyPendingDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Tarjeta de conexión con Cloudflare Worker (R2)
        item(key = "r2_worker_card") {
            val isConfigured = workerUrl.trim().startsWith("https://", ignoreCase = true)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (isConfigured) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { workerCardExpanded = !workerCardExpanded },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isConfigured) Icons.Outlined.CloudDone else Icons.Outlined.CloudUpload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.admin_r2_worker_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isConfigured) {
                                    stringResource(R.string.admin_r2_worker_connected)
                                } else {
                                    "Necesario para subir fotos, videos o PDFs desde el celular"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (workerCardExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = workerCardExpanded) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = workerDraft,
                                onValueChange = { workerDraft = it },
                                label = { Text("URL de subida del Worker") },
                                placeholder = { Text(stringResource(R.string.admin_r2_worker_hint)) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_r2_worker_url_input")
                            )
                            Text(
                                text = "Tu sesión de Google se envía como Bearer Token al Worker para validar que eres administrador antes de guardar en R2.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Button(
                                    onClick = {
                                        onSaveWorkerUrl(workerDraft.trim())
                                        if (workerDraft.trim().startsWith("https://", ignoreCase = true)) {
                                            workerCardExpanded = false
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_r2_worker_save_button")
                                ) {
                                    Text(stringResource(R.string.admin_r2_worker_save))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Encabezado de lista + refrescar
        item(key = "stories_list_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val now = System.currentTimeMillis()
                val activeCount = stories.count { it.isCurrentlyValid(now) }
                Text(
                    text = "Avisos en /announcements ($activeCount vigentes · ${stories.size} total)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                    onClick = onRefreshStories,
                    enabled = !isLoading,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_refresh_stories_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Recargar historias",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (stories.isEmpty() && !isLoading) {
            item(key = "stories_empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Campaign,
                            contentDescription = null,
                            modifier = Modifier.size(36.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.admin_stories_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.admin_stories_empty_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        items(
            items = stories,
            key = { it.id },
            contentType = { "admin_story_card" }
        ) { story ->
            AdminStoryCard(
                story = story,
                onEdit = { onEditStory(story) },
                onToggleActive = { active -> onToggleActive(story, active) },
                onDelete = { storyPendingDelete = story }
            )
        }
    }
}

@Composable
private fun AdminStoryCard(
    story: AnnouncementStory,
    onEdit: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val now = System.currentTimeMillis()
    val isExpired = story.expiresAtMillis in 1..now
    val isValid = story.isCurrentlyValid(now)

    val statusText = when {
        isValid -> formatRemainingLabel(story.expiresAtMillis - now)
        !story.isActive -> "Pausada"
        isExpired -> "Expirada"
        else -> "Inactiva"
    }
    val statusBg = when {
        isValid -> MaterialTheme.colorScheme.primaryContainer
        !story.isActive -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.errorContainer
    }
    val statusFg = when {
        isValid -> MaterialTheme.colorScheme.onPrimaryContainer
        !story.isActive -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onErrorContainer
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onEdit)
            .testTag("admin_story_card_${story.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Miniatura visual de la historia
            StoryMiniThumb(
                story = story,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = story.title.ifBlank {
                        story.text.lineSequence().firstOrNull()?.take(48)?.ifBlank { null }
                            ?: "Aviso (${story.mediaType})"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (story.text.isNotBlank() && story.title.isNotBlank()) {
                    Text(
                        text = story.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = statusBg
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = statusFg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "${story.slideDurationSec}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (story.attachmentUrl.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Outlined.AttachFile,
                            contentDescription = "Tiene archivo adjunto",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Switch(
                checked = story.isActive,
                onCheckedChange = onToggleActive
            )

            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.delete),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun StoryMiniThumb(story: AnnouncementStory, modifier: Modifier = Modifier) {
    when (story.mediaType.lowercase()) {
        "image" -> {
            Box(
                modifier = modifier.background(Color(0xFF151924)),
                contentAlignment = Alignment.Center
            ) {
                if (story.mediaUrl.isNotBlank()) {
                    AsyncImage(
                        model = story.mediaUrl,
                        contentDescription = story.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Outlined.Image, contentDescription = null, tint = Color.White)
                }
            }
        }

        "video" -> {
            Box(
                modifier = modifier.background(Color(0xFF1A1F2E)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Videocam,
                    contentDescription = "Video",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        else -> {
            val start = remember(story.backgroundColor) {
                parseAdminHexColor(story.backgroundColor, Color(0xFF1F385C))
            }
            val end = remember(story.backgroundGradientEnd) {
                if (story.backgroundGradientEnd.isBlank()) null
                else parseAdminHexColor(story.backgroundGradientEnd, start)
            }
            val fg = remember(story.textColor) {
                parseAdminHexColor(story.textColor, Color.White)
            }
            val bgMod = if (end != null) {
                modifier.background(Brush.linearGradient(listOf(start, end)))
            } else {
                modifier.background(start)
            }
            Box(modifier = bgMod, contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.TextFields,
                    contentDescription = "Texto",
                    tint = fg,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
internal fun AnnouncementEditorDialog(
    initial: AnnouncementStory,
    isNew: Boolean,
    isSaving: Boolean,
    workerUrl: String,
    onUploadMedia: suspend (uri: Uri, mediaType: String, folder: String) -> Result<R2UploadResult>,
    onDismiss: () -> Unit,
    onSave: (story: AnnouncementStory, recalculateExpiry: Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()

    var mediaType by remember { mutableStateOf(initial.mediaType.ifBlank { "text" }) }
    var title by remember { mutableStateOf(initial.title) }
    var text by remember { mutableStateOf(initial.text) }
    var mediaUrl by remember { mutableStateOf(initial.mediaUrl) }
    var attachmentUrl by remember { mutableStateOf(initial.attachmentUrl) }
    var attachmentName by remember { mutableStateOf(initial.attachmentName) }
    var attachmentSizeLabel by remember { mutableStateOf(initial.attachmentSizeLabel) }
    var bgColor by remember { mutableStateOf(initial.backgroundColor.ifBlank { "#172A46" }) }
    var bgGradientEnd by remember { mutableStateOf(initial.backgroundGradientEnd) }
    var textColor by remember { mutableStateOf(initial.textColor.ifBlank { "#FFFFFF" }) }
    var fontStyle by remember { mutableStateOf(initial.fontStyle.ifBlank { "sans" }) }
    var durationHours by remember { mutableIntStateOf(initial.durationHours.takeIf { it in setOf(12, 24, 36, 48, 72, 168) } ?: 24) }
    var slideDurationSecStr by remember { mutableStateOf(initial.slideDurationSec.coerceIn(3, 60).toString()) }
    var isActive by remember { mutableStateOf(initial.isActive) }
    var recalculateExpiry by remember { mutableStateOf(isNew || initial.expiresAtMillis <= System.currentTimeMillis()) }

    var isUploadingMedia by remember { mutableStateOf(false) }
    var isUploadingAttachment by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }

    // Selector de fotos/videos sin permisos de almacenamiento (Android Photo Picker - Google Play Policy)
    val visualMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isUploadingMedia = true
            uploadError = null
            val targetType = if (mediaType == "video") "video" else "image"
            val res = onUploadMedia(uri, targetType, "announcements")
            isUploadingMedia = false
            res.onSuccess { uploaded ->
                mediaUrl = uploaded.url
            }.onFailure { err ->
                uploadError = err.localizedMessage ?: "No se pudo subir el archivo a Cloudflare R2."
            }
        }
    }

    // Selector de archivo adjunto descargable (SAF OpenDocument - sin permisos)
    val attachmentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isUploadingAttachment = true
            uploadError = null
            val res = onUploadMedia(uri, "attachment", "announcements/attachments")
            isUploadingAttachment = false
            res.onSuccess { uploaded ->
                attachmentUrl = uploaded.url
                if (attachmentName.isBlank()) {
                    attachmentName = uploaded.fileName
                }
                attachmentSizeLabel = uploaded.sizeLabel
            }.onFailure { err ->
                uploadError = err.localizedMessage ?: "No se pudo subir el archivo adjunto."
            }
        }
    }

    val isBusy = isSaving || isUploadingMedia || isUploadingAttachment

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            Text(
                text = if (isNew) stringResource(R.string.admin_new_story) else "Editar historia",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Vista previa en vivo
                StoryLivePreviewCard(
                    mediaType = mediaType,
                    title = title,
                    text = text,
                    mediaUrl = mediaUrl,
                    bgColor = bgColor,
                    bgGradientEnd = bgGradientEnd,
                    textColor = textColor,
                    fontStyle = fontStyle
                )

                // Formato
                Text(
                    text = "Formato",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mediaType == "text",
                        onClick = { mediaType = "text" },
                        label = { Text("Texto") },
                        leadingIcon = { Icon(Icons.Outlined.TextFields, null, Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = mediaType == "image",
                        onClick = { mediaType = "image" },
                        label = { Text("Imagen") },
                        leadingIcon = { Icon(Icons.Outlined.Image, null, Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = mediaType == "video",
                        onClick = { mediaType = "video" },
                        label = { Text("Video") },
                        leadingIcon = { Icon(Icons.Outlined.Videocam, null, Modifier.size(16.dp)) }
                    )
                }

                // Carga desde galería para Imagen / Video
                if (mediaType == "image" || mediaType == "video") {
                    val workerReady = workerUrl.trim().startsWith("https://", ignoreCase = true)
                    OutlinedButton(
                        onClick = {
                            if (!workerReady) {
                                uploadError = "Configura primero la URL HTTPS de tu Cloudflare Worker en la tarjeta superior para subir archivos directo desde el celular."
                                return@OutlinedButton
                            }
                            val req = if (mediaType == "video") {
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            } else {
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            }
                            visualMediaPicker.launch(req)
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("admin_story_pick_media_button")
                    ) {
                        if (isUploadingMedia) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.admin_uploading_r2))
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (mediaType == "video") stringResource(R.string.admin_pick_video)
                                else stringResource(R.string.admin_pick_image)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = mediaUrl,
                        onValueChange = { mediaUrl = it },
                        label = { Text("URL HTTPS de ${if (mediaType == "video") "video" else "imagen"}") },
                        placeholder = { Text("https://…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!uploadError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = uploadError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título o etiqueta (opcional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_story_title_input")
                )

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = {
                        Text(
                            if (mediaType == "text") "Mensaje principal"
                            else "Pie de foto o descripción (opcional)"
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_story_text_input")
                )

                // Paletas de fondo y tipografía para historias de texto
                if (mediaType == "text") {
                    Text(
                        text = "Color de fondo",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StoryPresets.forEach { preset ->
                            val selected = bgColor.equals(preset.bgStart, ignoreCase = true) &&
                                bgGradientEnd.equals(preset.bgEnd, ignoreCase = true)
                            val cStart = parseAdminHexColor(preset.bgStart, Color(0xFF172A46))
                            val cEnd = if (preset.bgEnd.isNotBlank()) {
                                parseAdminHexColor(preset.bgEnd, cStart)
                            } else {
                                cStart
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        bgColor = preset.bgStart
                                        bgGradientEnd = preset.bgEnd
                                        textColor = preset.textColor
                                    }
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(cStart, cEnd)))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                            shape = CircleShape
                                        )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Text(
                        text = "Tipografía",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("sans" to "Moderna", "serif" to "Clásica", "bold" to "Negrita").forEach { (key, label) ->
                            FilterChip(
                                selected = fontStyle == key,
                                onClick = { fontStyle = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                HorizontalDivider()

                // Vigencia y duración por diapositiva
                Text(
                    text = "Vigencia del aviso",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DurationOptions.forEach { (hours, label) ->
                        FilterChip(
                            selected = durationHours == hours,
                            onClick = {
                                durationHours = hours
                                recalculateExpiry = true
                            },
                            label = { Text(label) }
                        )
                    }
                }

                if (!isNew) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Renovar vigencia desde ahora",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = recalculateExpiry,
                            onCheckedChange = { recalculateExpiry = it }
                        )
                    }
                }

                OutlinedTextField(
                    value = slideDurationSecStr,
                    onValueChange = { slideDurationSecStr = it.filter(Char::isDigit).take(2) },
                    label = { Text("Segundos en pantalla (3 a 60)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                // Archivo descargable opcional
                Text(
                    text = "Archivo adjunto descargable (opcional)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedButton(
                    onClick = {
                        if (!workerUrl.trim().startsWith("https://", ignoreCase = true)) {
                            uploadError = "Configura primero la URL HTTPS de tu Cloudflare Worker para subir archivos adjuntos."
                            return@OutlinedButton
                        }
                        attachmentPicker.launch(arrayOf("*/*"))
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    if (isUploadingAttachment) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.admin_uploading_r2))
                    } else {
                        Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.admin_pick_attachment))
                    }
                }

                OutlinedTextField(
                    value = attachmentUrl,
                    onValueChange = { attachmentUrl = it },
                    label = { Text("URL del adjunto (PDF, audio, ZIP…)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (attachmentUrl.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = attachmentName,
                            onValueChange = { attachmentName = it },
                            label = { Text("Nombre visible") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = attachmentSizeLabel,
                            onValueChange = { attachmentSizeLabel = it },
                            label = { Text("Peso") },
                            placeholder = { Text("1.2 MB") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Historia activa inmediatamente",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim().take(100)
                    val cleanText = text.trim().take(1000)
                    val cleanMediaUrl = mediaUrl.trim().take(1000)
                    val cleanAttachUrl = attachmentUrl.trim().take(1000)

                    if (mediaType == "text" && cleanText.isEmpty() && cleanAttachUrl.isEmpty()) {
                        uploadError = "Escribe el mensaje principal antes de publicar la historia de texto."
                        return@Button
                    }
                    if (mediaType != "text" &&
                        !cleanMediaUrl.startsWith("https://", ignoreCase = true)
                    ) {
                        uploadError = "Sube un archivo desde tu galería o ingresa una URL HTTPS válida."
                        return@Button
                    }
                    if (cleanAttachUrl.isNotEmpty() &&
                        !cleanAttachUrl.startsWith("https://", ignoreCase = true)
                    ) {
                        uploadError = "La URL del archivo adjunto debe comenzar con https://."
                        return@Button
                    }
                    uploadError = null
                    val slideSec = (slideDurationSecStr.toIntOrNull() ?: 7).coerceIn(3, 60)
                    onSave(
                        initial.copy(
                            mediaType = mediaType,
                            title = cleanTitle,
                            text = cleanText,
                            mediaUrl = cleanMediaUrl,
                            attachmentUrl = cleanAttachUrl,
                            attachmentName = attachmentName.trim(),
                            attachmentSizeLabel = attachmentSizeLabel.trim(),
                            backgroundColor = bgColor.trim(),
                            backgroundGradientEnd = bgGradientEnd.trim(),
                            textColor = textColor.trim(),
                            fontStyle = fontStyle,
                            durationHours = durationHours,
                            slideDurationSec = slideSec,
                            isActive = isActive
                        ),
                        recalculateExpiry
                    )
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("admin_story_save_button")
            ) {
                Text(if (isSaving) "Publicando…" else if (isNew) "Publicar" else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun StoryLivePreviewCard(
    mediaType: String,
    title: String,
    text: String,
    mediaUrl: String,
    bgColor: String,
    bgGradientEnd: String,
    textColor: String,
    fontStyle: String
) {
    val startColor = parseAdminHexColor(bgColor, Color(0xFF172A46))
    val endColor = if (bgGradientEnd.isBlank()) null else parseAdminHexColor(bgGradientEnd, startColor)
    val fgColor = parseAdminHexColor(textColor, Color.White)
    val (ff, fw) = when (fontStyle.lowercase()) {
        "serif" -> LoraFontFamily to FontWeight.Medium
        "bold" -> PlusJakartaFontFamily to FontWeight.ExtraBold
        else -> PlusJakartaFontFamily to FontWeight.Medium
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(16.dp))
            .let { base ->
                if (mediaType == "text" && endColor != null) {
                    base.drawWithCache {
                        val rad = Math.toRadians(160.0)
                        val dx = sin(rad).toFloat()
                        val dy = -cos(rad).toFloat()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val half = hypot(size.width, size.height) / 2f
                        val brush = Brush.linearGradient(
                            colors = listOf(startColor, endColor),
                            start = Offset(cx - dx * half, cy - dy * half),
                            end = Offset(cx + dx * half, cy + dy * half)
                        )
                        onDrawBehind { drawRect(brush = brush) }
                    }
                } else if (mediaType == "text") {
                    base.background(startColor)
                } else {
                    base.background(Color(0xFF0E131F))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        when (mediaType) {
            "image" -> {
                if (mediaUrl.isNotBlank()) {
                    AsyncImage(
                        model = mediaUrl,
                        contentDescription = "Vista previa de historia",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x55000000))
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Image, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(30.dp))
                        Text("Elige una imagen de tu galería", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                    }
                }
            }

            "video" -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.Videocam, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(32.dp))
                    Text(
                        text = if (mediaUrl.isNotBlank()) "Video listo para publicar" else "Elige un video de tu galería",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            else -> {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (title.isNotBlank()) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ff,
                                fontWeight = FontWeight.Bold
                            ),
                            color = fgColor.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = text.ifBlank { "Vista previa de tu aviso…" },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = ff,
                            fontWeight = fw,
                            fontSize = 14.sp
                        ),
                        color = fgColor,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun parseAdminHexColor(raw: String, fallback: Color): Color {
    val clean = raw.trim()
    if (clean.isEmpty()) return fallback
    return runCatching {
        val hex = if (clean.startsWith("#")) clean else "#$clean"
        Color(AndroidColor.parseColor(hex))
    }.getOrElse { fallback }
}

private fun formatRemainingLabel(remainingMillis: Long): String {
    val totalMins = (remainingMillis / 60_000L).coerceAtLeast(1L)
    val hours = totalMins / 60L
    val days = hours / 24L
    return when {
        days >= 1L -> "Vigente · ${days}d ${hours % 24}h"
        hours >= 1L -> "Vigente · ${hours}h"
        else -> "Vigente · ${totalMins}m"
    }
}
