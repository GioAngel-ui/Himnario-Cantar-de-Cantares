package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AnnouncementStory
import com.example.data.model.Canto
import com.example.data.model.Corito
import com.example.data.model.Estribillo
import com.example.data.model.Estrofa
import com.example.data.model.HymnNumberFormatter
import com.example.data.model.RemoteAppTheme
import com.example.data.model.SyncPhase
import com.example.data.model.SyncUiState
import com.example.data.remote.R2UploadResult
import com.example.search.HymnSearchEngine
import com.example.ui.admin.AdminAuthHelper
import com.example.ui.admin.AdminSignInResult
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private data class EditableSongItem(
    val docId: String,
    val section: String, // "hymns" | "refrains" | "choruses"
    val number: String,
    val numberSuffix: String = "",
    val title: String,
    val category: String,
    val lyricsText: String,
    val audioUrl: String,
    val audioDurationSec: Int,
    val reviewStatus: String,
    val version: Long,
    val isNew: Boolean
)

@Composable
fun AdminScreen(
    cantos: List<Canto>,
    estribillos: List<Estribillo>,
    coritos: List<Corito>,
    remoteThemes: List<RemoteAppTheme>,
    activeRemoteTheme: RemoteAppTheme?,
    syncState: SyncUiState = SyncUiState(),
    onFullResync: () -> Unit = {},
    onCheckAdmin: suspend (FirebaseUser) -> Result<Boolean>,
    onSaveSong: suspend (
        docId: String,
        section: String,
        number: String,
        title: String,
        category: String,
        estrofas: List<Estrofa>,
        audioUrl: String,
        audioDurationSec: Int,
        reviewStatus: String,
        currentVersion: Long,
        isNew: Boolean,
        numberSuffix: String
    ) -> Result<Unit>,
    onDeleteCorito: suspend (docId: String) -> Result<Unit>,
    onSetActiveTheme: suspend (themeId: String, announcementText: String?) -> Result<Unit>,
    cloudflareWorkerUrl: String = "",
    onSaveCloudflareWorkerUrl: (String) -> Unit = {},
    onLoadAdminStories: suspend () -> Result<List<AnnouncementStory>> = { Result.success(emptyList()) },
    onSaveStory: suspend (AnnouncementStory, Boolean, Boolean) -> Result<String> = { _, _, _ -> Result.failure(UnsupportedOperationException()) },
    onToggleStoryActive: suspend (String, Boolean) -> Result<Unit> = { _, _ -> Result.failure(UnsupportedOperationException()) },
    onDeleteStory: suspend (String) -> Result<Unit> = { Result.failure(UnsupportedOperationException()) },
    onUploadStoryMedia: suspend (Uri, String, String) -> Result<R2UploadResult> = { _, _, _ -> Result.failure(UnsupportedOperationException()) },
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentUser by remember {
        mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull())
    }
    var isAuthorized by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var isCheckingAuth by remember { mutableStateOf(false) }
    var authCheckTrigger by remember { mutableIntStateOf(0) }
    var authError by remember { mutableStateOf<String?>(null) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var sectionFilter by remember { mutableStateOf("choruses") } // "hymns" | "refrains" | "choruses"
    var editingItem by remember { mutableStateOf<EditableSongItem?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    // Stories manager state
    var adminStories by remember { mutableStateOf<List<AnnouncementStory>>(emptyList()) }
    var isLoadingStories by remember { mutableStateOf(false) }
    var storiesRefreshTrigger by remember { mutableIntStateOf(0) }
    var editingStory by remember { mutableStateOf<Pair<AnnouncementStory, Boolean>?>(null) }

    // Theme editor state
    var selectedThemeId by remember(activeRemoteTheme?.id) {
        mutableStateOf(activeRemoteTheme?.id ?: remoteThemes.firstOrNull()?.id.orEmpty())
    }
    var announcementDraft by remember(selectedThemeId, remoteThemes) {
        mutableStateOf(
            remoteThemes.firstOrNull { it.id == selectedThemeId }?.announcementText
                ?: activeRemoteTheme?.announcementText.orEmpty()
        )
    }

    LaunchedEffect(isAuthorized, selectedTab, storiesRefreshTrigger) {
        if (!isAuthorized || selectedTab != 1) return@LaunchedEffect
        isLoadingStories = true
        val res = onLoadAdminStories()
        isLoadingStories = false
        res.onSuccess { list ->
            adminStories = list
        }.onFailure { err ->
            snackbarHostState.showSnackbar("No se pudieron cargar las historias: ${err.localizedMessage}")
        }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            val recovered = AdminAuthHelper.recoverPendingWebSignIn()
            if (recovered != null) {
                currentUser = recovered
                authCheckTrigger++
            }
        }
    }

    LaunchedEffect(currentUser?.uid, authCheckTrigger) {
        val user = currentUser
        if (user == null) {
            isAuthorized = false
            return@LaunchedEffect
        }
        isCheckingAuth = true
        authError = null
        val res = onCheckAdmin(user)
        isCheckingAuth = false
        res.onSuccess { allowed ->
            isAuthorized = allowed
            if (!allowed) {
                authError = "La cuenta ${user.email ?: user.uid} no está registrada como administradora en /admins."
            }
        }.onFailure { err ->
            isAuthorized = false
            authError = err.localizedMessage ?: "No se pudieron verificar los permisos de administrador."
        }
    }

    if (editingItem != null) {
        SongEditorDialog(
            initial = editingItem!!,
            isSaving = isSaving,
            onDismiss = { if (!isSaving) editingItem = null },
            onDelete = if (editingItem!!.section == "choruses" && !editingItem!!.isNew) {
                {
                    val docId = editingItem!!.docId
                    scope.launch {
                        isSaving = true
                        val res = onDeleteCorito(docId)
                        isSaving = false
                        res.onSuccess {
                            editingItem = null
                            snackbarHostState.showSnackbar("Estribillo eliminado y sincronizado.")
                        }.onFailure { err ->
                            snackbarHostState.showSnackbar("Error al eliminar: ${err.localizedMessage}")
                        }
                    }
                }
            } else null,
            onSave = { updated ->
                scope.launch {
                    isSaving = true
                    val parsedEstrofas = parseEditableLyricsToEstrofas(updated.lyricsText)
                    val res = onSaveSong(
                        updated.docId,
                        updated.section,
                        updated.number,
                        updated.title,
                        updated.category,
                        parsedEstrofas,
                        updated.audioUrl,
                        updated.audioDurationSec,
                        updated.reviewStatus,
                        updated.version,
                        updated.isNew,
                        updated.numberSuffix
                    )
                    isSaving = false
                    res.onSuccess {
                        editingItem = null
                        snackbarHostState.showSnackbar("Guardado en Firebase y sincronizado.")
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar("Error al guardar: ${err.localizedMessage}")
                    }
                }
            }
        )
    }

    if (editingStory != null) {
        val (storyDraft, isNewStory) = editingStory!!
        AnnouncementEditorDialog(
            initial = storyDraft,
            isNew = isNewStory,
            isSaving = isSaving,
            workerUrl = cloudflareWorkerUrl,
            onUploadMedia = onUploadStoryMedia,
            onDismiss = { if (!isSaving) editingStory = null },
            onSave = { updatedStory, recalcExpiry ->
                scope.launch {
                    isSaving = true
                    val res = onSaveStory(updatedStory, isNewStory, recalcExpiry)
                    isSaving = false
                    res.onSuccess {
                        editingStory = null
                        storiesRefreshTrigger++
                        snackbarHostState.showSnackbar(
                            if (isNewStory) "Historia publicada en Firebase."
                            else "Historia actualizada en Firebase."
                        )
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar("Error al publicar historia: ${err.localizedMessage}")
                    }
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.admin_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        currentUser?.email?.let { email ->
                            Text(
                                text = email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (currentUser != null) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    AdminAuthHelper.signOut(context)
                                    currentUser = null
                                    isAuthorized = false
                                    snackbarHostState.showSnackbar("Sesión administrativa cerrada.")
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = stringResource(R.string.admin_sign_out)
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (isAuthorized && selectedTab == 0) {
                FloatingActionButton(
                    onClick = {
                        val nextNum = (coritos.maxOfOrNull { it.numeroBase } ?: 0) + 1
                        val padded = nextNum.toString().padStart(3, '0')
                        editingItem = EditableSongItem(
                            docId = "chorus-$padded",
                            section = "choruses",
                            number = nextNum.toString(),
                            title = "",
                            category = "Alabanza",
                            lyricsText = "",
                            audioUrl = "",
                            audioDurationSec = 0,
                            reviewStatus = "verified",
                            version = 0L,
                            isNew = true
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag("admin_add_corito_fab")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.admin_new_corito)
                    )
                }
            } else if (isAuthorized && selectedTab == 1) {
                FloatingActionButton(
                    onClick = {
                        editingStory = AnnouncementStory(
                            id = "",
                            mediaType = "text",
                            title = "",
                            text = "",
                            backgroundColor = "#172A46",
                            backgroundGradientEnd = "#2D4A73",
                            textColor = "#FFFFFF",
                            fontStyle = "sans",
                            durationHours = 24,
                            slideDurationSec = 7,
                            isActive = true
                        ) to true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag("admin_add_story_fab")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.admin_new_story)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .displayCutoutPadding()
        ) {
            if (isCheckingAuth) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Verificando credenciales de administrador…")
                }
            } else if (!isAuthorized) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AdminPanelSettings,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.admin_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.admin_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (!authError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = authError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(22.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                isSigningIn = true
                                authError = null
                                val res = AdminAuthHelper.signInWithGoogle(context)
                                isSigningIn = false
                                when (res) {
                                    is AdminSignInResult.Success -> {
                                        currentUser = res.user
                                        authCheckTrigger++
                                    }
                                    is AdminSignInResult.Cancelled -> {
                                        authError = buildString {
                                            append("No se completó el acceso con Google.")
                                            if (!res.reason.isNullOrBlank()) {
                                                append(" (${res.reason})")
                                            }
                                            append(" Si elegiste tu cuenta y se cerró sin entrar, registra la huella SHA-1 de tu Android Studio / keystore en Firebase Console.")
                                        }
                                    }
                                    is AdminSignInResult.Error -> {
                                        authError = res.message
                                    }
                                }
                            }
                        },
                        enabled = !isSigningIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("admin_google_sign_in_button")
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Conectando con Google…")
                        } else {
                            Text(stringResource(R.string.admin_sign_in_google))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isSigningIn = true
                                authError = null
                                val res = AdminAuthHelper.signInWithGoogleWeb(context)
                                isSigningIn = false
                                when (res) {
                                    is AdminSignInResult.Success -> {
                                        currentUser = res.user
                                        authCheckTrigger++
                                    }
                                    is AdminSignInResult.Cancelled -> {
                                        authError = "Se canceló el inicio de sesión con Google."
                                    }
                                    is AdminSignInResult.Error -> {
                                        authError = res.message
                                    }
                                }
                            }
                        },
                        enabled = !isSigningIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("admin_google_web_sign_in_button")
                    ) {
                        Text(stringResource(R.string.admin_sign_in_google_web))
                    }
                    if (currentUser != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    AdminAuthHelper.signOut(context)
                                    currentUser = null
                                    authError = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Cambiar de cuenta Google")
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                ) {
                    val isSyncingCatalog = syncState.phase == SyncPhase.CHECKING ||
                        syncState.phase == SyncPhase.INITIAL_SYNCING ||
                        syncState.phase == SyncPhase.UPDATING
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Catálogo local v${syncState.catalogVersion}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (syncState.statusMessage.isNotBlank()) {
                                    Text(
                                        text = syncState.statusMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onFullResync,
                                enabled = !isSyncingCatalog,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_full_resync_button")
                            ) {
                                if (isSyncingCatalog) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isSyncingCatalog) "Sincronizando…" else stringResource(R.string.sync_resync_full),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Cantos", maxLines = 1) },
                            icon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            modifier = Modifier.testTag("admin_tab_songs")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text(stringResource(R.string.admin_tab_stories), maxLines = 1) },
                            icon = { Icon(Icons.Outlined.Campaign, contentDescription = null) },
                            modifier = Modifier.testTag("admin_tab_stories")
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = { Text("Tema", maxLines = 1) },
                            icon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                            modifier = Modifier.testTag("admin_tab_theme")
                        )
                    }

                    if (selectedTab == 0) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_search_input"),
                                placeholder = { Text("Buscar por número o título…") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = sectionFilter == "choruses",
                                    onClick = { sectionFilter = "choruses" },
                                    label = { Text("Estribillos (${coritos.size})") }
                                )
                                FilterChip(
                                    selected = sectionFilter == "hymns",
                                    onClick = { sectionFilter = "hymns" },
                                    label = { Text("Himnos (${cantos.size})") }
                                )
                                FilterChip(
                                    selected = sectionFilter == "refrains",
                                    onClick = { sectionFilter = "refrains" },
                                    label = { Text("Estribillos Oficiales (${estribillos.size})") }
                                )
                            }

                            if (sectionFilter == "choruses") {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Apartado para agregar o editar estribillos de dominio de la iglesia no impresos en el himnario (botón +).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val normalizedQ = HymnSearchEngine.normalizeText(searchQuery)
                            val parsedNumQ = HymnNumberFormatter.parseNumericQuery(searchQuery)
                            val itemsToEdit = remember(sectionFilter, normalizedQ, parsedNumQ, cantos, estribillos, coritos) {
                                when (sectionFilter) {
                                    "hymns" -> cantos.filter { c ->
                                        normalizedQ.isBlank() ||
                                            (parsedNumQ != null && c.numeroBase == parsedNumQ.first &&
                                                (parsedNumQ.second.isNullOrEmpty() || c.numberSuffix.equals(parsedNumQ.second, ignoreCase = true))) ||
                                            c.displayNumber.contains(searchQuery.trim(), ignoreCase = true) ||
                                            HymnSearchEngine.normalizeText(c.titulo).contains(normalizedQ)
                                    }.take(80).map { c ->
                                        EditableSongItem(
                                            docId = c.docId,
                                            section = "hymns",
                                            number = c.numeroBase.toString(),
                                            numberSuffix = c.numberSuffix,
                                            title = c.titulo,
                                            category = c.category,
                                            lyricsText = formatEstrofasForEditor(c.letra_completa),
                                            audioUrl = c.audioUrl,
                                            audioDurationSec = c.audioDurationSec,
                                            reviewStatus = c.reviewStatus,
                                            version = c.version,
                                            isNew = false
                                        )
                                    }

                                    "refrains" -> estribillos.filter { e ->
                                        normalizedQ.isBlank() ||
                                            (parsedNumQ != null && e.numero == parsedNumQ.first &&
                                                (parsedNumQ.second.isNullOrEmpty() || e.numberSuffix.equals(parsedNumQ.second, ignoreCase = true))) ||
                                            e.displayNumber.contains(searchQuery.trim(), ignoreCase = true) ||
                                            HymnSearchEngine.normalizeText(e.titulo).contains(normalizedQ)
                                    }.map { e ->
                                        EditableSongItem(
                                            docId = e.docId.ifBlank {
                                                HymnNumberFormatter.buildDocId("refrains", e.numero, e.numberSuffix)
                                            },
                                            section = "refrains",
                                            number = e.numero.toString(),
                                            numberSuffix = e.numberSuffix,
                                            title = e.titulo,
                                            category = e.subtitulo,
                                            lyricsText = e.letra,
                                            audioUrl = e.audioUrl,
                                            audioDurationSec = e.audioDurationSec,
                                            reviewStatus = e.reviewStatus,
                                            version = e.version,
                                            isNew = false
                                        )
                                    }

                                    else -> coritos.filter { co ->
                                        normalizedQ.isBlank() ||
                                            (parsedNumQ != null && co.numeroBase == parsedNumQ.first &&
                                                (parsedNumQ.second.isNullOrEmpty() || co.numberSuffix.equals(parsedNumQ.second, ignoreCase = true))) ||
                                            co.displayNumber.contains(searchQuery.trim(), ignoreCase = true) ||
                                            HymnSearchEngine.normalizeText(co.titulo).contains(normalizedQ)
                                    }.map { co ->
                                        EditableSongItem(
                                            docId = co.docId,
                                            section = "choruses",
                                            number = if (co.numeroBase > 0) co.numeroBase.toString() else co.numero,
                                            numberSuffix = co.numberSuffix,
                                            title = co.titulo,
                                            category = co.category,
                                            lyricsText = if (co.letra_completa.isNotEmpty()) {
                                                formatEstrofasForEditor(co.letra_completa)
                                            } else {
                                                co.lyricsPlain
                                            },
                                            audioUrl = co.audioUrl,
                                            audioDurationSec = co.audioDurationSec,
                                            reviewStatus = co.reviewStatus,
                                            version = co.version,
                                            isNew = false
                                        )
                                    }
                                }
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .navigationBarsPadding(),
                                contentPadding = PaddingValues(bottom = 84.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(items = itemsToEdit, key = { it.docId }) { item ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { editingItem = item },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                val displayNum = HymnNumberFormatter.formatNumber(item.number, item.numberSuffix)
                                                Text(
                                                    text = "#$displayNum · ${HymnSearchEngine.formatDisplayTitle(item.title)}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${item.docId} · v${item.version}" +
                                                        if (item.audioUrl.isNotBlank()) " · Con audio" else " · Sin audio",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = "Editar",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (selectedTab == 1) {
                        AdminStoriesTab(
                            stories = adminStories,
                            isLoading = isLoadingStories,
                            workerUrl = cloudflareWorkerUrl,
                            onSaveWorkerUrl = { newUrl ->
                                onSaveCloudflareWorkerUrl(newUrl)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (newUrl.startsWith("https://", ignoreCase = true)) {
                                            "URL del Cloudflare Worker guardada."
                                        } else {
                                            "Ingresa una URL válida que empiece con https://"
                                        }
                                    )
                                }
                            },
                            onRefreshStories = { storiesRefreshTrigger++ },
                            onEditStory = { story -> editingStory = story to false },
                            onToggleActive = { story, active ->
                                scope.launch {
                                    val res = onToggleStoryActive(story.id, active)
                                    res.onSuccess {
                                        adminStories = adminStories.map {
                                            if (it.id == story.id) it.copy(isActive = active) else it
                                        }
                                    }.onFailure { err ->
                                        snackbarHostState.showSnackbar("Error al actualizar estado: ${err.localizedMessage}")
                                    }
                                }
                            },
                            onDeleteStory = { story ->
                                scope.launch {
                                    val res = onDeleteStory(story.id)
                                    res.onSuccess {
                                        adminStories = adminStories.filterNot { it.id == story.id }
                                        snackbarHostState.showSnackbar("Historia eliminada.")
                                    }.onFailure { err ->
                                        snackbarHostState.showSnackbar("Error al eliminar: ${err.localizedMessage}")
                                    }
                                }
                            }
                        )
                    } else {
                        // Tab 3: Remote Active Theme Manager
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Selecciona el tema oficial activo (/appConfig/active)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (remoteThemes.isEmpty()) {
                                Text(
                                    text = "No se encontraron temas en /appThemes todavía. Crea uno desde el panel web principal para activarlo aquí.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                remoteThemes.forEach { theme ->
                                    val isSelected = theme.id == selectedThemeId
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                selectedThemeId = theme.id
                                                announcementDraft = theme.announcementText
                                            },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = theme.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                val sub = listOf(theme.occasion, theme.motto)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" · ")
                                                if (sub.isNotBlank()) {
                                                    Text(
                                                        text = sub,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Text(
                                                    text = "ID: ${theme.id} · ${theme.primaryColor} / ${theme.accentColor}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "Seleccionado",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = announcementDraft,
                                    onValueChange = { announcementDraft = it },
                                    label = { Text("Anuncio o mensaje visible en la pantalla principal") },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 2,
                                    maxLines = 4
                                )

                                Button(
                                    onClick = {
                                        if (selectedThemeId.isBlank()) return@Button
                                        scope.launch {
                                            isSaving = true
                                            val res = onSetActiveTheme(selectedThemeId, announcementDraft)
                                            isSaving = false
                                            res.onSuccess {
                                                snackbarHostState.showSnackbar("Tema activo publicado en Firebase.")
                                            }.onFailure { err ->
                                                snackbarHostState.showSnackbar("Error: ${err.localizedMessage}")
                                            }
                                        }
                                    },
                                    enabled = !isSaving && selectedThemeId.isNotBlank(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_publish_theme_button")
                                ) {
                                    Text(if (isSaving) "Publicando…" else "Publicar tema activo")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SongEditorDialog(
    initial: EditableSongItem,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (EditableSongItem) -> Unit
) {
    var docId by remember { mutableStateOf(initial.docId) }
    var number by remember { mutableStateOf(initial.number) }
    var numberSuffix by remember { mutableStateOf(initial.numberSuffix) }
    var title by remember { mutableStateOf(initial.title) }
    var category by remember { mutableStateOf(initial.category) }
    var lyricsText by remember { mutableStateOf(initial.lyricsText) }
    var audioUrl by remember { mutableStateOf(initial.audioUrl) }
    var durationSecStr by remember { mutableStateOf(if (initial.audioDurationSec > 0) initial.audioDurationSec.toString() else "") }
    var reviewStatus by remember { mutableStateOf(initial.reviewStatus) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial.isNew) "Nuevo Estribillo" else "Editar ${initial.docId}",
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
                if (initial.isNew) {
                    OutlinedTextField(
                        value = docId,
                        onValueChange = { docId = it },
                        label = { Text("ID documento (ej. chorus-001)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it },
                        label = { Text("Número") },
                        singleLine = true,
                        modifier = Modifier.weight(0.32f)
                    )
                    OutlinedTextField(
                        value = numberSuffix,
                        onValueChange = { numberSuffix = HymnNumberFormatter.normalizeSuffix(it) },
                        label = { Text("Sufijo") },
                        placeholder = { Text("A, B") },
                        singleLine = true,
                        modifier = Modifier.weight(0.24f)
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Categoría") },
                        singleLine = true,
                        modifier = Modifier.weight(0.44f)
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = audioUrl,
                    onValueChange = { audioUrl = it },
                    label = { Text("URL de audio HTTPS (Cloudflare R2)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = durationSecStr,
                    onValueChange = { durationSecStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Duración en segundos (opcional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lyricsText,
                    onValueChange = { lyricsText = it },
                    label = { Text("Letra (separa estrofas con línea en blanco; usa CORO: para coro)") },
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("verified" to "Verificado", "pending" to "Pendiente", "needs_fix" to "Corregir").forEach { (key, label) ->
                        FilterChip(
                            selected = reviewStatus == key,
                            onClick = { reviewStatus = key },
                            label = { Text(label) }
                        )
                    }
                }
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        enabled = !isSaving,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Eliminar estribillo de Firebase")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            docId = docId.trim(),
                            number = number.trim(),
                            numberSuffix = HymnNumberFormatter.normalizeSuffix(numberSuffix),
                            title = title.trim(),
                            category = category.trim(),
                            lyricsText = lyricsText.trim(),
                            audioUrl = audioUrl.trim(),
                            audioDurationSec = durationSecStr.toIntOrNull() ?: 0,
                            reviewStatus = reviewStatus
                        )
                    )
                },
                enabled = !isSaving && docId.isNotBlank() && title.isNotBlank() && lyricsText.isNotBlank()
            ) {
                Text(if (isSaving) "Guardando…" else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private fun formatEstrofasForEditor(estrofas: List<Estrofa>): String {
    return estrofas.joinToString("\n\n") { st ->
        if (st.es_coro) "CORO:\n${st.texto.trim()}" else st.texto.trim()
    }
}

private fun parseEditableLyricsToEstrofas(raw: String): List<Estrofa> {
    val blocks = raw.split(Regex("\\n\\s*\\n"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    var verseNum = 1
    return blocks.map { block ->
        val isChorus = block.startsWith("CORO:", ignoreCase = true) || block.startsWith("CORO\n", ignoreCase = true)
        val cleanText = if (isChorus) {
            block.replaceFirst(Regex("^CORO:?\\s*", RegexOption.IGNORE_CASE), "").trim()
        } else {
            block
        }
        Estrofa(
            numero_estrofa = if (isChorus) "Coro" else (verseNum++).toString(),
            texto = cleanText,
            es_coro = isChorus
        )
    }
}
