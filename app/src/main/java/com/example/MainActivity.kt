package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.TranscriptEntity
import com.example.domain.ExportFormat
import com.example.ui.AvaViewModel
import com.example.ui.components.BottomNavTab
import com.example.ui.components.TranscriptCardActions
import com.example.ui.components.WalkmanBackdrop
import com.example.ui.components.WalkmanBottomNavBar
import com.example.ui.screens.GlossaryScreen
import com.example.ui.screens.HistoryArchiveScreen
import com.example.ui.screens.ListenHomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SupportTicketScreen
import com.example.ui.screens.TranscriptDetailScreen
import com.example.ui.theme.AvaTheme
import kotlinx.coroutines.flow.collectLatest

private object Routes {
    const val LISTEN = "listen"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val GLOSSARY = "glossary"
    const val TICKETS = "tickets"
    const val DETAIL = "detail/{id}"

    fun detail(id: Long) = "detail/$id"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val sharedAudioUri: Uri? = if (intent?.action == Intent.ACTION_SEND &&
            intent.type?.startsWith("audio/") == true
        ) {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        } else null

        setContent {
            AvaTheme {
                AvaApp(initialSharedUri = sharedAudioUri)
            }
        }
    }
}

@Composable
private fun AvaApp(
    initialSharedUri: Uri?,
    viewModel: AvaViewModel = viewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val transcripts by viewModel.transcripts.collectAsStateWithLifecycle()
    val glossaryTerms by viewModel.glossaryTerms.collectAsStateWithLifecycle()
    val tickets by viewModel.tickets.collectAsStateWithLifecycle()
    val recordingState by viewModel.recordingState.collectAsStateWithLifecycle()
    val isSubmittingTicket by viewModel.isSubmittingTicket.collectAsStateWithLifecycle()

    // Pending export state for Storage Access Framework CreateDocument
    var pendingExport by remember { mutableStateOf<Pair<TranscriptEntity, ExportFormat>?>(null) }

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val task = pendingExport
        pendingExport = null
        if (uri != null && task != null) {
            viewModel.exportToUri(task.first, task.second, uri)
        }
    }

    val openMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            viewModel.importMediaFile(uri)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.toggleRecording()
        } else {
            viewModel.emitMessage("برای ضبط صدا، لطفاً مجوز میکروفون را تایید کنید.")
        }
    }

    LaunchedEffect(initialSharedUri) {
        if (initialSharedUri != null) {
            viewModel.importMediaFile(initialSharedUri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.openTranscriptEvent.collectLatest { id ->
            navController.navigate(Routes.detail(id))
        }
    }

    fun copyTranscript(item: TranscriptEntity) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = item.processedText.ifBlank { item.rawText }
        clipboard.setPrimaryClip(ClipData.newPlainText(item.title, text))
        viewModel.emitMessage("متن در کلیپ‌بورد کپی شد.")
    }

    fun shareTranscriptText(item: TranscriptEntity) {
        val text = item.processedText.ifBlank { item.rawText }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, item.title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری متن"))
    }

    fun startExport(item: TranscriptEntity, format: ExportFormat) {
        pendingExport = item to format
        createDocLauncher.launch(viewModel.exporter.suggestFileName(item, format))
    }

    val cardActions = remember {
        TranscriptCardActions(
            onOpen = { item -> navController.navigate(Routes.detail(item.id)) },
            onCopy = { item -> copyTranscript(item) },
            onShareText = { item -> shareTranscriptText(item) },
            onExport = { item, format -> startExport(item, format) },
            onDelete = { item -> viewModel.deleteTranscript(item.id) }
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.LISTEN
    val showBottomBar = currentRoute in setOf(Routes.LISTEN, Routes.HISTORY, Routes.SETTINGS)

    WalkmanBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.LISTEN,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(Routes.LISTEN) {
                        ListenHomeScreen(
                            prefs = prefs,
                            recordingState = recordingState,
                            transcripts = transcripts,
                            onMicClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm || recordingState.isListening) {
                                    viewModel.toggleRecording()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            onImportFileClick = {
                                openMediaLauncher.launch(
                                    arrayOf(
                                        "audio/*",
                                        "video/*",
                                        "application/ogg"
                                    )
                                )
                            },
                            onSelectLanguage = viewModel::setLanguage,
                            onOpenSettings = {
                                navController.navigate(Routes.SETTINGS) {
                                    popUpTo(Routes.LISTEN) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenArchive = {
                                navController.navigate(Routes.HISTORY) {
                                    popUpTo(Routes.LISTEN) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onCreateManualNote = viewModel::saveManualTextTranscript,
                            cardActions = cardActions
                        )
                    }

                    composable(Routes.HISTORY) {
                        HistoryArchiveScreen(
                            items = transcripts,
                            layoutMode = prefs.layoutMode,
                            onLayoutChange = viewModel::setLayoutMode,
                            cardActions = cardActions
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            prefs = prefs,
                            glossaryCount = glossaryTerms.size,
                            ticketCount = tickets.size,
                            isModelInstalled = viewModel::isModelInstalled,
                            onSelectLanguage = viewModel::setLanguage,
                            onLayoutChange = viewModel::setLayoutMode,
                            onSpellToggle = viewModel::setSpellCorrection,
                            onPunctuationToggle = viewModel::setPunctuation,
                            onWordsToDigitsToggle = viewModel::setWordsToDigits,
                            onOpenGlossary = { navController.navigate(Routes.GLOSSARY) },
                            onOpenTickets = { navController.navigate(Routes.TICKETS) },
                            onPurchaseClick = viewModel::launchCafeBazaarPurchase
                        )
                    }

                    composable(Routes.GLOSSARY) {
                        GlossaryScreen(
                            terms = glossaryTerms,
                            onBack = { navController.popBackStack() },
                            onAddTerm = viewModel::addGlossaryTerm,
                            onDeleteTerm = viewModel::deleteGlossaryTerm
                        )
                    }

                    composable(Routes.TICKETS) {
                        SupportTicketScreen(
                            tickets = tickets,
                            webhookUrl = prefs.ticketWebhookUrl,
                            isSubmitting = isSubmittingTicket,
                            onBack = { navController.popBackStack() },
                            onSaveWebhook = viewModel::setTicketWebhookUrl,
                            onSubmitTicket = viewModel::submitTicket,
                            onRetryTicket = viewModel::retryTicket,
                            onDeleteTicket = viewModel::deleteTicket
                        )
                    }

                    composable(
                        route = Routes.DETAIL,
                        arguments = listOf(navArgument("id") { type = NavType.LongType })
                    ) { entry ->
                        val id = entry.arguments?.getLong("id") ?: return@composable
                        val item by viewModel.observeTranscript(id)
                            .collectAsStateWithLifecycle(initialValue = null)
                        val current = item
                        if (current != null) {
                            TranscriptDetailScreen(
                                transcript = current,
                                onBack = { navController.popBackStack() },
                                onCopy = { copyTranscript(current) },
                                onShare = { shareTranscriptText(current) },
                                onExport = { format -> startExport(current, format) },
                                onReapplyRules = { viewModel.reapplyPostProcessing(current) },
                                onSaveEdit = { title, body, reapply ->
                                    viewModel.updateTranscriptText(current, title, body, reapply)
                                },
                                onDelete = {
                                    viewModel.deleteTranscript(current.id)
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }

                if (showBottomBar) {
                    WalkmanBottomNavBar(
                        currentRoute = currentRoute,
                        onSelect = { tab: BottomNavTab ->
                            navController.navigate(tab.route) {
                                popUpTo(Routes.LISTEN) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}
