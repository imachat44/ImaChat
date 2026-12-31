package com.example.features.profile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TabletMac
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.firebase.FirestoreProvider
import com.example.ui.components.ImeAwareBackHandler
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkedDevicesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    ImeAwareBackHandler { onBack() }

    val context = LocalContext.current
    val db = remember(context) { FirestoreProvider.get(context) }
    val auth = remember { Firebase.auth }
    val repo = remember(db, auth) { LinkedDevicesRepository(db, auth) }
    val uid = auth.currentUser?.uid.orEmpty()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var linkedDevices by remember { mutableStateOf<List<LinkedDeviceRecord>>(emptyList()) }
    var isLoadingDevices by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }

    var showScanner by remember { mutableStateOf(false) }
    var showManualCodeDialog by remember { mutableStateOf(false) }
    var manualCodeInput by remember { mutableStateOf("") }
    var manualCodeError by remember { mutableStateOf<String?>(null) }

    var pendingApprovalSession by remember { mutableStateOf<Pair<WebLinkSessionRecord, String>?>(null) }
    var devicePendingRevoke by remember { mutableStateOf<LinkedDeviceRecord?>(null) }
    var showRevokeAllConfirm by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showScanner = true
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("QR taramak için kamera izni gerekli. Dilerseniz kodu elle girebilirsiniz.")
            }
        }
    }

    LaunchedEffect(uid, repo) {
        if (uid.isBlank()) {
            isLoadingDevices = false
            return@LaunchedEffect
        }
        isLoadingDevices = true
        try {
            repo.observeLinkedDevices(uid).collect { list ->
                linkedDevices = list
                isLoadingDevices = false
            }
        } catch (_: Exception) {
            isLoadingDevices = false
        }
    }

    fun handleLinkPayload(raw: String, sourceMethod: String) {
        if (isBusy) return
        val parsed = WebLinkPayloadParser.parse(raw)
        if (parsed == null) {
            if (showManualCodeDialog) {
                manualCodeError = "Lütfen 8 karakterli geçerli bir bağlantı kodu girin."
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar("Geçersiz İmaChat Web QR kodu.")
                }
            }
            return
        }
        isBusy = true
        manualCodeError = null
        scope.launch {
            val result = repo.findPendingSession(parsed)
            isBusy = false
            result.onSuccess { session ->
                showManualCodeDialog = false
                manualCodeInput = ""
                pendingApprovalSession = session to sourceMethod
            }.onFailure { err ->
                val message = err.localizedMessage ?: "Bağlantı oturumu doğrulanamadı."
                if (showManualCodeDialog) {
                    manualCodeError = message
                } else {
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    val openScannerWithPermission = {
        val hasCamera = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCamera) {
            showScanner = true
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val deviceDisplayName = remember {
        val manufacturer = Build.MANUFACTURER.orEmpty()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        val model = Build.MODEL.orEmpty().trim()
        when {
            model.startsWith(manufacturer, ignoreCase = true) && model.isNotBlank() -> model
            manufacturer.isNotBlank() && model.isNotBlank() -> "$manufacturer $model"
            model.isNotBlank() -> model
            manufacturer.isNotBlank() -> manufacturer
            else -> "Android Cihazı"
        }
    }
    val androidVersionLabel = remember { "Android ${Build.VERSION.RELEASE}" }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("devices_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri"
                        )
                    }
                },
                title = {
                    Text(
                        text = "Bağlı Cihazlar",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero card: Real QR & Pairing Code actions
                item(key = "web_qr_hero") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("devices_web_hero_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            PrimaryBlue.copy(alpha = 0.08f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(PrimaryBlue.copy(alpha = 0.12f))
                                        .border(1.dp, PrimaryBlue.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LaptopMac,
                                        contentDescription = "İmaChat Web",
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(
                                            Brush.linearGradient(listOf(PrimaryBlue, Turquoise))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCodeScanner,
                                        contentDescription = "QR kod tarayıcı",
                                        tint = Color.White,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(16.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Smartphone,
                                        contentDescription = "Telefon",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "İmaChat Web'e Bağlan",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "Bilgisayar veya tablet tarayıcınızda İmaChat Web'i açıp QR kodu taratarak ya da 8 haneli bağlantı kodunu girerek cihazınızı eşleştirin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            Button(
                                onClick = openScannerWithPermission,
                                enabled = !isBusy && uid.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryBlue,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("devices_scan_qr_button")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCodeScanner,
                                        contentDescription = null,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "QR Kodu Tara",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = {
                                    manualCodeError = null
                                    showManualCodeDialog = true
                                },
                                enabled = !isBusy && uid.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("devices_manual_code_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Keyboard,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Bağlantı Kodu ile Bağla",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Linked devices list (real Firestore records)
                item(key = "linked_devices_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Bağlı Web ve Masaüstü Cihazları",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (linkedDevices.size > 1) {
                            TextButton(
                                onClick = { showRevokeAllConfirm = true },
                                modifier = Modifier.testTag("devices_revoke_all_button")
                            ) {
                                Text(
                                    text = "Tümünü Çıkar",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (isLoadingDevices) {
                    item(key = "linked_devices_loading") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.5.dp,
                                    color = PrimaryBlue
                                )
                            }
                        }
                    }
                } else if (linkedDevices.isEmpty()) {
                    item(key = "linked_devices_empty") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("devices_empty_state")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Devices,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Bağlı cihaz yok",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "İmaChat Web'e giriş yaptığınızda veya QR kodu onayladığınızda cihazlar burada görünür.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = linkedDevices,
                        key = { it.deviceId }
                    ) { device ->
                        LinkedDeviceRowCard(
                            device = device,
                            onRevokeClick = { devicePendingRevoke = device }
                        )
                    }
                }

                // Current active phone card
                item(key = "current_device") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Bu Cihaz",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("devices_current_device_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(PrimaryBlue.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Smartphone,
                                        contentDescription = null,
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = deviceDisplayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Aktif oturum • $androidVersionLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = "Doğrulanmış cihaz",
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Sync & security note
                item(key = "web_security_note") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Bir cihazın bağlantısını kestiğinizde web oturumu anında sonlandırılır.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showScanner) {
        QrCodeScannerDialog(
            onCodeScanned = { decoded ->
                showScanner = false
                handleLinkPayload(decoded, "QR")
            },
            onEnterCodeManually = {
                showScanner = false
                manualCodeError = null
                showManualCodeDialog = true
            },
            onDismiss = { showScanner = false }
        )
    }

    if (showManualCodeDialog) {
        AlertDialog(
            onDismissRequest = { if (!isBusy) showManualCodeDialog = false },
            title = {
                Text(
                    text = "Bağlantı Kodu Gir",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "İmaChat Web ekranında gösterilen 8 karakterli kodu yazın.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = manualCodeInput,
                        onValueChange = { raw ->
                            manualCodeInput = WebLinkPayloadParser.normalizeCode(raw).take(8)
                            manualCodeError = null
                        },
                        label = { Text("8 haneli kod") },
                        placeholder = { Text("ABCD2345") },
                        singleLine = true,
                        isError = manualCodeError != null,
                        supportingText = manualCodeError?.let { err -> { Text(err) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("devices_manual_code_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { handleLinkPayload(manualCodeInput, "PAIRING_CODE") },
                    enabled = !isBusy && manualCodeInput.length == 8,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    modifier = Modifier.testTag("devices_manual_code_confirm_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text("Doğrula")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showManualCodeDialog = false },
                    enabled = !isBusy
                ) {
                    Text("İptal")
                }
            }
        )
    }

    pendingApprovalSession?.let { (session, sourceMethod) ->
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingApprovalSession = null },
            title = {
                Text(
                    text = "Cihaz Bağlansın mı?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Aşağıdaki cihazın İmaChat hesabınıza erişmesini onaylıyor musunuz?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = session.deviceName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${session.browser} • ${session.os}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Kod: ${session.pairingCode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PrimaryBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isBusy = true
                        scope.launch {
                            val result = repo.approveSession(session, sourceMethod)
                            isBusy = false
                            pendingApprovalSession = null
                            result.onSuccess {
                                snackbarHostState.showSnackbar("Cihaz onaylandı! Web ekranına dönebilirsiniz.")
                            }.onFailure { err ->
                                snackbarHostState.showSnackbar(err.localizedMessage ?: "Onaylama başarısız.")
                            }
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    modifier = Modifier.testTag("devices_approve_session_button")
                ) {
                    Text("Onayla")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingApprovalSession = null },
                    enabled = !isBusy
                ) {
                    Text("Reddet")
                }
            }
        )
    }

    devicePendingRevoke?.let { device ->
        AlertDialog(
            onDismissRequest = { devicePendingRevoke = null },
            title = {
                Text(
                    text = "Bağlantıyı Kes",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("${device.deviceName} cihazındaki İmaChat oturumu kapatılacak. Devam edilsin mi?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = device
                        devicePendingRevoke = null
                        scope.launch {
                            repo.revokeDevice(target)
                                .onSuccess { snackbarHostState.showSnackbar("Cihaz bağlantısı kesildi.") }
                                .onFailure { snackbarHostState.showSnackbar(it.localizedMessage ?: "İşlem başarısız.") }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("devices_confirm_revoke_button")
                ) {
                    Text("Bağlantıyı Kes")
                }
            },
            dismissButton = {
                TextButton(onClick = { devicePendingRevoke = null }) {
                    Text("İptal")
                }
            }
        )
    }

    if (showRevokeAllConfirm) {
        AlertDialog(
            onDismissRequest = { showRevokeAllConfirm = false },
            title = {
                Text(
                    text = "Tüm Cihazlardan Çık",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("Bağlı ${linkedDevices.size} cihazın tamamındaki web oturumları kapatılacak.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targets = linkedDevices.toList()
                        showRevokeAllConfirm = false
                        scope.launch {
                            repo.revokeAllDevices(targets)
                                .onSuccess { snackbarHostState.showSnackbar("Tüm cihaz bağlantıları kesildi.") }
                                .onFailure { snackbarHostState.showSnackbar(it.localizedMessage ?: "İşlem başarısız.") }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Tümünü Kapat")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRevokeAllConfirm = false }) {
                    Text("İptal")
                }
            }
        )
    }
}

@Composable
private fun LinkedDeviceRowCard(
    device: LinkedDeviceRecord,
    onRevokeClick: () -> Unit
) {
    val icon = when (device.platform) {
        "TABLET" -> Icons.Rounded.TabletMac
        "MOBILE_WEB" -> Icons.Rounded.Smartphone
        else -> Icons.Rounded.LaptopMac
    }
    val methodLabel = when (device.linkMethod) {
        "QR" -> "QR Kod"
        "PAIRING_CODE" -> "Bağlantı Kodu"
        else -> "Şifre ile Giriş"
    }
    val lastActiveLabel = remember(device.lastActiveAt, device.updatedAt) {
        val ts = device.lastActiveAt ?: device.updatedAt
        val ms = ts?.toDate()?.time
        if (ms == null) "Az önce"
        else {
            val diffMin = ((System.currentTimeMillis() - ms) / 60_000L).coerceAtLeast(0L)
            when {
                diffMin < 2L -> "Şimdi aktif"
                diffMin < 60L -> "$diffMin dk önce"
                diffMin < 1440L -> "${diffMin / 60L} sa önce"
                else -> SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("tr-TR")).format(Date(ms))
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("linked_device_card_${device.deviceId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(PrimaryBlue.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = device.browser,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.deviceName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${device.browser} • ${device.os}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$lastActiveLabel • $methodLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                )
            }
            IconButton(
                onClick = onRevokeClick,
                modifier = Modifier.testTag("revoke_device_${device.deviceId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.LinkOff,
                    contentDescription = "Bağlantıyı kes",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
