package com.example.features.calls

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.MissedVideoCall
import androidx.compose.material.icons.rounded.AddIcCall
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.CallMediaType
import com.example.core.model.CallStatus
import com.example.core.model.PublicProfile
import com.example.core.model.VoiceCall
import com.example.core.model.WhoCanCall
import com.example.core.model.safeEnum
import com.example.core.util.DateFormatUtils
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ModalSheetImeBackHandler
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.lazyListScrollbar
import com.example.ui.components.nonDismissingModalSheetProperties
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise
import com.example.ui.theme.PurpleAccent
import java.util.Calendar
import java.util.Date

private enum class CallFilterTab(val label: String) {
    ALL("Tümü"),
    MISSED("Cevapsız"),
    VIDEO("Görüntülü"),
    INCOMING("Gelen"),
    OUTGOING("Giden")
}

private data class CallHistorySection(
    val title: String,
    val items: List<VoiceCall>
)

private fun isCallMissedForUser(call: VoiceCall, currentUid: String): Boolean {
    val isOutgoing = call.callerUid == currentUid
    return call.status == CallStatus.MISSED.name ||
        (call.status == CallStatus.REJECTED.name && !isOutgoing) ||
        (call.status == CallStatus.CANCELLED.name && !isOutgoing)
}

private fun callDateBucket(date: Date?): String {
    if (date == null) return "Daha Eski"
    val nowCal = Calendar.getInstance()
    val cal = Calendar.getInstance().apply { time = date }
    val sameYear = nowCal.get(Calendar.YEAR) == cal.get(Calendar.YEAR)
    val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - cal.get(Calendar.DAY_OF_YEAR)
    if (sameYear && dayDiff == 0) return "Bugün"
    if (sameYear && dayDiff == 1) return "Dün"
    val msDiff = nowCal.timeInMillis - cal.timeInMillis
    return if (msDiff in 0L..(7L * 24L * 60L * 60L * 1000L)) "Bu Hafta" else "Daha Eski"
}

private fun groupCallsBySection(calls: List<VoiceCall>): List<CallHistorySection> {
    val order = listOf("Bugün", "Dün", "Bu Hafta", "Daha Eski")
    val grouped = calls.groupBy { callDateBucket(it.createdAt?.toDate()) }
    return order.mapNotNull { label ->
        val list = grouped[label]
        if (list.isNullOrEmpty()) null else CallHistorySection(label, list)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallsScreen(
    callsViewModel: CallsViewModel,
    currentUid: String,
    directoryProfiles: List<PublicProfile>,
    blockedUids: Set<String>,
    onStartCall: (PublicProfile, isVideo: Boolean) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenCallSettings: () -> Unit,
    onOpenCreateCallLink: () -> Unit = {}
) {
    val history by callsViewModel.callHistory.collectAsStateWithLifecycle()
    val profileByUid = remember(directoryProfiles) { directoryProfiles.associateBy { it.uid } }

    var selectedFilter by remember { mutableStateOf(CallFilterTab.ALL) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showNewCallSheet by remember { mutableStateOf(false) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedCallIds by remember { mutableStateOf(setOf<String>()) }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    val exitSelectionMode = {
        isSelectionMode = false
        selectedCallIds = emptySet()
    }

    val toggleCallSelection: (String) -> Unit = { callId ->
        selectedCallIds = if (callId in selectedCallIds) {
            selectedCallIds - callId
        } else {
            selectedCallIds + callId
        }
    }

    BackHandler(enabled = isSelectionMode) {
        exitSelectionMode()
    }

    LaunchedEffect(history) {
        val validIds = history.map { it.id }.toSet()
        val pruned = selectedCallIds.intersect(validIds)
        if (pruned.size != selectedCallIds.size) {
            selectedCallIds = pruned
        }
        if (history.isEmpty() && isSelectionMode) {
            isSelectionMode = false
        }
    }

    val missedCount = remember(history, currentUid) {
        history.count { isCallMissedForUser(it, currentUid) }
    }

    val filteredHistory = remember(history, selectedFilter, searchQuery, currentUid) {
        val q = searchQuery.trim().lowercase()
        history.filter { call ->
            val isOutgoing = call.callerUid == currentUid
            val isMissed = isCallMissedForUser(call, currentUid)
            val isVideo = call.mediaType.equals(CallMediaType.VIDEO.name, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                CallFilterTab.ALL -> true
                CallFilterTab.MISSED -> isMissed
                CallFilterTab.VIDEO -> isVideo
                CallFilterTab.INCOMING -> !isOutgoing
                CallFilterTab.OUTGOING -> isOutgoing
            }
            if (!matchesFilter) return@filter false
            if (q.isEmpty()) return@filter true
            val peerName = if (isOutgoing) call.calleeDisplayName else call.callerDisplayName
            val peerUsername = if (isOutgoing) call.calleeUsername else call.callerUsername
            peerName.lowercase().contains(q) || peerUsername.lowercase().contains(q)
        }
    }

    val visibleCallIds = remember(filteredHistory) { filteredHistory.map { it.id }.toSet() }
    val allVisibleSelected = visibleCallIds.isNotEmpty() && visibleCallIds.all { it in selectedCallIds }

    val sections = remember(filteredHistory) { groupCallsBySection(filteredHistory) }
    val listState = rememberLazyListState()

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            if (isSelectionMode) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = exitSelectionMode,
                            modifier = Modifier.testTag("calls_selection_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Seçimi kapat"
                            )
                        }
                    },
                    title = {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = PrimaryBlue.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = "${selectedCallIds.size} seçildi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryBlue,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                selectedCallIds = if (allVisibleSelected) {
                                    selectedCallIds - visibleCallIds
                                } else {
                                    selectedCallIds + visibleCallIds
                                }
                            },
                            enabled = visibleCallIds.isNotEmpty(),
                            modifier = Modifier.testTag("calls_selection_toggle_all_button")
                        ) {
                            Icon(
                                imageVector = if (allVisibleSelected) {
                                    Icons.Rounded.Deselect
                                } else {
                                    Icons.Rounded.SelectAll
                                },
                                contentDescription = if (allVisibleSelected) {
                                    "Tüm seçimleri kaldır"
                                } else {
                                    "Tümünü seç"
                                },
                                tint = if (visibleCallIds.isNotEmpty()) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                        IconButton(
                            onClick = { showBulkDeleteConfirm = true },
                            enabled = selectedCallIds.isNotEmpty(),
                            modifier = Modifier.testTag("calls_selection_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Seçilenleri sil",
                                tint = if (selectedCallIds.isNotEmpty()) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                    }
                )
            } else {
                TopAppBar(
                    title = {
                        if (searchVisible) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it.take(50) },
                                placeholder = { Text("Aramalarda ara...") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calls_search_input")
                            )
                        } else {
                            Column {
                                Text("Aramalar", fontWeight = FontWeight.Bold)
                                if (history.isNotEmpty()) {
                                    val subtitle = if (missedCount > 0) {
                                        "${history.size} kayıt • $missedCount cevapsız"
                                    } else {
                                        "${history.size} arama kaydı"
                                    }
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (missedCount > 0) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                searchVisible = !searchVisible
                                if (!searchVisible) searchQuery = ""
                            },
                            modifier = Modifier.testTag("calls_search_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = if (searchVisible) "Aramayı kapat" else "Aramalarda ara"
                            )
                        }
                        IconButton(
                            onClick = onOpenCallSettings,
                            modifier = Modifier.testTag("calls_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Arama Ayarları"
                            )
                        }
                        if (history.isNotEmpty()) {
                            Box {
                                IconButton(
                                    onClick = { showHeaderMenu = true },
                                    modifier = Modifier.testTag("calls_more_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Daha fazla seçenek"
                                    )
                                }
                                DropdownMenu(
                                    expanded = showHeaderMenu,
                                    onDismissRequest = { showHeaderMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Kayıtları seç") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircleOutline,
                                                contentDescription = null,
                                                tint = PrimaryBlue
                                            )
                                        },
                                        onClick = {
                                            showHeaderMenu = false
                                            isSelectionMode = true
                                        },
                                        modifier = Modifier.testTag("calls_menu_select_mode")
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    DropdownMenuItem(
                                        text = { Text("Tümünü temizle", color = ErrorRed) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteSweep,
                                                contentDescription = null,
                                                tint = ErrorRed
                                            )
                                        },
                                        onClick = {
                                            showHeaderMenu = false
                                            showClearAllConfirm = true
                                        },
                                        modifier = Modifier.testTag("calls_menu_clear_all")
                                    )
                                }
                            }
                        }
                    }
                )
            }
        },
        floatingActionButton = {
            if (!isSelectionMode) {
                FloatingActionButton(
                    onClick = { showNewCallSheet = true },
                    containerColor = PrimaryBlue,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("calls_new_call_fab")
                ) {
                    Icon(Icons.Rounded.AddIcCall, contentDescription = "Yeni arama başlat")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CallFilterTab.entries.forEach { tab ->
                    val label = if (tab == CallFilterTab.MISSED && missedCount > 0) {
                        "${tab.label} ($missedCount)"
                    } else {
                        tab.label
                    }
                    val isMissedChip = tab == CallFilterTab.MISSED && missedCount > 0
                    FilterChip(
                        selected = selectedFilter == tab,
                        onClick = { selectedFilter = tab },
                        label = { Text(label, maxLines = 1) },
                        shape = RoundedCornerShape(12.dp),
                        colors = if (isMissedChip) {
                            FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ErrorRed.copy(alpha = 0.16f),
                                selectedLabelColor = ErrorRed
                            )
                        } else {
                            FilterChipDefaults.filterChipColors()
                        },
                        modifier = Modifier.testTag("calls_filter_${tab.name.lowercase()}")
                    )
                }
            }

            if (!isSelectionMode) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PrimaryBlue.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenCreateCallLink)
                        .testTag("calls_create_link_card")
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
                                .clip(CircleShape)
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        listOf(PrimaryBlue, Turquoise)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = "Arama bağlantısı oluştur",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Arama bağlantısı oluştur",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Sesli veya görüntülü görüşme bağlantısı paylaşın",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (filteredHistory.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateView(
                        icon = if (selectedFilter == CallFilterTab.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.Call,
                        title = if (history.isEmpty()) "Henüz arama yok" else "Eşleşen arama bulunamadı",
                        subtitle = if (history.isEmpty()) {
                            "Sağ alttaki arama butonuna dokunarak arkadaşlarınızla sesli veya görüntülü görüşme başlatabilirsiniz."
                        } else {
                            "Farklı bir filtre veya arama kelimesi deneyin."
                        }
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .lazyListScrollbar(listState),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sections.forEach { section ->
                        item(key = "section_${section.title}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${section.items.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                )
                            }
                        }

                        items(section.items, key = { it.id }) { call ->
                            val isOutgoing = call.callerUid == currentUid
                            val peerUid = if (isOutgoing) call.calleeUid else call.callerUid
                            val liveProfile = profileByUid[peerUid]
                            val peerDisplayName = liveProfile?.displayName?.ifBlank { liveProfile.username }
                                ?: (if (isOutgoing) call.calleeDisplayName else call.callerDisplayName)
                                    .ifBlank { if (isOutgoing) call.calleeUsername else call.callerUsername }
                            val peerUsername = liveProfile?.username?.ifBlank { null }
                                ?: if (isOutgoing) call.calleeUsername else call.callerUsername
                            val peerPhoto = liveProfile?.photoUrl?.ifBlank { null }
                                ?: if (isOutgoing) call.calleePhotoUrl else call.callerPhotoUrl

                            val targetProfile = liveProfile ?: PublicProfile(
                                uid = peerUid,
                                username = peerUsername,
                                usernameLower = peerUsername.lowercase(),
                                displayName = peerDisplayName,
                                photoUrl = peerPhoto
                            )

                            val isVideo = call.mediaType.equals(CallMediaType.VIDEO.name, ignoreCase = true)
                            val isSelected = call.id in selectedCallIds

                            CallHistoryRowCard(
                                call = call,
                                isOutgoing = isOutgoing,
                                peerDisplayName = peerDisplayName,
                                peerUsername = peerUsername,
                                peerPhotoUrl = peerPhoto,
                                isSelectionMode = isSelectionMode,
                                isSelected = isSelected,
                                onRowClick = {
                                    if (isSelectionMode) {
                                        toggleCallSelection(call.id)
                                    } else {
                                        onOpenUserProfile(peerUid)
                                    }
                                },
                                onRowLongClick = {
                                    if (!isSelectionMode) {
                                        isSelectionMode = true
                                    }
                                    toggleCallSelection(call.id)
                                },
                                onEnterSelectionWithItem = {
                                    isSelectionMode = true
                                    selectedCallIds = selectedCallIds + call.id
                                },
                                onCallClick = { onStartCall(targetProfile, isVideo) },
                                onVoiceCallClick = { onStartCall(targetProfile, false) },
                                onVideoCallClick = { onStartCall(targetProfile, true) },
                                onDeleteClick = { callsViewModel.hideCallFromHistory(call.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBulkDeleteConfirm) {
        val count = selectedCallIds.size
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text("Seçilen kayıtlar silinsin mi?") },
            text = {
                Text(
                    text = if (count == 1) {
                        "Seçili 1 arama kaydı geçmişinizden kaldırılacak. Bu işlem yalnızca sizin listenizi etkiler."
                    } else {
                        "Seçili $count arama kaydı geçmişinizden kaldırılacak. Bu işlem yalnızca sizin listenizi etkiler."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idsToDelete = selectedCallIds.toList()
                        showBulkDeleteConfirm = false
                        exitSelectionMode()
                        callsViewModel.hideCallsFromHistory(idsToDelete)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    modifier = Modifier.testTag("calls_bulk_delete_confirm_button")
                ) {
                    Text("Sil ($count)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) {
                    Text("İptal")
                }
            }
        )
    }

    if (showClearAllConfirm) {
        val total = history.size
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            title = { Text("Tüm arama geçmişi temizlensin mi?") },
            text = {
                Text("$total arama kaydının tamamı geçmişinizden kaldırılacak. Bu işlem yalnızca sizin listenizi etkiler.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val allIds = history.map { it.id }
                        showClearAllConfirm = false
                        exitSelectionMode()
                        callsViewModel.hideCallsFromHistory(allIds)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    modifier = Modifier.testTag("calls_clear_all_confirm_button")
                ) {
                    Text("Tümünü Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) {
                    Text("İptal")
                }
            }
        )
    }

    if (showNewCallSheet) {
        NewVoiceCallSheet(
            currentUid = currentUid,
            directoryProfiles = directoryProfiles,
            blockedUids = blockedUids,
            callsViewModel = callsViewModel,
            onStartCall = { target, isVideo ->
                showNewCallSheet = false
                onStartCall(target, isVideo)
            },
            onDismiss = { showNewCallSheet = false }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CallHistoryRowCard(
    call: VoiceCall,
    isOutgoing: Boolean,
    peerDisplayName: String,
    peerUsername: String,
    peerPhotoUrl: String,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onRowClick: () -> Unit,
    onRowLongClick: () -> Unit,
    onEnterSelectionWithItem: () -> Unit,
    onCallClick: () -> Unit,
    onVoiceCallClick: () -> Unit,
    onVideoCallClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    val isMissedOrRejected = call.status == CallStatus.MISSED.name ||
        call.status == CallStatus.REJECTED.name ||
        call.status == CallStatus.BUSY.name ||
        call.status == CallStatus.CANCELLED.name
    val isMissedForMe = !isOutgoing && isMissedOrRejected
    val isVideo = call.mediaType.equals(CallMediaType.VIDEO.name, ignoreCase = true)
    val kindLabel = if (isVideo) "Görüntülü" else "Sesli"
    val accentTint = if (isVideo) PrimaryBlue else Turquoise

    val statusIcon = when {
        isVideo && isMissedForMe -> Icons.AutoMirrored.Rounded.MissedVideoCall
        isMissedForMe -> Icons.AutoMirrored.Rounded.CallMissed
        isOutgoing -> Icons.AutoMirrored.Rounded.CallMade
        else -> Icons.AutoMirrored.Rounded.CallReceived
    }
    val statusColor = when {
        isMissedForMe -> ErrorRed
        call.status == CallStatus.ENDED.name || call.status == CallStatus.ACCEPTED.name -> Turquoise
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusText = when {
        call.status == CallStatus.RINGING.name -> if (isOutgoing) "Aranıyor ($kindLabel)" else "Gelen $kindLabel"
        call.status == CallStatus.MISSED.name -> if (isOutgoing) "Cevap yok" else "Cevapsız $kindLabel"
        call.status == CallStatus.REJECTED.name -> if (isOutgoing) "Reddedildi" else "Reddettiniz"
        call.status == CallStatus.CANCELLED.name -> if (isOutgoing) "İptal edildi" else "Cevapsız $kindLabel"
        call.status == CallStatus.BUSY.name -> "Meşgul"
        call.durationSec > 0L -> "$kindLabel • ${formatCallDuration(call.durationSec)}"
        else -> if (isOutgoing) "Giden $kindLabel" else "Gelen $kindLabel"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = when {
            isSelected -> PrimaryBlue.copy(alpha = 0.12f)
            isMissedForMe -> ErrorRed.copy(alpha = 0.055f)
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (isSelected) 1.4.dp else if (isMissedForMe) 0.9.dp else 0.5.dp,
            color = when {
                isSelected -> PrimaryBlue.copy(alpha = 0.72f)
                isMissedForMe -> ErrorRed.copy(alpha = 0.28f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onRowClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRowLongClick()
                }
            )
            .testTag("call_history_card_${call.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = if (isSelectionMode) 12.dp else 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(visible = isSelectionMode) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Seçildi",
                            tint = PrimaryBlue,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .border(
                                    width = 1.8.dp,
                                    color = MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                }
            }

            Box(modifier = Modifier.size(50.dp)) {
                UserAvatar(
                    photoUrl = peerPhotoUrl,
                    displayName = peerDisplayName,
                    size = 48.dp,
                    modifier = Modifier.align(Alignment.Center)
                )
                Box(
                    modifier = Modifier
                        .size(19.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(accentTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = peerDisplayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isMissedForMe || isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isMissedForMe) ErrorRed else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        VerifiedAccountBadge(
                            username = peerUsername.takeIf { it.isNotBlank() },
                            iconSize = 14.dp
                        )
                    }
                    call.createdAt?.let {
                        Text(
                            text = DateFormatUtils.formatChatListTime(it),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isSelectionMode) {
                IconButton(
                    onClick = onCallClick,
                    modifier = Modifier.testTag("call_history_recall_${call.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accentTint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                            contentDescription = if (isVideo) "Görüntülü geri ara" else "Geri ara",
                            tint = accentTint,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("call_history_menu_${call.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Diğer seçenekler",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Sesli ara") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Call, contentDescription = null, tint = Turquoise)
                            },
                            onClick = {
                                menuExpanded = false
                                onVoiceCallClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Görüntülü ara") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = PrimaryBlue)
                            },
                            onClick = {
                                menuExpanded = false
                                onVideoCallClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Profili görüntüle") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Person, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onRowClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Seç") },
                            leadingIcon = {
                                Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, tint = PrimaryBlue)
                            },
                            onClick = {
                                menuExpanded = false
                                onEnterSelectionWithItem()
                            },
                            modifier = Modifier.testTag("call_history_select_${call.id}")
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem(
                            text = { Text("Kaydı sil", color = ErrorRed) },
                            leadingIcon = {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ErrorRed)
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteClick()
                            },
                            modifier = Modifier.testTag("call_history_delete_${call.id}")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewVoiceCallSheet(
    currentUid: String,
    directoryProfiles: List<PublicProfile>,
    blockedUids: Set<String>,
    callsViewModel: CallsViewModel,
    onStartCall: (PublicProfile, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val candidates = remember(directoryProfiles, blockedUids, currentUid, query) {
        val clean = query.trim().lowercase()
        directoryProfiles
            .filter { it.uid != currentUid && it.uid !in blockedUids && !it.accountFrozen }
            .filter {
                clean.isEmpty() ||
                    it.displayName.lowercase().contains(clean) ||
                    it.username.lowercase().contains(clean)
            }
            .sortedBy { it.displayName.ifBlank { it.username }.lowercase() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        contentWindowInsets = { WindowInsets(0) },
        properties = nonDismissingModalSheetProperties()
    ) {
        ModalSheetImeBackHandler(onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Yeni Arama Başlat",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Sadece aramaları açık kişilerle sesli veya görüntülü görüşebilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(50) },
                placeholder = { Text("Kişi veya @kullanıcıadı ara...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_call_search_input")
            )
            if (candidates.isEmpty()) {
                Text(
                    text = "Aranabilecek kullanıcı bulunamadı.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 140.dp, max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(candidates, key = { it.uid }) { user ->
                        val allowed = callsViewModel.canCallUser(user)
                        val restriction = safeEnum(user.whoCanCall, WhoCanCall.EVERYONE)
                        Surface(
                            onClick = { if (allowed) onStartCall(user, false) },
                            enabled = allowed,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_call_user_${user.uid}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    photoUrl = user.photoUrl,
                                    displayName = user.displayName.ifBlank { user.username },
                                    size = 44.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = user.displayName.ifBlank { user.username },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        VerifiedAccountBadge(username = user.username, iconSize = 14.dp)
                                    }
                                    Text(
                                        text = if (allowed) "@${user.username}" else "@${user.username} • ${
                                            if (restriction == WhoCanCall.NOBODY) "Aramalar kapalı" else "Yalnızca takipçiler"
                                        }",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (allowed) MaterialTheme.colorScheme.onSurfaceVariant else ErrorRed,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (allowed) {
                                    IconButton(
                                        onClick = { onStartCall(user, false) },
                                        modifier = Modifier.testTag("new_voice_call_${user.uid}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(Turquoise.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Call,
                                                contentDescription = "Sesli ara",
                                                tint = Turquoise,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onStartCall(user, true) },
                                        modifier = Modifier.testTag("new_video_call_${user.uid}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(PrimaryBlue.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Videocam,
                                                contentDescription = "Görüntülü ara",
                                                tint = PrimaryBlue,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Aramaya kapalı",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
