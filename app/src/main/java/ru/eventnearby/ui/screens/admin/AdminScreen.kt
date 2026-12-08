package ru.eventnearby.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.eventnearby.data.dto.AdminUserDto
import ru.eventnearby.data.dto.EventDto
import ru.eventnearby.data.dto.ReportDto
import ru.eventnearby.data.repository.EventRepository
import ru.eventnearby.ui.components.EmptyView
import ru.eventnearby.ui.components.ErrorView
import ru.eventnearby.ui.components.LoadingView
import ru.eventnearby.ui.components.UserAvatar
import ru.eventnearby.ui.theme.CategoryColors
import ru.eventnearby.ui.theme.CategoryIcons
import ru.eventnearby.util.formatDateTime
import ru.eventnearby.util.reasonLabel
import ru.eventnearby.util.statusLabel

data class AdminUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val reports: List<ReportDto> = emptyList(),
    val events: List<EventDto> = emptyList(),
    val users: List<AdminUserDto> = emptyList(),
    val message: String? = null,
    val notice: String? = null
)

class AdminViewModel(private val repository: EventRepository) : ViewModel() {

    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }

            val reports = repository.adminReports()
            val events = repository.adminEvents()
            val users = repository.adminUsers()

            val failure = listOf(reports, events, users).firstOrNull { it.isFailure }
            if (failure != null) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = failure.exceptionOrNull()?.message ?: "Не удалось загрузить данные"
                    )
                }
                return@launch
            }

            _state.update {
                it.copy(
                    loading = false,
                    error = null,
                    reports = reports.getOrDefault(emptyList()),
                    events = events.getOrDefault(emptyList()),
                    users = users.getOrDefault(emptyList())
                )
            }
        }
    }

    fun resolveReport(id: Int, status: String) {
        viewModelScope.launch {
            repository.resolveReport(id, status)
                .onSuccess {
                    _state.update { s ->
                        s.copy(
                            reports = s.reports.map {
                                if (it.id == id) it.copy(status = status) else it
                            },
                            notice = if (status == "ACCEPTED") "Жалоба принята"
                            else "Жалоба отклонена"
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(message = e.message ?: "Ошибка") } }
        }
    }

    fun setEventStatus(event: EventDto, status: String, reason: String? = null) {
        viewModelScope.launch {
            repository.updateEventStatus(event.id, status, reason)
                .onSuccess {
                    _state.update { s ->
                        s.copy(
                            events = s.events.map {
                                if (it.id == event.id) it.copy(status = status) else it
                            },
                            notice = if (status == "ACTIVE") "Событие восстановлено"
                            else "Событие скрыто"
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(message = e.message ?: "Ошибка") } }
        }
    }

    fun toggleBlock(user: AdminUserDto) {
        val target = !user.isBlocked
        viewModelScope.launch {
            repository.blockUser(user.id, target)
                .onSuccess {
                    _state.update { s ->
                        s.copy(
                            users = s.users.map {
                                if (it.id == user.id) it.copy(isBlocked = target) else it
                            },
                            notice = if (target) "Пользователь заблокирован"
                            else "Пользователь разблокирован"
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(message = e.message ?: "Ошибка") } }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
    fun clearNotice() = _state.update { it.copy(notice = null) }

    companion object {
        fun factory(repository: EventRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AdminViewModel(repository) as T
        }
    }
}

/** Сервер отдаёт NEW; PENDING оставлен на случай старых записей. */
private fun isPending(status: String): Boolean =
    status == "NEW" || status == "PENDING"

private fun reportStatusLabel(status: String): String = when {
    isPending(status) -> "На рассмотрении"
    status == "ACCEPTED" -> "Принята"
    status == "REJECTED" -> "Отклонена"
    else -> status
}

private fun reportStatusColor(status: String): Color = when {
    isPending(status) -> Color(0xFFC2542B)
    status == "ACCEPTED" -> Color(0xFF0E7C66)
    else -> Color(0xFF5A6B66)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    viewModel: AdminViewModel,
    onOpenEvent: (Int) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var tab by remember { mutableIntStateOf(0) }
    var reportDetail by remember { mutableStateOf<ReportDto?>(null) }
    var selectedUser by remember { mutableStateOf<AdminUserDto?>(null) }
    var eventQuery by remember { mutableStateOf("") }
    var hideTarget by remember { mutableStateOf<EventDto?>(null) }
    var hideReason by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(state.notice) {
        state.notice?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearNotice()
        }
    }

    // Перезагрузка при возврате с экрана события —
    // иначе скрытое событие остаётся в списке со старым статусом
    val lifecycleOwner = LocalLifecycleOwner.current
    var firstResume by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (firstResume) firstResume = false else viewModel.load()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val user = selectedUser

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = user?.displayName ?: "Модерация",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = {
                        if (user != null) selectedUser = null else onBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (user == null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    TabPill(
                        label = "Жалобы",
                        count = state.reports.count { isPending(it.status) },
                        selected = tab == 0,
                        onClick = { tab = 0 }
                    )
                    TabPill(
                        label = "События",
                        count = state.events.count { it.status == "HIDDEN" },
                        selected = tab == 1,
                        onClick = { tab = 1 }
                    )
                    TabPill(
                        label = "Пользователи",
                        count = state.users.count { it.isBlocked },
                        selected = tab == 2,
                        onClick = { tab = 2 }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.loading -> LoadingView()

                    state.error != null -> ErrorView(
                        message = state.error!!,
                        onRetry = { viewModel.load() }
                    )

                    user != null -> {
                        val fresh = state.users.firstOrNull { it.id == user.id } ?: user
                        UserDetail(
                            user = fresh,
                            events = state.events.filter { it.authorId == fresh.id },
                            onToggleBlock = { viewModel.toggleBlock(fresh) },
                            onOpenEvent = onOpenEvent
                        )
                    }

                    tab == 0 -> ReportsTab(
                        reports = state.reports,
                        onOpen = { reportDetail = it },
                        onResolve = viewModel::resolveReport
                    )

                    tab == 1 -> EventsTab(
                        events = state.events,
                        query = eventQuery,
                        onQueryChange = { eventQuery = it },
                        onOpenEvent = onOpenEvent,
                        onHide = { hideTarget = it },
                        onRestore = { viewModel.setEventStatus(it, "ACTIVE") }
                    )

                    else -> UsersTab(
                        users = state.users,
                        onOpenUser = { selectedUser = it }
                    )
                }
            }
        }
    }

    reportDetail?.let { report ->
        AlertDialog(
            onDismissRequest = { reportDetail = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Жалоба №${report.id}") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    DetailRow("Событие", report.eventTitle)
                    DetailRow("Причина", reasonLabel(report.reason))
                    DetailRow("Статус", reportStatusLabel(report.status))
                    DetailRow("Заявитель", report.reporterName)
                    DetailRow("Дата", formatDateTime(report.createdAt))
                    if (!report.comment.isNullOrBlank()) {
                        DetailRow("Пояснение", report.comment)
                    }
                }
            },
            confirmButton = {
                Row {
                    if (isPending(report.status)) {
                        TextButton(onClick = {
                            viewModel.resolveReport(report.id, "REJECTED")
                            reportDetail = null
                        }) { Text("Отклонить") }

                        TextButton(onClick = {
                            viewModel.resolveReport(report.id, "ACCEPTED")
                            reportDetail = null
                        }) { Text("Принять") }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { reportDetail = null }) { Text("Закрыть") }
            }
        )
    }

    hideTarget?.let { event ->
        AlertDialog(
            onDismissRequest = { hideTarget = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Скрыть событие") },
            text = {
                Column {
                    Text("«${event.title}» перестанет отображаться на карте и в ленте.")
                    OutlinedTextField(
                        value = hideReason,
                        onValueChange = { hideReason = it },
                        label = { Text("Причина сокрытия") },
                        shape = RoundedCornerShape(18.dp),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    )
                    Text(
                        text = "Укажите причину — сервер не примет запрос без неё",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = hideReason.trim().length >= 3,
                    onClick = {
                        viewModel.setEventStatus(event, "HIDDEN", hideReason.trim())
                        hideTarget = null
                        hideReason = ""
                    }
                ) { Text("Скрыть") }
            },
            dismissButton = {
                TextButton(onClick = {
                    hideTarget = null
                    hideReason = ""
                }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun TabPill(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (count > 0) {
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, color: Color) {
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.13f)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ReportsTab(
    reports: List<ReportDto>,
    onOpen: (ReportDto) -> Unit,
    onResolve: (Int, String) -> Unit
) {
    if (reports.isEmpty()) {
        EmptyView(title = "Жалоб нет", hint = "Здесь появятся сообщения от пользователей")
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(reports, key = { it.id }) { report ->
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(report) }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = report.eventTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = reportStatusLabel(report.status),
                            color = reportStatusColor(report.status)
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = reasonLabel(report.reason),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (!report.comment.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = report.comment,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "${report.reporterName} · ${formatDateTime(report.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (isPending(report.status)) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onResolve(report.id, "ACCEPTED") },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                modifier = Modifier.height(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Принять", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { onResolve(report.id, "REJECTED") },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                modifier = Modifier.height(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Отклонить", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventsTab(
    events: List<EventDto>,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenEvent: (Int) -> Unit,
    onHide: (EventDto) -> Unit,
    onRestore: (EventDto) -> Unit
) {
    val filtered = remember(events, query) {
        if (query.isBlank()) {
            events
        } else {
            events.filter { event ->
                event.title.contains(query, ignoreCase = true) ||
                        event.description.contains(query, ignoreCase = true) ||
                        event.authorName.contains(query, ignoreCase = true)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Поиск: заголовок, текст, автор") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Очистить")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        )

        if (filtered.isEmpty()) {
            EmptyView(
                title = "Ничего не найдено",
                hint = if (events.isEmpty()) "Пользователи ещё ничего не опубликовали"
                else "Измените запрос"
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { event ->
                    val color = CategoryColors.byName(event.categoryName)

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenEvent(event.id) }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(
                                            color.copy(alpha = 0.14f),
                                            RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CategoryIcons.byName(event.categoryName),
                                        contentDescription = null,
                                        tint = color,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = event.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                StatusPill(
                                    text = statusLabel(event.status),
                                    color = if (event.status == "ACTIVE")
                                        MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.error
                                )
                            }

                            if (event.description.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = event.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            Text(
                                text = "${event.authorName} · ${event.categoryName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(Modifier.height(12.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onOpenEvent(event.id) },
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Открыть", style = MaterialTheme.typography.labelSmall)
                                }

                                if (event.status == "ACTIVE") {
                                    OutlinedButton(
                                        onClick = { onHide(event) },
                                        shape = RoundedCornerShape(50),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VisibilityOff,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Скрыть", style = MaterialTheme.typography.labelSmall)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onRestore(event) },
                                        shape = RoundedCornerShape(50),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Восстановить",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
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
private fun UsersTab(
    users: List<AdminUserDto>,
    onOpenUser: (AdminUserDto) -> Unit
) {
    if (users.isEmpty()) {
        EmptyView(title = "Пользователей нет", hint = "Список пуст")
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(users, key = { it.id }) { user ->
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenUser(user) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    UserAvatar(avatar = null, name = user.displayName, size = 44.dp)

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = user.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                text = if (user.isBlocked) "Заблокирован" else "Активен",
                                color = if (user.isBlocked) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary
                            )
                            StatusPill(
                                text = "${user.eventCount} событий",
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }

                    Icon(
                        imageVector = if (user.isBlocked) Icons.Default.Block
                        else Icons.Default.LockOpen,
                        contentDescription = null,
                        tint = if (user.isBlocked) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UserDetail(
    user: AdminUserDto,
    events: List<EventDto>,
    onToggleBlock: () -> Unit,
    onOpenEvent: (Int) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(avatar = null, name = user.displayName, size = 56.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = user.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            text = if (user.isBlocked) "Заблокирован" else "Активен",
                            color = if (user.isBlocked) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                        StatusPill(
                            text = "Событий: ${user.eventCount}",
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        StatusPill(
                            text = "Жалоб: ${user.reportCount}",
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Button(
                        onClick = onToggleBlock,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (user.isBlocked)
                                MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error,
                            contentColor = if (user.isBlocked)
                                MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = if (user.isBlocked) Icons.Default.LockOpen
                            else Icons.Default.Block,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (user.isBlocked) "Разблокировать" else "Заблокировать",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "События пользователя",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
            )
        }

        if (events.isEmpty()) {
            item {
                Text(
                    text = "Событий нет",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(events, key = { it.id }) { event ->
                val color = CategoryColors.byName(event.categoryName)

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenEvent(event.id) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    color.copy(alpha = 0.14f),
                                    RoundedCornerShape(11.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CategoryIcons.byName(event.categoryName),
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = statusLabel(event.status),
                            color = if (event.status == "ACTIVE")
                                MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}