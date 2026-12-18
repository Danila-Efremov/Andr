package com.example.book

import android.os.Bundle
import android.content.Intent
import androidx.room.Database
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Room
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
    private var notificationBookTitle by androidx.compose.runtime.mutableStateOf<String?>(null)
    private var notificationBookAuthor by androidx.compose.runtime.mutableStateOf<String?>(null)
    private var notificationFocusRating by androidx.compose.runtime.mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        getSharedPreferences("book_settings", MODE_PRIVATE).edit()
            .putLong("last_opened_at", System.currentTimeMillis()).apply()
        scheduleReadingReminder(this)
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1001)
        consumeNotificationIntent(intent)
        setContent { BookApp(notificationBookTitle, notificationBookAuthor, notificationFocusRating) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeNotificationIntent(intent)
    }

    private fun consumeNotificationIntent(intent: Intent) {
        notificationBookTitle = intent.getStringExtra(EXTRA_BOOK_TITLE)
        notificationBookAuthor = intent.getStringExtra(EXTRA_BOOK_AUTHOR)
        notificationFocusRating = intent.getBooleanExtra(EXTRA_FOCUS_RATING, false)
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

private enum class PersonalRating(val label: String) {
    LIKED("Понравилось"), NEUTRAL("50/50"), DISLIKED("Не понравилось")
}

private data class Book(
    val title: String,
    val author: String,
    val publisher: String = "",
    val year: String = "",
    val genre: String = "",
    val language: String = "Русский",
    val totalPages: Int,
    val readPages: Int,
    val rating: PersonalRating? = null,
    val notes: String = ""
) {
    val status: BookStatus
        get() = when {
            totalPages > 0 && readPages >= totalPages -> BookStatus.FINISHED
            readPages > 0 -> BookStatus.READING
            else -> BookStatus.PLANNED
        }
    val progress: String get() = "Страницы $readPages из $totalPages"
}

@Entity(tableName = "books")
data class BookEntity(
    @androidx.room.PrimaryKey val title: String,
    val author: String,
    val publisher: String = "",
    val year: String = "",
    val genre: String = "",
    val language: String = "Русский",
    val totalPages: Int,
    val readPages: Int,
    val rating: String? = null,
    val notes: String = ""
)

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY title COLLATE NOCASE")
    fun observeAll(): Flow<List<BookEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(book: BookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(books: List<BookEntity>)

    @Query("DELETE FROM books WHERE title IN (:titles)")
    suspend fun deleteByTitles(titles: List<String>)
}

@Database(entities = [BookEntity::class], version = 1, exportSchema = false)
abstract class BookDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
}

private fun Book.toEntity() = BookEntity(title, author, publisher, year, genre, language, totalPages, readPages, rating?.name, notes)
private fun BookEntity.toBook() = Book(title, author, publisher, year, genre, language, totalPages, readPages, rating?.let { runCatching { PersonalRating.valueOf(it) }.getOrNull() }, notes)

private fun Book.encode(): String = listOf(title, author, publisher, year, genre, language, totalPages.toString(), readPages.toString(), rating?.name.orEmpty(), notes).joinToString("\u001f")
private fun decodeBook(value: String): Book? {
    val parts = value.split("\u001f")
    return when {
        parts.size >= 10 -> runCatching { Book(parts[0], parts[1], parts[2], parts[3], parts[4], parts[5], parts[6].toInt(), parts[7].toInt(), parts[8].ifBlank { null }?.let(PersonalRating::valueOf), parts.drop(9).joinToString("\u001f")) }.getOrNull()
        parts.size == 4 -> runCatching { Book(parts[0], parts[1], totalPages = parts[2].toInt(), readPages = parts[3].toInt()) }.getOrNull()
            ?: runCatching {
                val legacyStatus = BookStatus.valueOf(parts[2])
                val legacyPercent = Regex("(\\d+)%").find(parts[3])?.groupValues?.get(1)?.toIntOrNull() ?: if (legacyStatus == BookStatus.FINISHED) 100 else 0
                Book(parts[0], parts[1], totalPages = 100, readPages = legacyPercent.coerceIn(0, 100))
            }.getOrNull()
        else -> null
    }
}

private val sampleBooks = listOf(
    Book("Мастер и Маргарита", "Михаил Булгаков", totalPages = 480, readPages = 202),
    Book("Атомные привычки", "Джеймс Клир", totalPages = 320, readPages = 320),
    Book("Властелин колец", "Дж. Р. Р. Толкин", totalPages = 1000, readPages = 0),
    Book("Три товарища", "Эрих Мария Ремарк", totalPages = 350, readPages = 63),
    Book("Дюна", "Фрэнк Герберт", totalPages = 540, readPages = 0)
)

@Composable
fun BookApp(openBookTitle: String? = null, openBookAuthor: String? = null, focusRating: Boolean = false) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("book_settings", android.content.Context.MODE_PRIVATE) }
    val database = remember { Room.databaseBuilder(context, BookDatabase::class.java, "books.db").build() }
    val dao = remember { database.bookDao() }
    val roomBooks by dao.observeAll().collectAsStateWithLifecycle(emptyList())
    LaunchedEffect(Unit) {
        if (!preferences.getBoolean("room_seeded", false)) {
            val legacyBooks = preferences.getStringSet("books", emptySet()).orEmpty().mapNotNull(::decodeBook)
            dao.upsertAll(if (legacyBooks.isNotEmpty()) legacyBooks.map(Book::toEntity) else sampleBooks.map(Book::toEntity))
            preferences.edit().putBoolean("room_seeded", true).apply()
        }
    }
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
                    AppDestination.LIBRARY -> LibraryScreen(dao, roomBooks.map(BookEntity::toBook), selectedBooks, deleteRequested, openBookTitle, openBookAuthor, focusRating) { deleteRequested = false }
                    AppDestination.EMPTY -> EmptyScreen()
                    AppDestination.SETTINGS -> SettingsScreen(appTheme, appLanguage, { appTheme = it }, { appLanguage = it })
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryScreen(dao: BookDao, savedBooks: List<Book>, selectedBooks: MutableList<String>, deleteRequested: Boolean, openBookTitle: String? = null, openBookAuthor: String? = null, focusRating: Boolean = false, onDeleteHandled: () -> Unit) {
    val notificationContext = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var selectedStatus by rememberSaveable { mutableStateOf(BookStatus.ALL) }
    var selectedBook by rememberSaveable { mutableStateOf<Book?>(null) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var pendingNotificationBookTitle by rememberSaveable { mutableStateOf(openBookTitle) }
    var pendingNotificationBookAuthor by rememberSaveable { mutableStateOf(openBookAuthor) }
    val books = remember {
        mutableStateListOf<Book>().apply {
            addAll(savedBooks.sortedBy { it.title.lowercase() })
        }
    }
    LaunchedEffect(savedBooks) {
        books.clear()
        books.addAll(savedBooks.sortedBy { it.title.lowercase() })
        selectedBook = selectedBook?.let { current -> books.firstOrNull { it.title == current.title } }
    }
    LaunchedEffect(pendingNotificationBookTitle, pendingNotificationBookAuthor, savedBooks) {
        val title = pendingNotificationBookTitle ?: return@LaunchedEffect
        val target = savedBooks.firstOrNull {
            it.title == title && (pendingNotificationBookAuthor.isNullOrBlank() || it.author == pendingNotificationBookAuthor)
        }
        // Room emits an empty list first while opening the database. Do not
        // consume the one-shot notification intent until its book is present;
        // otherwise the click is lost before the expanded details can open.
        if (target != null) {
            selectedBook = target
            pendingNotificationBookTitle = null
            pendingNotificationBookAuthor = null
        }
    }
    val selectionMode = selectedBooks.isNotEmpty()
    LaunchedEffect(deleteRequested) {
        if (deleteRequested) {
            // Consume the one-shot command before changing the list. This
            // prevents the command from firing again after navigation.
            onDeleteHandled()
            // Snapshot the selection before clearing the UI state. The
            // coroutine may start after selectedBooks.clear(); reading the
            // mutable list inside it would then submit an empty DELETE query.
            val titlesToDelete = selectedBooks.toList()
            // Completion notifications are scoped to a book's current
            // lifetime in the library. Forget the marker when the book is
            // deleted, so adding the same title/author again can notify after
            // it reaches the final page again.
            val settings = notificationContext.getSharedPreferences("book_settings", android.content.Context.MODE_PRIVATE)
            val editor = settings.edit()
            titlesToDelete.forEach { title ->
                books.firstOrNull { it.title == title }?.let { book ->
                    editor.remove("completion_notified_${book.title}\u001f${book.author}")
                }
            }
            editor.apply()
            books.removeAll { it.title in titlesToDelete }
            scope.launch { dao.deleteByTitles(titlesToDelete) }
            selectedBooks.clear()
        }
    }

    if (selectedBook != null) {
        BookDetailsScreen(
            book = selectedBook!!,
            onBack = { selectedBook = null },
            onReadPagesChanged = { readPages ->
                val index = books.indexOfFirst { it.title == selectedBook!!.title }
                if (index >= 0) {
                    val previous = books[index]
                    books[index] = previous.copy(readPages = readPages)
                    scope.launch { dao.upsert(books[index].toEntity()) }
                    if (previous.readPages < previous.totalPages && readPages >= previous.totalPages) {
                        val key = "completion_notified_${previous.title}\u001f${previous.author}"
                        val settings = notificationContext.getSharedPreferences("book_settings", android.content.Context.MODE_PRIVATE)
                        if (!settings.getBoolean(key, false)) {
                            showBookCompletedNotification(notificationContext, previous.title, previous.author)
                            settings.edit().putBoolean(key, true).apply()
                        }
                    }
                    selectedBook = books[index]
                }
            },
            onBookChanged = { updatedBook ->
                val index = books.indexOfFirst { it.title == selectedBook!!.title }
                if (index >= 0) {
                    books[index] = updatedBook
                    scope.launch { dao.upsert(updatedBook.toEntity()) }
                    selectedBook = updatedBook
                }
            }
        )
        return
    }

    val filteredBooks = books.filter { book ->
        (selectedStatus == BookStatus.ALL || book.status == selectedStatus) &&
            (query.isBlank() || book.title.contains(query, true) || book.author.contains(query, true))
    }.sortedBy { it.title.lowercase() }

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
            onAdd = { title, author, totalPages ->
                books.add(Book(title, author, totalPages = totalPages, readPages = 0))
                books.sortBy { it.title.lowercase() }
                scope.launch { dao.upsert(books.first { it.title == title }.toEntity()) }
                selectedStatus = BookStatus.ALL
                query = ""
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddBookDialog(onDismiss: () -> Unit, onAdd: (String, String, Int) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var author by rememberSaveable { mutableStateOf("") }
    var totalPagesText by rememberSaveable { mutableStateOf("") }
    val totalPages = totalPagesText.toIntOrNull()
    val canAdd = title.trim().isNotEmpty() && author.trim().isNotEmpty() && totalPages != null && totalPages > 0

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
                OutlinedTextField(
                    value = totalPagesText,
                    onValueChange = { totalPagesText = it.filter(Char::isDigit) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Количество страниц") }
                )
            }
        },
        confirmButton = {
            TextButton(enabled = canAdd, onClick = { onAdd(title.trim(), author.trim(), totalPages!!) }) {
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
private fun BookDetailsScreen(book: Book, onBack: () -> Unit, onReadPagesChanged: (Int) -> Unit, onBookChanged: (Book) -> Unit) {
    var readPages by rememberSaveable(book.title) { mutableStateOf(book.readPages) }
    var rating by rememberSaveable(book.title) { mutableStateOf(book.rating) }
    var notes by rememberSaveable(book.title) { mutableStateOf(book.notes) }
    var showPageWheel by rememberSaveable { mutableStateOf(false) }
    var showEditDialog by rememberSaveable { mutableStateOf(false) }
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
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("←", fontSize = 48.sp, modifier = Modifier.offset(y = (-20).dp))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { showEditDialog = true }, modifier = Modifier.size(48.dp)) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✎", fontSize = 28.sp, modifier = Modifier.rotate(100f))
                        }
                    }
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
                    Column(
                        modifier = Modifier.fillMaxWidth().clickable { showPageWheel = true }
                    ) {
                        LinearProgressIndicator(
                            progress = { progressValue(book.copy(readPages = readPages)) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Нажмите на полоску, чтобы изменить прогресс",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$readPages из ${book.totalPages} страниц", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(progressPercent(book.copy(readPages = readPages)), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(28.dp))
                    Text("О книге", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text("Издательство: ${book.publisher.ifBlank { "—" }}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Год: ${book.year.ifBlank { "—" }}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Жанр: ${book.genre.ifBlank { "—" }}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Язык: ${book.language.ifBlank { "—" }}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                     Spacer(Modifier.height(14.dp))
                     Text("Личная оценка", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                     Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                         PersonalRating.entries.forEach { option ->
                             FilterChip(
                                 selected = rating == option,
                                 onClick = {
                                     rating = option
                                     onBookChanged(book.copy(readPages = readPages, rating = option, notes = notes))
                                 },
                                 label = { Text(option.label) }
                             )
                         }
                     }
                     Spacer(Modifier.height(14.dp))
                     Text("Заметки", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                     OutlinedTextField(
                         value = notes,
                         onValueChange = {
                             notes = it
                             onBookChanged(book.copy(readPages = readPages, rating = rating, notes = it))
                         },
                         placeholder = { Text("Нет заметок") },
                         minLines = 3,
                         modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                     )
                }
            }
        }
    }

    if (showPageWheel) {
        var pickerPage by remember { mutableStateOf(readPages) }
        AlertDialog(
            onDismissRequest = { showPageWheel = false },
            title = { Text("Прогресс чтения") },
            text = {
                PageWheelPicker(
                    currentPage = pickerPage,
                    totalPages = book.totalPages,
                    onPageChanged = { pickerPage = it }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    readPages = pickerPage
                    onReadPagesChanged(pickerPage)
                    showPageWheel = false
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { showPageWheel = false }) { Text("Отмена") }
            }
        )
    }
    if (showEditDialog) {
        EditBookDialog(
            book = book,
            onDismiss = { showEditDialog = false },
            onSave = { updatedBook ->
                onBookChanged(updatedBook)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun PageWheelPicker(currentPage: Int, totalPages: Int, onPageChanged: (Int) -> Unit) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = currentPage.coerceIn(0, totalPages))
    val pageRange = 0..totalPages

    LaunchedEffect(state.firstVisibleItemIndex) {
        val centeredPage = state.firstVisibleItemIndex.coerceIn(0, totalPages)
        if (centeredPage != currentPage) onPageChanged(centeredPage)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text("Прочитано страниц", fontWeight = FontWeight.SemiBold)
        Box(
            modifier = Modifier.fillMaxWidth().height(168.dp),
            contentAlignment = Alignment.Center
        ) {
            LazyColumn(
                state = state,
                modifier = Modifier.fillMaxWidth().height(168.dp),
                contentPadding = PaddingValues(vertical = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(pageRange.toList()) { page ->
                    val selected = page == currentPage
                    Box(
                        modifier = Modifier.fillMaxWidth().height(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = page.toString(),
                            fontSize = if (selected) 25.sp else 18.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Box(
                modifier = Modifier.fillMaxWidth().height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
            )
        }
        Text("из $totalPages страниц", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EditBookDialog(book: Book, onDismiss: () -> Unit, onSave: (Book) -> Unit) {
    var title by rememberSaveable { mutableStateOf(book.title) }
    var author by rememberSaveable { mutableStateOf(book.author) }
    var publisher by rememberSaveable { mutableStateOf(book.publisher) }
    var year by rememberSaveable { mutableStateOf(book.year) }
    var genre by rememberSaveable { mutableStateOf(book.genre) }
    var language by rememberSaveable { mutableStateOf(book.language) }
    var totalPages by rememberSaveable { mutableStateOf(book.totalPages.toString()) }
    val pageCount = totalPages.toIntOrNull()
    val canSave = title.isNotBlank() && author.isNotBlank() && pageCount != null && pageCount > 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Редактировать книгу") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(420.dp)) {
                item { EditField("Название", title) { title = it } }
                item { EditField("Автор", author) { author = it } }
                item { EditField("Издательство", publisher) { publisher = it } }
                item { EditField("Год", year, KeyboardType.Number) { year = it.filter(Char::isDigit) } }
                item { EditField("Жанр", genre) { genre = it } }
                item { EditField("Язык", language) { language = it } }
                item { EditField("Количество страниц", totalPages, KeyboardType.Number) { totalPages = it.filter(Char::isDigit) } }
            }
        },
        confirmButton = {
            TextButton(enabled = canSave, onClick = {
                onSave(book.copy(title = title.trim(), author = author.trim(), publisher = publisher.trim(), year = year.trim(), genre = genre.trim(), language = language.trim(), totalPages = pageCount!!, readPages = book.readPages.coerceAtMost(pageCount)))
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun EditField(label: String, value: String, keyboardType: KeyboardType = KeyboardType.Text, onValueChange: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = onValueChange, label = { Text(label) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = keyboardType), modifier = Modifier.fillMaxWidth())
}

private fun progressValue(book: Book): Float =
    if (book.totalPages <= 0) 0f else (book.readPages.toFloat() / book.totalPages).coerceIn(0f, 1f)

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
