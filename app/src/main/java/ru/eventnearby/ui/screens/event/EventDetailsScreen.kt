package ru.eventnearby.ui.screens.event

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collectLatest
import ru.eventnearby.data.dto.EventDto
import ru.eventnearby.ui.components.ErrorView
import ru.eventnearby.ui.components.LoadingView
import ru.eventnearby.ui.components.UserAvatar
import ru.eventnearby.ui.theme.CategoryColors
import ru.eventnearby.ui.theme.CategoryIcons
import ru.eventnearby.util.formatDateTime
import ru.eventnearby.util.formatDistance
import ru.eventnearby.util.formatTimeLeft
import ru.eventnearby.util.statusLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailsScreen(
    viewModel: EventDetailsViewModel,
    currentUserId: Int?,
    isAdmin: Boolean,
    onHideEvent: (String) -> Unit,
    onShowOnMap: (lat: Double, lon: Double) -> Unit,   // ← новый
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var commentText by remember { mutableStateOf("") }
    var showReport by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showHide by remember { mutableStateOf(false) }
    var hideReason by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.deleted.collectLatest { onBack() }
    }

    val event = state.event
    val isAuthor = event != null && currentUserId != null && event.authorId == currentUserId
    val canModerate = event != null && isAdmin && !isAuthor

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Событие", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                },
                actions = {
                    if (event != null) {
                        IconButton(onClick = { viewModel.toggleFavorite() }) {
                            Icon(
                                imageVector = if (event.isFavorite) Icons.Default.Favorite
                                else Icons.Default.FavoriteBorder,
                                contentDescription = "Избранное",
                                tint = if (event.isFavorite) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!isAuthor) {
                            IconButton(onClick = { showReport = true }) {
                                Icon(Icons.Default.Flag, contentDescription = "Пожаловаться")
                            }
                        }

                        if (isAuthor) {
                            IconButton(onClick = { confirmDelete = true }) {
                                Icon(Icons.Default.Delete, contentDescription = "Удалить")
                            }
                        }

                        if (canModerate) {
                            IconButton(onClick = { showHide = true }) {
                                Icon(
                                    Icons.Default.VisibilityOff,
                                    contentDescription = "Скрыть событие"
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                state.loading -> LoadingView()

                state.error != null -> ErrorView(
                    message = state.error!!,
                    onRetry = { viewModel.load() }
                )

                event != null -> EventContent(
                    event = event,
                    commentText = commentText,
                    onCommentChange = { commentText = it },
                    sending = state.sending,
                    comments = state.comments,
                    currentUserId = currentUserId,
                    isAdmin = isAdmin,
                    onSendComment = {
                        viewModel.addComment(commentText)
                        commentText = ""
                    },
                    onDeleteComment = { viewModel.deleteComment(it) },
                    onShowOnMap = { onShowOnMap(event.latitude, event.longitude) }  // ←
                )
            }
        }
    }

    if (showReport) {
        ReportDialog(
            onDismiss = { showReport = false },
            onSend = { reason, comment ->
                viewModel.sendReport(reason, comment)
                showReport = false
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить событие?") },
            text = { Text("Событие исчезнет из ленты у всех. Восстановить его нельзя.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.deleteEvent()
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
            }
        )
    }

    if (showHide) {
        AlertDialog(
            onDismissRequest = { showHide = false },
            title = { Text("Скрыть событие") },
            text = {
                Column {
                    Text("Событие пропадёт с карты и из ленты.")
                    OutlinedTextField(
                        value = hideReason,
                        onValueChange = { hideReason = it },
                        label = { Text("Причина сокрытия") },
                        shape = RoundedCornerShape(18.dp),
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = hideReason.trim().length >= 3,
                    onClick = {
                        val reason = hideReason.trim()
                        showHide = false
                        hideReason = ""
                        onHideEvent(reason)
                    }
                ) { Text("Скрыть") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showHide = false
                    hideReason = ""
                }) { Text("Отмена") }
            }
        )
    }

    if (state.actionError != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearActionError() },
            title = { Text("Не удалось выполнить действие") },
            text = { Text(state.actionError!!) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearActionError() }) { Text("Понятно") }
            }
        )
    }
}

@Composable
private fun EventContent(
    event: EventDto,
    commentText: String,
    onCommentChange: (String) -> Unit,
    sending: Boolean,
    comments: List<ru.eventnearby.data.dto.CommentDto>,
    currentUserId: Int?,
    isAdmin: Boolean,
    onSendComment: () -> Unit,
    onDeleteComment: (Int) -> Unit,
    onShowOnMap: () -> Unit
) {
    val color = CategoryColors.byName(event.categoryName)

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {

        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = color.copy(alpha = 0.14f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = CategoryIcons.byName(event.categoryName),
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = event.categoryName,
                                style = MaterialTheme.typography.labelMedium,
                                color = color
                            )
                        }
                    }

                    if (event.status != "ACTIVE") {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = statusLabel(event.status),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = event.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(Modifier.height(18.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(
                        avatar = event.authorAvatar,
                        name = event.authorName,
                        size = 42.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = event.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Опубликовано ${formatDateTime(event.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {

                    InfoRow(
                        icon = Icons.Default.Schedule,
                        label = "Действует",
                        value = "${formatTimeLeft(event.expiresAt)} · до ${formatDateTime(event.expiresAt)}",
                        tint = color
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )

                    InfoRow(
                        icon = Icons.Default.Place,
                        label = "Где",
                        value = "Точка отмечена на карте",
                        tint = color
                    )

                    val distance = formatDistance(event.distanceMeters)
                    if (distance.isNotEmpty()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        InfoRow(
                            icon = Icons.Default.NearMe,
                            label = "От вас",
                            value = distance,
                            tint = color
                        )
                    }
                }
            }
        }

        item {
            Column {
                Text(
                    text = "Описание",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        item{
            OutlinedButton(
                onClick = onShowOnMap,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Map,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Показать на карте",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Комментарии",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = comments.size.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        if (comments.isEmpty()) {
            item {
                Text(
                    text = "Пока никто не откликнулся. Будьте первым.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(comments, key = { it.id }) { comment ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UserAvatar(
                                avatar = null,
                                name = comment.authorName,
                                size = 30.dp
                            )
                            Spacer(Modifier.width(9.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = comment.authorName,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = formatDateTime(comment.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isAdmin || currentUserId == comment.authorId) {
                                IconButton(
                                    onClick = { onDeleteComment(comment.id) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Удалить комментарий",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = comment.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = onCommentChange,
                    placeholder = { Text("Ваш комментарий") },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor =
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                FilledIconButton(
                    onClick = onSendComment,
                    enabled = commentText.isNotBlank() && !sending,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Отправить",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(tint.copy(alpha = 0.12f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ReportDialog(
    onDismiss: () -> Unit,
    onSend: (String, String?) -> Unit
) {
    val reasons = listOf(
        "FALSE_INFO" to "Недостоверная информация",
        "OBSCENE" to "Неприемлемое содержание",
        "SPAM" to "Реклама или спам",
        "OTHER" to "Другое"
    )
    var selected by remember { mutableStateOf(reasons.first().first) }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Пожаловаться на событие") },
        text = {
            Column {
                reasons.forEach { (code, label) ->
                    TextButton(
                        onClick = { selected = code },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (code == selected) "● $label" else "○ $label",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    placeholder = { Text("Пояснение (для «Другое» обязательно)") },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSend(selected, comment.takeIf { it.isNotBlank() }) }
            ) { Text("Отправить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}