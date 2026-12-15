package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.ui.components.LezonVideoSurface
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonDarkText
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPurple
import com.example.ui.viewmodel.CreateVideoDraft
import com.example.ui.viewmodel.LezonViewModel
import java.io.File
import kotlinx.coroutines.delay

private enum class CreateStage { CAMERA, EDIT, PUBLISH }
private enum class EditPanel { NONE, TEXT, STICKER, FILTERS }

private val stickerOptions = listOf(
    "" to "Sem adesivo",
    "📍 Portel/PA" to "📍 Portel/PA",
    "🌊 Rio Pacajá" to "🌊 Rio Pacajá",
    "⚽ Futebol" to "⚽ Futebol",
    "🛍️ Comércio local" to "🛍️ Comércio local",
    "🎉 Festa" to "🎉 Festa"
)

private val audioOptions = listOf(
    "Áudio original do vídeo",
    "Maré Livre — instrumental livre de direitos",
    "Rio Calmo — instrumental livre de direitos",
    "Festa na Orla — instrumental livre de direitos"
)

@Composable
fun CreateVideoScreen(
    draft: CreateVideoDraft,
    isR2SignerConfigured: Boolean,
    isRouteActive: Boolean,
    viewModel: LezonViewModel,
    onPublished: (String) -> Unit,
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {}
) {
    var stage by remember { mutableStateOf(CreateStage.CAMERA) }
    var showAudioSheet by remember { mutableStateOf(false) }

    // Depois de publicar, o rascunho é limpo: a próxima abertura volta para a câmera.
    LaunchedEffect(draft.previewUri, draft.isProcessingPick) {
        if (draft.previewUri.isBlank() && !draft.isProcessingPick) {
            stage = CreateStage.CAMERA
        }
    }

    BackHandler(enabled = isRouteActive) {
        when (stage) {
            CreateStage.CAMERA -> onClose()
            CreateStage.EDIT -> stage = CreateStage.CAMERA
            CreateStage.PUBLISH -> stage = CreateStage.EDIT
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when (stage) {
            CreateStage.CAMERA -> CameraStage(
                draft = draft,
                viewModel = viewModel,
                onClose = onClose,
                onOpenAudio = { showAudioSheet = true },
                onVideoReady = { stage = CreateStage.EDIT }
            )
            CreateStage.EDIT -> EditStage(
                draft = draft,
                isRouteActive = isRouteActive,
                viewModel = viewModel,
                onBack = { stage = CreateStage.CAMERA },
                onNext = { stage = CreateStage.PUBLISH }
            )
            CreateStage.PUBLISH -> PublishStage(
                draft = draft,
                isR2SignerConfigured = isR2SignerConfigured,
                viewModel = viewModel,
                onBack = { stage = CreateStage.EDIT },
                onOpenAudio = { showAudioSheet = true },
                onPublished = onPublished
            )
        }
    }

    if (showAudioSheet) {
        AudioSheet(
            selected = draft.audio,
            onSelect = {
                viewModel.updateDraftAudio(it)
                showAudioSheet = false
            },
            onDismiss = { showAudioSheet = false }
        )
    }
}

// ---------------------------------------------------------------------------
// Etapa 1: câmera em tela cheia, estilo TikTok com identidade LEZON
// ---------------------------------------------------------------------------

@Composable
private fun CameraStage(
    draft: CreateVideoDraft,
    viewModel: LezonViewModel,
    onClose: () -> Unit,
    onOpenAudio: () -> Unit,
    onVideoReady: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPermission = result[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        hasAudioPermission = result[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasCameraPermission) {
            viewModel.showToast("Sem a câmera não dá para gravar, mas você pode escolher um vídeo da galeria.")
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onVideoPickedFromGallery(uri)
            onVideoReady()
        }
    }
    fun openGallery() {
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }

    var useFrontCamera by remember { mutableStateOf(false) }
    var flashOn by remember { mutableStateOf(false) }
    var durationLimitSeconds by remember { mutableIntStateOf(15) }
    var timerSeconds by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(0) }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableFloatStateOf(0f) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var boundForFrontCamera by remember { mutableStateOf<Boolean?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }

    fun stopRecording() {
        activeRecording?.stop()
    }

    fun startRecording() {
        val capture = videoCapture ?: run {
            viewModel.showToast("A câmera ainda está abrindo. Tenta de novo em um instante.")
            return
        }
        val videosDir = File(context.filesDir, "videos").apply { mkdirs() }
        val file = File(videosDir, "gravado_${System.currentTimeMillis()}.mp4")
        recordingFile = file
        val pending = capture.output.prepareRecording(
            context,
            FileOutputOptions.Builder(file).build()
        )
        if (hasAudioPermission) {
            pending.withAudioEnabled()
        }
        elapsedSeconds = 0f
        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> isRecording = true
                is VideoRecordEvent.Finalize -> {
                    isRecording = false
                    activeRecording = null
                    if (event.hasError()) {
                        viewModel.showToast("Não consegui gravar. Tenta de novo ou escolhe da galeria.")
                    } else {
                        viewModel.onVideoRecorded(file.absolutePath)
                        onVideoReady()
                    }
                }
            }
        }
    }

    // Contagem do temporizador antes de gravar.
    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000)
            countdown -= 1
            if (countdown == 0) startRecording()
        }
    }

    // Relógio da gravação + parada automática no limite escolhido.
    LaunchedEffect(isRecording) {
        if (isRecording) {
            while (isRecording) {
                delay(100)
                elapsedSeconds += 0.1f
                if (elapsedSeconds >= durationLimitSeconds) {
                    stopRecording()
                    break
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeRecording?.stop() }
            runCatching { cameraProvider?.unbindAll() }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    }
                },
                update = { previewView ->
                    // Só (re)liga a câmera quando ela abre ou vira de lado.
                    // Recomposições (flash, timer, relógio) não podem religar,
                    // senão a gravação em andamento é interrompida.
                    if (boundForFrontCamera == useFrontCamera) return@AndroidView
                    boundForFrontCamera = useFrontCamera
                    val providerFuture = ProcessCameraProvider.getInstance(context)
                    providerFuture.addListener({
                        val provider = providerFuture.get()
                        cameraProvider = provider
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val recorder = Recorder.Builder()
                            .setQualitySelector(
                                QualitySelector.fromOrderedList(
                                    listOf(Quality.HD, Quality.SD, Quality.LOWEST)
                                )
                            )
                            .build()
                        val capture = VideoCapture.withOutput(recorder)
                        val selector = if (useFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                        runCatching {
                            provider.unbindAll()
                            camera = provider.bindToLifecycle(
                                lifecycleOwner, selector, preview, capture
                            )
                            videoCapture = capture
                            if (!useFrontCamera && flashOn) {
                                camera?.cameraControl?.enableTorch(true)
                            }
                        }.onFailure {
                            viewModel.showToast("Não consegui abrir a câmera deste aparelho.")
                        }
                    }, ContextCompat.getMainExecutor(context))
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1B0B38), LezonBg)
                        )
                    )
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(LezonLime),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = LezonDarkText,
                        modifier = Modifier.size(38.dp)
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "Grave seu vídeo na LEZON",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Para gravar, a LEZON precisa da sua câmera e do microfone. " +
                        "É só para gravar o vídeo que você postar, nada mais.",
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.CAMERA,
                                Manifest.permission.RECORD_AUDIO
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LezonLime,
                        contentColor = LezonDarkText
                    ),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("camera_permission_button")
                ) {
                    Text("Permitir câmera e microfone", fontWeight = FontWeight.Black)
                }
                Spacer(modifier = Modifier.height(10.dp))
                TextButton(onClick = { openGallery() }) {
                    Text(
                        "Prefiro escolher um vídeo da galeria",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Topo: fechar + adicionar som
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(
                icon = Icons.Rounded.Close,
                description = "Fechar",
                onClick = {
                    if (isRecording) stopRecording() else onClose()
                },
                testTag = "camera_close_button"
            )
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .clickable { onOpenAudio() }
                    .testTag("camera_add_sound_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (draft.audio == audioOptions.first()) {
                            "Adicionar som"
                        } else {
                            draft.audio.substringBefore(" —")
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.size(44.dp))
        }

        // Coluna de ferramentas da direita
        if (hasCameraPermission) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CameraToolButton(
                    icon = Icons.Rounded.FlipCameraAndroid,
                    label = "Virar",
                    onClick = {
                        if (!isRecording) {
                            useFrontCamera = !useFrontCamera
                            if (useFrontCamera) flashOn = false
                        }
                    },
                    testTag = "camera_flip_button"
                )
                CameraToolButton(
                    icon = if (flashOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                    label = "Flash",
                    highlighted = flashOn,
                    onClick = {
                        if (useFrontCamera) {
                            viewModel.showToast("O flash funciona na câmera de trás.")
                        } else {
                            flashOn = !flashOn
                            camera?.cameraControl?.enableTorch(flashOn)
                        }
                    },
                    testTag = "camera_flash_button"
                )
                CameraToolButton(
                    icon = Icons.Rounded.Timer,
                    label = if (timerSeconds == 0) "Timer" else "${timerSeconds}s",
                    highlighted = timerSeconds > 0,
                    onClick = {
                        if (!isRecording) {
                            timerSeconds = when (timerSeconds) {
                                0 -> 3
                                3 -> 10
                                else -> 0
                            }
                        }
                    },
                    testTag = "camera_timer_button"
                )
            }
        }

        // Contagem regressiva do temporizador
        if (countdown > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = countdown.toString(),
                    color = Color.White,
                    fontSize = 110.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        // Base: duração, gravar e galeria
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isRecording) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF3B30))
                        )
                        Text(
                            text = formatElapsed(elapsedSeconds),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            } else if (hasCameraPermission) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 60).forEach { seconds ->
                        val selected = durationLimitSeconds == seconds
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) Color.White else Color.Black.copy(alpha = 0.45f),
                            modifier = Modifier
                                .clickable { durationLimitSeconds = seconds }
                                .testTag("camera_duration_${seconds}s")
                        ) {
                            Text(
                                text = "${seconds}s",
                                color = if (selected) LezonDarkText else Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 30.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Exemplo (atalho de teste, discreto)
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    TextButton(
                        onClick = {
                            viewModel.useSampleVideo()
                            onVideoReady()
                        },
                        modifier = Modifier.testTag("use_sample_video_button")
                    ) {
                        Text("Exemplo", color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp)
                    }
                }

                // Botão grande de gravar com anel de progresso
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = {
                            if (isRecording) {
                                (elapsedSeconds / durationLimitSeconds).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                        },
                        color = LezonLime,
                        trackColor = Color.White.copy(alpha = 0.35f),
                        strokeWidth = 5.dp,
                        modifier = Modifier.size(92.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .border(4.dp, Color.White, CircleShape)
                            .clickable(enabled = hasCameraPermission && countdown == 0) {
                                if (isRecording) {
                                    stopRecording()
                                } else if (timerSeconds > 0) {
                                    countdown = timerSeconds
                                } else {
                                    startRecording()
                                }
                            }
                            .testTag("camera_record_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isRecording) 30.dp else 58.dp)
                                .clip(
                                    if (isRecording) RoundedCornerShape(8.dp) else CircleShape
                                )
                                .then(
                                    if (isRecording) {
                                        Modifier.background(Color(0xFFFF3B30))
                                    } else {
                                        Modifier.background(
                                            Brush.horizontalGradient(
                                                listOf(LezonLime, LezonPurple)
                                            )
                                        )
                                    }
                                )
                        )
                    }
                }

                // Galeria
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        GalleryThumbButton(onClick = { openGallery() })
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Galeria", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (draft.isProcessingPick) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = LezonLime)
            }
        }
    }
}

@Composable
private fun GalleryThumbButton(onClick: () -> Unit) {
    val context = LocalContext.current
    val latestVideoUri = remember {
        val canRead = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_VIDEO
        ) == PackageManager.PERMISSION_GRANTED
        if (!canRead) {
            null
        } else {
            runCatching {
                context.contentResolver.query(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Video.Media._ID),
                    null,
                    null,
                    "${MediaStore.Video.Media.DATE_ADDED} DESC"
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        Uri.withAppendedPath(
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                            cursor.getLong(0).toString()
                        )
                    } else {
                        null
                    }
                }
            }.getOrNull()
        }
    }
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(2.dp, Color.White, RoundedCornerShape(12.dp))
            .background(LezonPanel2)
            .clickable { onClick() }
            .testTag("camera_gallery_button"),
        contentAlignment = Alignment.Center
    ) {
        if (latestVideoUri != null) {
            AsyncImage(
                model = latestVideoUri,
                contentDescription = "Escolher vídeo da galeria",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                Icons.Rounded.PhotoLibrary,
                contentDescription = "Escolher vídeo da galeria",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Etapa 2: edição simples sobre a prévia em tela cheia
// ---------------------------------------------------------------------------

@Composable
private fun EditStage(
    draft: CreateVideoDraft,
    isRouteActive: Boolean,
    viewModel: LezonViewModel,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    var panel by remember { mutableStateOf(EditPanel.NONE) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (draft.previewUri.isNotBlank()) {
            LezonVideoSurface(
                videoUri = draft.previewUri,
                isActive = isRouteActive,
                saturate = draft.filterSaturate,
                brightness = draft.filterBrightness,
                contrast = draft.filterContrast,
                startMuted = false,
                onTapPlayToggle = {},
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LezonBg),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = LezonLime)
            }
        }

        if (draft.overlayText.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 110.dp, start = 24.dp, end = 24.dp)
                    .rotate(-2f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.58f))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = draft.overlayText,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        if (draft.sticker.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 170.dp, start = 16.dp)
                    .rotate(-4f)
                    .clip(RoundedCornerShape(999.dp))
                    .background(LezonLime)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = draft.sticker,
                    color = LezonDarkText,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp
                )
            }
        }

        // Topo
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(
                icon = Icons.Rounded.ArrowBack,
                description = "Voltar",
                onClick = onBack,
                testTag = "edit_back_button"
            )
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = draft.audio.substringBefore(" —"),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.size(44.dp))
        }

        // Ferramentas da direita
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CameraToolButton(
                icon = Icons.Rounded.TextFields,
                label = "Texto",
                highlighted = panel == EditPanel.TEXT,
                onClick = { panel = if (panel == EditPanel.TEXT) EditPanel.NONE else EditPanel.TEXT },
                testTag = "edit_text_button"
            )
            CameraToolButton(
                icon = Icons.Rounded.EmojiEmotions,
                label = "Adesivo",
                highlighted = panel == EditPanel.STICKER,
                onClick = {
                    panel = if (panel == EditPanel.STICKER) EditPanel.NONE else EditPanel.STICKER
                },
                testTag = "edit_sticker_button"
            )
            CameraToolButton(
                icon = Icons.Rounded.Tune,
                label = "Filtros",
                highlighted = panel == EditPanel.FILTERS,
                onClick = {
                    panel = if (panel == EditPanel.FILTERS) EditPanel.NONE else EditPanel.FILTERS
                },
                testTag = "edit_filters_button"
            )
        }

        // Base: painel da ferramenta + avançar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (panel) {
                EditPanel.TEXT -> EditPanelCard {
                    OutlinedTextField(
                        value = draft.overlayText,
                        onValueChange = viewModel::updateDraftOverlayText,
                        label = { Text("Texto sobre o vídeo") },
                        placeholder = { Text("Ex.: Pôr do sol no Pacajá", color = LezonMuted) },
                        singleLine = true,
                        colors = lezonFieldColors(),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_overlay_input")
                    )
                }
                EditPanel.STICKER -> EditPanelCard {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        stickerOptions.take(3).forEach { (value, label) ->
                            StickerChip(
                                label = label,
                                selected = draft.sticker == value,
                                onClick = { viewModel.updateDraftSticker(value) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        stickerOptions.drop(3).forEach { (value, label) ->
                            StickerChip(
                                label = label,
                                selected = draft.sticker == value,
                                onClick = { viewModel.updateDraftSticker(value) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                EditPanel.FILTERS -> EditPanelCard {
                    FilterSliderRow(
                        label = "Cor",
                        value = draft.filterSaturate,
                        range = 0f..200f,
                        onValueChange = { viewModel.updateDraftFilters(saturate = it) }
                    )
                    FilterSliderRow(
                        label = "Brilho",
                        value = draft.filterBrightness,
                        range = 50f..150f,
                        onValueChange = { viewModel.updateDraftFilters(brightness = it) }
                    )
                    FilterSliderRow(
                        label = "Contraste",
                        value = draft.filterContrast,
                        range = 50f..150f,
                        onValueChange = { viewModel.updateDraftFilters(contrast = it) }
                    )
                    TextButton(onClick = viewModel::resetDraftFilters) {
                        Text("Voltar ao normal", color = LezonLime, fontWeight = FontWeight.Bold)
                    }
                }
                EditPanel.NONE -> Unit
            }

            Button(
                onClick = onNext,
                enabled = draft.previewUri.isNotBlank() && !draft.isProcessingPick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LezonLime,
                    contentColor = LezonDarkText,
                    disabledContainerColor = LezonPanel2,
                    disabledContentColor = LezonMuted
                ),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.End)
                    .height(52.dp)
                    .width(170.dp)
                    .testTag("edit_next_button")
            ) {
                Text("Avançar", fontWeight = FontWeight.Black, fontSize = 16.sp)
            }
        }

        if (draft.isProcessingPick) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = LezonLime)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Etapa 3: publicar, estilo TikTok com identidade LEZON
// ---------------------------------------------------------------------------

@Composable
private fun PublishStage(
    draft: CreateVideoDraft,
    isR2SignerConfigured: Boolean,
    viewModel: LezonViewModel,
    onBack: () -> Unit,
    onOpenAudio: () -> Unit,
    onPublished: (String) -> Unit
) {
    var addLocation by remember { mutableStateOf(true) }
    // Trava só o toque repetido nesta tela. A publicação roda em segundo
    // plano (janelinha global no MainActivity); aqui não há tela de espera.
    var publishRequested by remember { mutableStateOf(false) }
    LaunchedEffect(draft.previewUri) {
        if (draft.previewUri.isBlank()) publishRequested = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LezonBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(
                icon = Icons.Rounded.ArrowBack,
                description = "Voltar",
                onClick = onBack,
                background = Color.Transparent,
                testTag = "publish_back_button"
            )
            Text(
                text = "Publicar",
                color = Color.White,
                fontWeight = FontWeight.Black,
                style = MaterialTheme.typography.titleLarge
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Capa do vídeo
                Box(
                    modifier = Modifier
                        .width(104.dp)
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF3B1470), Color(0xFF11111B))
                            )
                        )
                        .border(1.dp, LezonLine, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (draft.posterUri.isNotBlank()) {
                        AsyncImage(
                            model = draft.posterUri,
                            contentDescription = "Capa do vídeo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "Capa",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = draft.caption,
                        onValueChange = viewModel::updateDraftCaption,
                        label = { Text("Legenda") },
                        placeholder = {
                            Text("Conta pra Portel o que está acontecendo...", color = LezonMuted)
                        },
                        minLines = 3,
                        maxLines = 4,
                        colors = lezonFieldColors(),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_caption_input")
                    )
                    Text(
                        text = draft.fileHint,
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            OutlinedTextField(
                value = draft.hashtags,
                onValueChange = viewModel::updateDraftHashtags,
                label = { Text("Hashtags") },
                placeholder = { Text("#Portel #Pará #Marajó", color = LezonMuted) },
                singleLine = true,
                colors = lezonFieldColors(),
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_hashtags_input")
            )

            // Localização sugerida
            PublishRow(
                icon = Icons.Rounded.LocationOn,
                title = "Localização",
                testTag = "publish_location_row"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StickerChip(
                        label = "📍 Portel/PA",
                        selected = addLocation,
                        onClick = { addLocation = !addLocation }
                    )
                    StickerChip(
                        label = "Sem localização",
                        selected = !addLocation,
                        onClick = { addLocation = false }
                    )
                }
            }

            // Quem pode ver
            PublishRow(
                icon = Icons.Rounded.Public,
                title = "Quem pode ver",
                testTag = "publish_visibility_row"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VisibilityChip(
                        icon = Icons.Rounded.Public,
                        label = "Todo mundo",
                        selected = draft.visibility == "public",
                        onClick = { viewModel.updateDraftVisibility("public") },
                        modifier = Modifier.weight(1f)
                    )
                    VisibilityChip(
                        icon = Icons.Rounded.People,
                        label = "Seguidores",
                        selected = draft.visibility == "followers",
                        onClick = { viewModel.updateDraftVisibility("followers") },
                        modifier = Modifier.weight(1f)
                    )
                    VisibilityChip(
                        icon = Icons.Rounded.Lock,
                        label = "Só eu",
                        selected = draft.visibility == "private",
                        onClick = { viewModel.updateDraftVisibility("private") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Som
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LezonPanel,
                border = androidx.compose.foundation.BorderStroke(1.dp, LezonLine),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAudio() }
                    .testTag("publish_audio_row")
            ) {
                Row(
                    modifier = Modifier.padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = LezonLime,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = draft.audio,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "A LEZON usa áudio original ou livre de direitos.",
                            color = LezonMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text("Trocar", color = LezonLime, fontWeight = FontWeight.Bold)
                }
            }

            if (draft.localFilePath.isNotBlank() && !isR2SignerConfigured) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LezonPanel,
                    border = androidx.compose.foundation.BorderStroke(1.dp, LezonLine),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Cloudflare R2 (URL assinada)",
                            color = LezonLime,
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Cole a URL assinada (PUT) gerada pelo seu servidor ou configure R2_SIGN_ENDPOINT nos Segredos.",
                            color = LezonMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = draft.r2SignedPutUrl,
                            onValueChange = viewModel::updateDraftR2SignedPutUrl,
                            label = { Text("URL assinada do R2 (PUT)") },
                            singleLine = true,
                            colors = lezonFieldColors(),
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("r2_signed_url_input")
                        )
                        OutlinedTextField(
                            value = draft.r2PublicUrl,
                            onValueChange = viewModel::updateDraftR2PublicUrl,
                            label = { Text("URL pública do vídeo (opcional)") },
                            singleLine = true,
                            colors = lezonFieldColors(),
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("r2_public_url_input")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }

        // Botão grande de publicar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Button(
                onClick = {
                    if (publishRequested) return@Button
                    publishRequested = true
                    if (addLocation && !draft.caption.contains("Portel/PA")) {
                        val base = draft.caption.trim()
                        viewModel.updateDraftCaption(
                            if (base.isBlank()) {
                                "Novo vídeo na LEZON 📍 Portel/PA"
                            } else {
                                "$base 📍 Portel/PA"
                            }
                        )
                    }
                    // Contrato: o ViewModel aceita o rascunho, publica em
                    // segundo plano e chama onPublished("") na hora (ou com
                    // o id se já concluiu). Os dois casos saem desta tela
                    // para o feed/perfil; sem toast duplicado aqui. Se a
                    // publicação for recusada, o voltar continua livre.
                    viewModel.publishDraft { publishedId ->
                        onPublished(publishedId)
                    }
                },
                enabled = !publishRequested && !draft.isProcessingPick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = LezonDarkText,
                    disabledContainerColor = LezonPanel2,
                    disabledContentColor = LezonMuted
                ),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(
                        brush = Brush.horizontalGradient(listOf(LezonLime, LezonPurple)),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .testTag("publish_video_button")
            ) {
                Text("Publicar", fontWeight = FontWeight.Black, fontSize = 17.sp)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Peças compartilhadas
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AudioSheet(
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
        containerColor = LezonPanel
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Adicionar som",
                color = Color.White,
                fontWeight = FontWeight.Black,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Só áudio original ou livre de direitos, para seu vídeo não ser removido.",
                color = LezonMuted,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(8.dp))
            audioOptions.forEach { option ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (option == selected) LezonPanel2 else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(option) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = LezonLime,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = option,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (option == selected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Selecionado",
                                tint = LezonLime,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun CircleIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    background: Color = Color.Black.copy(alpha = 0.45f),
    testTag: String = ""
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(background)
            .clickable { onClick() }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun CameraToolButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
    testTag: String = ""
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable { onClick() }
            .testTag(testTag)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(
                    if (highlighted) LezonLime else Color.Black.copy(alpha = 0.45f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (highlighted) LezonDarkText else Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EditPanelCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Black.copy(alpha = 0.72f),
        border = androidx.compose.foundation.BorderStroke(1.dp, LezonLine),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun StickerChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) LezonLime else LezonPanel2,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) LezonLime else LezonLine
        ),
        modifier = modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (selected) LezonDarkText else Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun VisibilityChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) LezonLime else LezonPanel,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) LezonLime else LezonLine
        ),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 11.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) LezonDarkText else Color.White,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                color = if (selected) LezonDarkText else Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PublishRow(
    icon: ImageVector,
    title: String,
    testTag: String,
    content: @Composable () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = LezonLime, modifier = Modifier.size(20.dp))
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Black,
                style = MaterialTheme.typography.titleSmall
            )
        }
        content()
    }
}

@Composable
private fun lezonFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LezonLime,
    unfocusedBorderColor = LezonLine,
    focusedContainerColor = LezonPanel,
    unfocusedContainerColor = LezonPanel,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedLabelColor = LezonLime,
    unfocusedLabelColor = LezonMuted,
    cursorColor = LezonLime
)

@Composable
private fun FilterSliderRow(
    label: String,
    value: Int,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Int) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = Color.White, style = MaterialTheme.typography.titleSmall)
            Text("$value%", color = LezonMuted, style = MaterialTheme.typography.bodySmall)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = LezonLime,
                activeTrackColor = LezonLime,
                inactiveTrackColor = LezonPanel2
            )
        )
    }
}

private fun formatElapsed(seconds: Float): String {
    val total = seconds.toInt()
    val minutes = total / 60
    val rest = total % 60
    return "%d:%02d".format(minutes, rest)
}

/** Campo de seleção reutilizado também pela tela de perfil. */
@Composable
fun LezonDropdownField(
    label: String,
    selectedLabel: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = LezonPanel,
                border = androidx.compose.foundation.BorderStroke(1.dp, LezonLine),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedLabel,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = null,
                        tint = LezonMuted
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(LezonPanel2)
            ) {
                options.forEach { (value, display) ->
                    DropdownMenuItem(
                        text = { Text(display, color = Color.White) },
                        onClick = {
                            onSelect(value)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
