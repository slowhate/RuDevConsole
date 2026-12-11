package com.slowhate.rustoredevconsole.ui.appsettings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.slowhate.rustoredevconsole.AppLinks
import myapps.core.SupportAuthorSection
import myapps.icons.AppIcon
import myapps.icons.IconSwitcher
import com.slowhate.rustoredevconsole.R


data class ProfileUi(val id: String, val name: String, val isActive: Boolean)

@Composable
fun AppSettingsScreen(
    theme: String,
    onThemeChange: (String) -> Unit,
    profiles: List<ProfileUi>,
    busy: Boolean,
    status: String?,
    section: String?,
    onSectionChange: (String?) -> Unit,
    onAddProfile: (name: String, keyId: String, privateKey: String) -> Unit,
    onUpdateProfile: (id: String, name: String, keyId: String, privateKey: String) -> Unit,
    onDeleteProfile: (id: String) -> Unit,
    onSelectProfile: (id: String) -> Unit,
    onBack: () -> Unit,
    notifyModeration: Boolean,
    onNotifyModerationChange: (Boolean) -> Unit,
    onProfilesSync: () -> Unit = {}
) {

    Box(Modifier.fillMaxSize()) {
        SettingsHub(
            notifyModeration = notifyModeration,
            onNotifyModerationChange = onNotifyModerationChange,
            onOpen = { onSectionChange(it) },
            onBack = onBack
        )

        // Активный раздел — верхний слой, наезжает поверх хаба
        AnimatedVisibility(
            visible = section != null,
            enter = slideInHorizontally(initialOffsetX = { it }),
            exit = slideOutHorizontally(targetOffsetX = { it })
        ) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                when (section) {
                    "appearance" -> AppearanceSection(
                        theme = theme,
                        onThemeChange = onThemeChange,
                        onBack = { onSectionChange(null) }
                    )
                    "profiles" -> ProfilesSection(
                        profiles = profiles,
                        busy = busy,
                        status = status,
                        onAddProfile = onAddProfile,
                        onUpdateProfile = onUpdateProfile,
                        onDeleteProfile = onDeleteProfile,
                        onSelectProfile = onSelectProfile,
                        onProfilesSync = onProfilesSync,
                        onBack = { onSectionChange(null) }
                    )
                    "notifications" -> NotificationsSection(
                        notifyModeration = notifyModeration,
                        onNotifyModerationChange = onNotifyModerationChange,
                        onBack = { onSectionChange(null) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsHub(
    notifyModeration: Boolean,
    onNotifyModerationChange: (Boolean) -> Unit,
    onOpen: (String) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle("Настройки", onBack)

        SettingsRow("Оформление") { onOpen("appearance") }
        SettingsRow("Уведомления") { onOpen("notifications") }
        SettingsRow("Профили доступа") { onOpen("profiles") }

        SupportAuthorSection(
            donateUrl = AppLinks.DONATE,
            privacyUrl = AppLinks.PRIVACY
        )
    }
}

@Composable
private fun SectionTitle(text: String, onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
        }
        Text(
            text = text,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
private fun AppearanceSection(
    theme: String,
    onThemeChange: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle("Оформление", onBack)

        Text("Тема", style = MaterialTheme.typography.titleMedium)
        ThemeOptionRow("Системная", theme == "system") { onThemeChange("system") }
        ThemeOptionRow("Светлая", theme == "light") { onThemeChange("light") }
        ThemeOptionRow("Тёмная", theme == "dark") { onThemeChange("dark") }

        Text("Иконка приложения", style = MaterialTheme.typography.titleMedium)

        val appIcons = remember {
            val aliasBase = context.packageName
            listOf(
                AppIcon("A", "Тёмная", "$aliasBase.LauncherStyleA", R.drawable.icon_preview_a),
                AppIcon("B", "Светлая", "$aliasBase.LauncherStyleB", R.drawable.icon_preview_b)
            )
        }
        var selectedIconKey by remember { mutableStateOf(IconSwitcher.getCurrent(context, appIcons).key) }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(appIcons.size) { i ->
                val icon = appIcons[i]
                IconStylePreview(
                    selected = icon.key == selectedIconKey,
                    label = icon.title,
                    iconRes = icon.iconRes,
                    onClick = {
                        selectedIconKey = icon.key
                        IconSwitcher.apply(context, appIcons, icon.key)
                    }
                )
            }
        }
    }
}

@Composable
private fun ThemeOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(text = label, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun IconStylePreview(
    selected: Boolean,
    label: String,
    iconRes: Int,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(16.dp)
                )
                .clickable(onClick = onClick)
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = label,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NotificationsSection(
    notifyModeration: Boolean,
    onNotifyModerationChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle("Уведомления", onBack)

        SettingSwitchRow("Статусы модерации", notifyModeration, onNotifyModerationChange)
        Text(
            text = "Сообщим, когда статус версии изменится — например, пройдёт модерацию.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProfilesSection(
    profiles: List<ProfileUi>,
    busy: Boolean,
    status: String?,
    onAddProfile: (name: String, keyId: String, privateKey: String) -> Unit,
    onUpdateProfile: (id: String, name: String, keyId: String, privateKey: String) -> Unit,
    onDeleteProfile: (id: String) -> Unit,
    onSelectProfile: (id: String) -> Unit,
    onProfilesSync: () -> Unit,
    onBack: () -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    var editId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var keyId by remember { mutableStateOf("") }
    var privateKey by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }


    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionTitle("Профили доступа", onBack)

            if (profiles.isEmpty()) {
                Text("Профилей пока нет.", style = MaterialTheme.typography.bodySmall)
            } else {
                profiles.forEach { p ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { if (!busy) onSelectProfile(p.id) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = p.isActive,
                                onClick = { if (!busy) onSelectProfile(p.id) }
                            )
                            Text(p.name, Modifier.weight(1f))
                            IconButton(onClick = {
                                editId = p.id
                                name = p.name // имя не секрет — подставим, ключи нет
                                keyId = ""
                                privateKey = ""
                                showForm = true
                            }) { Icon(Icons.Default.Edit, contentDescription = "Изменить") }
                            IconButton(onClick = { deleteId = p.id }) {
                                Icon(Icons.Default.Delete, contentDescription = "Удалить")
                            }
                        }
                    }
                }
            }

            if (!showForm) {
                Button(
                    onClick = {
                        editId = null
                        name = ""; keyId = ""; privateKey = ""
                        showForm = true
                    },
                    enabled = !busy
                ) { Text("Добавить профиль") }
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            if (editId == null) "Новый профиль" else "Изменить профиль",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Имя профиля") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = keyId,
                            onValueChange = { keyId = it },
                            label = { Text(if (editId == null) "keyId" else "keyId (пусто — не менять)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = privateKey,
                            onValueChange = { privateKey = it },
                            label = { Text(if (editId == null) "Приватный ключ" else "Приватный ключ (пусто — не менять)") },
                            minLines = 4,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (editId == null) onAddProfile(name, keyId, privateKey)
                                    else onUpdateProfile(editId!!, name, keyId, privateKey)
                                    showForm = false
                                },
                                enabled = !busy && name.isNotBlank() &&
                                        (editId != null || (keyId.isNotBlank() && privateKey.isNotBlank()))
                            ) { Text("Сохранить") }
                            TextButton(onClick = { showForm = false }) { Text("Отмена") }
                        }
                    }
                }
            }

            status?.let {
                Text(
                    it,
                    color = if (it.startsWith("✓")) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
                )
            }
        }

        // Строка — ребёнок Box, чуть приподнята над краем
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(bottom = 16.dp)
        ) {
            SettingsRow("Перенести профили") { onProfilesSync() }
        }
    }

    deleteId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteId = null },
            title = { Text("Удалить профиль?") },
            text = { Text("Ключ потребуется ввести заново, восстановить его нельзя.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteProfile(id)
                    deleteId = null
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { deleteId = null }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = (modifier ?: Modifier).fillMaxWidth()
    ) {
        Text(title, fontSize = 18.sp, modifier = Modifier.weight(1f))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null
        )
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
