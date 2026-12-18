package com.example.book

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.book.ui.theme.BookTheme

private enum class AppTheme { LIGHT, DARK, SYSTEM }
private enum class AppLanguage { RUSSIAN, ENGLISH, GERMAN, SYSTEM }
private val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.RUSSIAN }

private fun tr(key: String, language: AppLanguage): String = when (language) {
    AppLanguage.ENGLISH -> mapOf("library" to "Library", "empty" to "Statistics", "settings" to "Settings", "myLibrary" to "My library", "subtitle" to "Books you want to return to", "search" to "Search books", "myBooks" to "My books", "theme" to "Theme", "language" to "Language")[key] ?: key
    AppLanguage.GERMAN -> mapOf("library" to "Bibliothek", "empty" to "Statistik", "settings" to "Einstellungen", "myLibrary" to "Meine Bibliothek", "subtitle" to "Bücher, zu denen man zurückkehren möchte", "search" to "Bücher suchen", "myBooks" to "Meine Bücher", "theme" to "Darstellung", "language" to "Sprache")[key] ?: key
    else -> mapOf("library" to "Библиотека", "empty" to "Статистика", "settings" to "Настройки", "myLibrary" to "Моя библиотека", "subtitle" to "Книги, к которым хочется возвращаться", "search" to "Поиск книг", "myBooks" to "Мои книги", "theme" to "Тема", "language" to "Язык")[key] ?: key
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { BookApp() }
    }
}

private enum class AppDestination(val icon: Int) {
    LIBRARY(R.drawable.ic_book),
    EMPTY(R.drawable.ic_favorite),
    SETTINGS(R.drawable.ic_settings)
}

private enum class BookStatus(val label: String) {
    ALL("Все"), READING("Читаю"), PLANNED("В планах"), FINISHED("Прочитано")
}

private data class Book(val title: String, val author: String, val status: BookStatus, val progress: String)

private fun Book.encode(): String = listOf(title, author, status.name, progress).joinToString("\u001f")
private fun decodeBook(value: String): Book? = value.split("\u001f").takeIf { it.size == 4 }?.let {
    runCatching { Book(it[0], it[1], BookStatus.valueOf(it[2]), it[3]) }.getOrNull()
}

private val sampleBooks = listOf(
    Book("Мастер и Маргарита", "Михаил Булгаков", BookStatus.READING, "Глава 12 · 42%"),
    Book("Атомные привычки", "Джеймс Клир", BookStatus.FINISHED, "Прочитано вчера"),
    Book("Властелин колец", "Дж. Р. Р. Толкин", BookStatus.PLANNED, "Добавлено 12 декабря"),
    Book("Три товарища", "Эрих Мария Ремарк", BookStatus.READING, "Страница 86 · 18%"),
    Book("Дюна", "Фрэнк Герберт", BookStatus.PLANNED, "Добавлено 8 декабря")
)

@Composable
fun BookApp() {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("book_settings", android.content.Context.MODE_PRIVATE) }
    val savedBooks = remember { preferences.getStringSet("books", emptySet()).orEmpty().mapNotNull(::decodeBook) }
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.LIBRARY) }
    var appTheme by remember { mutableStateOf(preferences.getString("theme", AppTheme.SYSTEM.name)!!.let(AppTheme::valueOf)) }
    var appLanguage by remember { mutableStateOf(preferences.getString("language", AppLanguage.RUSSIAN.name)!!.let(AppLanguage::valueOf)) }
    val selectedBooks = remember { mutableStateListOf<String>() }
    var deleteRequested by remember { mutableStateOf(false) }
    LaunchedEffect(appTheme) { preferences.edit().putString("theme", appTheme.name).apply() }
    LaunchedEffect(appLanguage) { preferences.edit().putString("language", appLanguage.name).apply() }
    val darkTheme = when (appTheme) { AppTheme.LIGHT -> false; AppTheme.DARK -> true; AppTheme.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme() }

    BookTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(LocalAppLanguage provides appLanguage) {
            NavigationSuiteScaffold(
                navigationSuiteItems = {
                    if (selectedBooks.isNotEmpty()) {
                        item(
                            icon = { Icon(painterResource(R.drawable.ic_delete), "Удалить", modifier = Modifier.size(24.dp)) },
                            label = { Text("Удалить") },
                            selected = false,
                            onClick = { deleteRequested = true }
                        )
                    } else {
                        AppDestination.entries.forEach { destination ->
                            val label = when (destination) { AppDestination.LIBRARY -> tr("library", appLanguage); AppDestination.EMPTY -> tr("empty", appLanguage); AppDestination.SETTINGS -> tr("settings", appLanguage) }
                            item(
                                icon = { Icon(painterResource(destination.icon), label, modifier = Modifier.size(24.dp)) },
                                label = { Text(label) },
                                selected = destination == currentDestination,
                                onClick = { currentDestination = destination }
                            )
                        }
                    }
                }
            ) {
                when (currentDestination) {
                    AppDestination.LIBRARY -> LibraryScreen(preferences, savedBooks, selectedBooks, deleteRequested) { deleteRequested = false }
                    AppDestination.EMPTY -> EmptyScreen()
                    AppDestination.SETTINGS -> SettingsScreen(appTheme, appLanguage, { appTheme = it }, { appLanguage = it })
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryScreen(preferences: android.content.SharedPreferences, savedBooks: List<Book>, selectedBooks: MutableList<String>, deleteRequested: Boolean, onDeleteHandled: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedStatus by rememberSaveable { mutableStateOf(BookStatus.ALL) }
    var selectedBook by rememberSaveable { mutableStateOf<Book?>(null) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    val books = remember { mutableStateListOf<Book>().apply { addAll(if (preferences.contains("books")) savedBooks else sampleBooks) } }
    val selectionMode = selectedBooks.isNotEmpty()
    LaunchedEffect(deleteRequested) {
        if (deleteRequested) {
            // Consume the one-shot command before changing the list. This
            // prevents the command from firing again after navigation.
            onDeleteHandled()
            books.removeAll { it.title in selectedBooks }
            preferences.edit().putStringSet("books", books.map(Book::encode).toSet()).apply()
            selectedBooks.clear()
        }
    }

    if (selectedBook != null) {
        BookDetailsScreen(selectedBook!!, onBack = { selectedBook = null })
        return
    }

    val filteredBooks = books.filter { book ->
        (selectedStatus == BookStatus.ALL || book.status == selectedStatus) &&
            (query.isBlank() || book.title.contains(query, true) || book.author.contains(query, true))
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        floatingActionButton = {
            if (!selectionMode) FloatingActionButton(onClick = { showAddDialog = true }) {
                Text("+", fontSize = 32.sp, fontWeight = FontWeight.Light)
            }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 20.dp)) {
            val language = LocalAppLanguage.current
            if (selectionMode) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { selectedBooks.clear() }) { Text("×", fontSize = 32.sp) }
                    Text("Выбрано ${selectedBooks.size}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
            } else {
                Text(tr("myLibrary", language), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(tr("subtitle", language), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                placeholder = { Text(tr("search", language)) },
                leadingIcon = { Text("⌕", fontSize = 28.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                trailingIcon = if (query.isNotEmpty()) {
                    { IconButton(onClick = { query = "" }) { Text("×", fontSize = 22.sp) } }
                } else null
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                BookStatus.entries.forEach { status ->
                    FilterChip(
                        onClick = { selectedStatus = status },
                        label = { Text(status.label) },
                        selected = selectedStatus == status,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(tr("myBooks", language), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredBooks) { book ->
                    BookCard(
                        book = book,
                        selected = book.title in selectedBooks,
                        onClick = {
                            if (selectionMode) {
                                if (book.title in selectedBooks) selectedBooks.remove(book.title) else selectedBooks.add(book.title)
                            } else selectedBook = book
                        },
                    onLongClick = {
                        if (book.title !in selectedBooks) selectedBooks.add(book.title)
                    }
                    )
                }
                if (filteredBooks.isEmpty()) item { EmptySearchResult() }
            }
        }
    }

    if (showAddDialog) {
        AddBookDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { title, author, status ->
                books.add(Book(title, author, status, "Добавлено только что"))
                preferences.edit().putStringSet("books", books.map(Book::encode).toSet()).apply()
                selectedStatus = BookStatus.ALL
                query = ""
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddBookDialog(onDismiss: () -> Unit, onAdd: (String, String, BookStatus) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var author by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf(BookStatus.PLANNED) }
    val canAdd = title.trim().isNotEmpty() && author.trim().isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить книгу") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth(),
                    label = { Text("Название") }
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Автор") }
                )
                Text("Статус", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(BookStatus.READING, BookStatus.PLANNED, BookStatus.FINISHED).forEach { option ->
                        FilterChip(
                            selected = status == option,
                            onClick = { status = option },
                            label = { Text(option.label, fontSize = 11.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = canAdd, onClick = { onAdd(title.trim(), author.trim(), status) }) {
                Text("Добавить")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun BookCard(book: Book, selected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).combinedClickable(onClick = onClick, onLongClick = onLongClick),
        // Selected cards use only a contrasting surface, matching the reference
        // without an outline around the card.
        color = if (selected) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surface
        },
        tonalElevation = if (selected) 8.dp else 1.dp
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(width = 54.dp, height = 76.dp).clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) { Text("📖", fontSize = 24.sp) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(book.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(book.author, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Text(book.progress, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
            }
            Text("›", fontSize = 30.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BookDetailsScreen(book: Book, onBack: () -> Unit) {
    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onBack) { Text("←", fontSize = 48.sp) }
                }
            }
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(210.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) { Text("📖", fontSize = 72.sp) }
                    Spacer(Modifier.height(22.dp))
                    Text(book.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(book.author, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(18.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            book.status.label,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(26.dp))
                    Text("Прогресс чтения", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progressValue(book) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(book.progress, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(progressPercent(book), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(28.dp))
                    Text("О книге", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Книга добавлена в вашу библиотеку. Здесь можно будет хранить заметки, оценку и дополнительные сведения.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 22.sp
                    )
                }
            }
        }
    }
}

private fun progressValue(book: Book): Float = when (book.status) {
    BookStatus.FINISHED -> 1f
    BookStatus.READING -> if (book.progress.contains("42")) .42f else .18f
    BookStatus.PLANNED, BookStatus.ALL -> 0f
}

private fun progressPercent(book: Book): String = "${(progressValue(book) * 100).toInt()}%"

@Composable
private fun EmptyScreen() {
    Scaffold { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            Text("Здесь пока ничего нет", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsScreen(theme: AppTheme, language: AppLanguage, onThemeChange: (AppTheme) -> Unit, onLanguageChange: (AppLanguage) -> Unit) {
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
            val currentLanguage = LocalAppLanguage.current
            Text(tr("settings", currentLanguage), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            SettingGroup(tr("theme", currentLanguage), listOf("Светлая" to AppTheme.LIGHT.name, "Тёмная" to AppTheme.DARK.name, "Системная" to AppTheme.SYSTEM.name), theme.name) { value -> onThemeChange(AppTheme.valueOf(value)) }
            Spacer(Modifier.height(24.dp))
            SettingGroup(tr("language", currentLanguage), listOf("Русский" to AppLanguage.RUSSIAN.name, "English" to AppLanguage.ENGLISH.name, "Deutsch" to AppLanguage.GERMAN.name, "Язык системы" to AppLanguage.SYSTEM.name), language.name) { value -> onLanguageChange(AppLanguage.valueOf(value)) }
        }
    }
}

@Composable
private fun SettingGroup(title: String, options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    var expanded by rememberSaveable(title) { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.second == selected }?.first.orEmpty()

    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(8.dp))
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth(),
            trailingIcon = { Text(if (expanded) "︿" else "﹀", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
        )
        // TextField consumes pointer events internally, so place a transparent
        // clickable layer above it to reliably open the menu on every device.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { expanded = !expanded }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth()
        ) {
            options.forEach { (label, value) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        onSelect(value)
                        expanded = false
                    },
                    trailingIcon = if (selected == value) {
                        { Text("✓", color = MaterialTheme.colorScheme.primary) }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun EmptySearchResult() {
    Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Книги не найдены", style = MaterialTheme.typography.titleMedium)
        Text("Попробуйте изменить запрос или фильтр", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Preview(showBackground = true)
@Composable
private fun BookAppPreview() { BookTheme { BookApp() } }
