package com.example.book

import android.os.Bundle
import android.content.Intent
import android.content.Context
import android.content.res.Configuration
import android.content.ContentValues
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import androidx.room.Database
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.produceState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.book.ui.theme.BookTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private enum class AppTheme { LIGHT, DARK }
private enum class AppLanguage { RUSSIAN, ENGLISH, GERMAN, SYSTEM }
private val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.RUSSIAN }
private lateinit var resourceContext: Context
private val stringIds = mapOf(
    "library" to R.string.library, "empty" to R.string.empty, "welcomeMessage" to R.string.welcome_message,
    "settings" to R.string.settings, "myLibrary" to R.string.my_library, "subtitle" to R.string.subtitle,
    "search" to R.string.search, "myBooks" to R.string.my_books, "theme" to R.string.theme, "language" to R.string.language,
    "delete" to R.string.delete, "selected" to R.string.selected, "addBook" to R.string.add_book, "title" to R.string.title,
    "author" to R.string.author, "pages" to R.string.pages, "add" to R.string.add, "cancel" to R.string.cancel,
    "cover" to R.string.cover, "choosePhoto" to R.string.choose_photo, "takePhoto" to R.string.take_photo,
    "removePhoto" to R.string.remove_photo, "changeCover" to R.string.change_cover, "photoHint" to R.string.photo_hint,
    "photoExists" to R.string.photo_exists, "readingProgress" to R.string.reading_progress, "tapProgress" to R.string.tap_progress,
    "pagesOf" to R.string.pages_of, "aboutBook" to R.string.about_book, "publisher" to R.string.publisher, "year" to R.string.year,
    "genre" to R.string.genre, "bookLanguage" to R.string.book_language, "personalRating" to R.string.personal_rating,
    "notes" to R.string.notes, "noNotes" to R.string.no_notes, "readPages" to R.string.read_pages, "save" to R.string.save,
    "editBook" to R.string.edit_book, "nothing" to R.string.nothing, "notFound" to R.string.not_found, "tryAgain" to R.string.try_again,
    "all" to R.string.all, "reading" to R.string.reading, "planned" to R.string.planned, "finished" to R.string.finished,
    "liked" to R.string.liked, "neutral" to R.string.neutral, "disliked" to R.string.disliked, "systemLanguage" to R.string.system_language,
    "emptyLibrary" to R.string.nothing, "notFoundHint" to R.string.try_again, "languageRussian" to R.string.language_russian, "languageEnglish" to R.string.language_english, "languageGerman" to R.string.language_german, "valueNotSet" to R.string.value_not_set, "statusAll" to R.string.all, "statusReading" to R.string.reading, "statusPlanned" to R.string.planned, "statusFinished" to R.string.finished, "ratingLiked" to R.string.liked, "ratingNeutral" to R.string.neutral, "ratingDisliked" to R.string.disliked, "pagesProgress" to R.string.pages_progress
)
private fun tr(key: String, language: AppLanguage): String {
    val id = stringIds[key] ?: return key
    val locale = when (effectiveLanguage(language)) { AppLanguage.ENGLISH -> "en"; AppLanguage.GERMAN -> "de"; else -> "ru" }
    val config = Configuration(resourceContext.resources.configuration).apply { setLocale(Locale(locale)) }
    return resourceContext.createConfigurationContext(config).getString(id)
}

private fun effectiveLanguage(language: AppLanguage): AppLanguage = if (language != AppLanguage.SYSTEM) language else when (Locale.getDefault().language) {
    "en" -> AppLanguage.ENGLISH
    "de" -> AppLanguage.GERMAN
    else -> AppLanguage.RUSSIAN
}

private fun bookLanguage(language: AppLanguage): String = when (effectiveLanguage(language)) {
    AppLanguage.ENGLISH -> tr("languageEnglish", language)
    AppLanguage.GERMAN -> tr("languageGerman", language)
    else -> tr("languageRussian", language)
}

class MainActivity : ComponentActivity() {
    private var notificationBookTitle by androidx.compose.runtime.mutableStateOf<String?>(null)
    private var notificationBookAuthor by androidx.compose.runtime.mutableStateOf<String?>(null)
    private var notificationFocusRating by androidx.compose.runtime.mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        resourceContext = this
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
        val title = intent.getStringExtra(EXTRA_BOOK_TITLE)
        notificationBookTitle = title?.takeIf { it.isNotBlank() }
        notificationBookAuthor = intent.getStringExtra(EXTRA_BOOK_AUTHOR)?.takeIf { it.isNotBlank() }
        notificationFocusRating = intent.getBooleanExtra(EXTRA_FOCUS_RATING, false) && !title.isNullOrBlank()
    }
}

private enum class AppDestination(val icon: Int) {
    LIBRARY(R.drawable.ic_book),
    EMPTY(R.drawable.ic_favorite),
    SETTINGS(R.drawable.ic_settings)
}

private enum class BookStatus(val key: String) {
    ALL("statusAll"), READING("statusReading"), PLANNED("statusPlanned"), FINISHED("statusFinished")
}

private enum class PersonalRating(val key: String) {
    LIKED("ratingLiked"), NEUTRAL("ratingNeutral"), DISLIKED("ratingDisliked")
}

private data class Book(
    val title: String,
    val author: String,
    val publisher: String = "",
    val year: String = "",
    val genre: String = "",
    val language: String = "",
    val totalPages: Int,
    val readPages: Int,
    val rating: PersonalRating? = null,
    val notes: String = "",
    val coverUri: String = ""
) {
    val status: BookStatus
        get() = when {
            totalPages > 0 && readPages >= totalPages -> BookStatus.FINISHED
            readPages > 0 -> BookStatus.READING
            else -> BookStatus.PLANNED
        }
    fun progress(language: AppLanguage): String = tr("pagesProgress", language)
        .replaceFirst("%1\$s", readPages.toString())
        .replaceFirst("%2\$s", totalPages.toString())
}

@Entity(tableName = "books", primaryKeys = ["title", "author"])
data class BookEntity(
    val title: String,
    val author: String,
    val publisher: String = "",
    val year: String = "",
    val genre: String = "",
    val language: String = "",
    val totalPages: Int,
    val readPages: Int,
    val rating: String? = null,
    val notes: String = "",
    val coverUri: String = ""
)

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY title COLLATE NOCASE")
    fun observeAll(): Flow<List<BookEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(book: BookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(books: List<BookEntity>)

    @Query("DELETE FROM books WHERE title = :title AND author = :author")
    suspend fun deleteByKey(title: String, author: String)
}

@Database(entities = [BookEntity::class], version = 3, exportSchema = false)
abstract class BookDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS books_new (title TEXT NOT NULL, author TEXT NOT NULL, publisher TEXT NOT NULL, year TEXT NOT NULL, genre TEXT NOT NULL, language TEXT NOT NULL, totalPages INTEGER NOT NULL, readPages INTEGER NOT NULL, rating TEXT, notes TEXT NOT NULL, coverUri TEXT NOT NULL, PRIMARY KEY(title, author))")
        db.execSQL("INSERT OR REPLACE INTO books_new SELECT title, author, publisher, year, genre, language, totalPages, readPages, rating, notes, coverUri FROM books")
        db.execSQL("DROP TABLE books")
        db.execSQL("ALTER TABLE books_new RENAME TO books")
    }
}

private fun Book.toEntity() = BookEntity(title, author, publisher, year, genre, language, totalPages, readPages, rating?.name, notes, coverUri)
private fun BookEntity.toBook() = Book(title, author, publisher, year, genre, language, totalPages, readPages, rating?.let { runCatching { PersonalRating.valueOf(it) }.getOrNull() }, notes, coverUri)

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

@Composable
fun BookApp(openBookTitle: String? = null, openBookAuthor: String? = null, focusRating: Boolean = false) {
    val context = LocalContext.current
    resourceContext = context
    val preferences = remember { context.getSharedPreferences("book_settings", android.content.Context.MODE_PRIVATE) }
    val database = remember {
        Room.databaseBuilder(context, BookDatabase::class.java, "books.db")
            .addMigrations(MIGRATION_2_3)
            .build()
    }
    val dao = remember { database.bookDao() }
    val roomBooks by dao.observeAll().collectAsStateWithLifecycle(emptyList())
    var pendingNotificationTitle by remember { mutableStateOf(openBookTitle) }
    var pendingNotificationAuthor by remember { mutableStateOf(openBookAuthor) }
    var pendingNotificationFocus by remember { mutableStateOf(focusRating) }
    LaunchedEffect(openBookTitle, openBookAuthor, focusRating) {
        pendingNotificationTitle = openBookTitle
        pendingNotificationAuthor = openBookAuthor
        pendingNotificationFocus = focusRating
    }
    LaunchedEffect(Unit) {
        if (!preferences.getBoolean("room_seeded", false)) {
                val legacyBooks = preferences.getStringSet("books", emptySet()).orEmpty().mapNotNull(::decodeBook)
            if (legacyBooks.isNotEmpty()) {
                dao.upsertAll(legacyBooks.distinctBy { it.title to it.author }.map(Book::toEntity))
            }
            preferences.edit().putBoolean("room_seeded", true).apply()
        }
    }
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.LIBRARY) }
    LaunchedEffect(pendingNotificationTitle) { if (!pendingNotificationTitle.isNullOrBlank()) currentDestination = AppDestination.LIBRARY }
    // On the first launch, take a one-time snapshot of the device theme. After
    // that the app stores only LIGHT or DARK and no longer exposes a system
    // option in Settings.
    val systemDarkTheme = androidx.compose.foundation.isSystemInDarkTheme()
    var appTheme by remember {
        mutableStateOf(
            preferences.getString("theme", null)?.let { value ->
                runCatching { AppTheme.valueOf(value) }.getOrNull()
            } ?: if (systemDarkTheme) AppTheme.DARK else AppTheme.LIGHT
        )
    }
    var appLanguage by remember { mutableStateOf(preferences.getString("language", AppLanguage.RUSSIAN.name)!!.let(AppLanguage::valueOf)) }
    // Hoisted so changing tabs does not lose the expanded detail screen.
    var expandedBookKey by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedBooks = remember { mutableStateListOf<String>() }
    var deleteRequested by remember { mutableStateOf(false) }
    LaunchedEffect(appTheme) { preferences.edit().putString("theme", appTheme.name).apply() }
    LaunchedEffect(appLanguage) { preferences.edit().putString("language", appLanguage.name).apply() }
    val darkTheme = appTheme == AppTheme.DARK

    BookTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(LocalAppLanguage provides appLanguage) {
            NavigationSuiteScaffold(
                navigationSuiteItems = {
                    if (selectedBooks.isNotEmpty()) {
                        item(
                            icon = { Icon(painterResource(R.drawable.ic_delete), tr("delete", appLanguage), modifier = Modifier.size(24.dp)) },
                            label = { Text(tr("delete", appLanguage)) },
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
                    AppDestination.LIBRARY -> LibraryScreen(
                        dao = dao,
                        savedBooks = roomBooks.map(BookEntity::toBook),
                        selectedBooks = selectedBooks,
                        deleteRequested = deleteRequested,
                        openBookTitle = pendingNotificationTitle,
                        openBookAuthor = pendingNotificationAuthor,
                        focusRating = pendingNotificationFocus,
                        expandedBookKey = expandedBookKey,
                        onExpandedBookKeyChange = { expandedBookKey = it },
                        onDeleteHandled = { deleteRequested = false },
                        isActive = currentDestination == AppDestination.LIBRARY,
                        onNotificationHandled = { pendingNotificationTitle = null; pendingNotificationAuthor = null; pendingNotificationFocus = false }
                    )
                    AppDestination.EMPTY -> EmptyScreen()
                    AppDestination.SETTINGS -> SettingsScreen(appTheme, appLanguage, { appTheme = it }, { appLanguage = it })
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryScreen(dao: BookDao, savedBooks: List<Book>, selectedBooks: MutableList<String>, deleteRequested: Boolean, openBookTitle: String? = null, openBookAuthor: String? = null, focusRating: Boolean = false, expandedBookKey: String? = null, onExpandedBookKeyChange: (String?) -> Unit, onDeleteHandled: () -> Unit, isActive: Boolean = true, onNotificationHandled: () -> Unit = {}) {
    val notificationContext = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var selectedStatus by rememberSaveable { mutableStateOf(BookStatus.ALL) }
    var selectedBook by remember { mutableStateOf<Book?>(null) }
    var animateDetailsTransition by remember { mutableStateOf(true) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var pendingNotificationBookTitle by rememberSaveable { mutableStateOf(openBookTitle) }
    var pendingNotificationBookAuthor by rememberSaveable { mutableStateOf(openBookAuthor) }
    LaunchedEffect(openBookTitle, openBookAuthor) {
        if (!openBookTitle.isNullOrBlank()) {
            pendingNotificationBookTitle = openBookTitle
            pendingNotificationBookAuthor = openBookAuthor
        }
    }
    val language = LocalAppLanguage.current
    val books = remember {
        mutableStateListOf<Book>().apply {
            addAll(savedBooks.sortedBy { it.title.lowercase() })
        }
    }
    LaunchedEffect(savedBooks) {
        books.clear()
        books.addAll(savedBooks.sortedBy { it.title.lowercase() })
        if (expandedBookKey != null) {
            selectedBook = books.firstOrNull { "${it.title}\u001f${it.author}" == expandedBookKey }
            animateDetailsTransition = false
        }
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
            animateDetailsTransition = true
            onExpandedBookKeyChange("${target.title}\u001f${target.author}")
            pendingNotificationBookTitle = null
            pendingNotificationBookAuthor = null
            onNotificationHandled()
        }
    }
    // Keep the expanded book identity while the user visits another tab. When
    // the library is shown again, the saved key below restores its details.
    val selectionMode = selectedBooks.isNotEmpty()
    LaunchedEffect(deleteRequested) {
        if (deleteRequested) {
            // Consume the one-shot command before changing the list. This
            // prevents the command from firing again after navigation.
            onDeleteHandled()
            // Snapshot the selection before clearing the UI state. The
            // coroutine may start after selectedBooks.clear(); reading the
            // mutable list inside it would then submit an empty DELETE query.
            val booksToDelete = selectedBooks.toList().mapNotNull { key ->
                books.firstOrNull { "${it.title}\u001f${it.author}" == key }
            }
            // Completion notifications are scoped to a book's current
            // lifetime in the library. Forget the marker when the book is
            // deleted, so adding the same title/author again can notify after
            // it reaches the final page again.
            val settings = notificationContext.getSharedPreferences("book_settings", android.content.Context.MODE_PRIVATE)
            val editor = settings.edit()
            booksToDelete.forEach { book ->
                editor.remove("completion_notified_${book.title}\u001f${book.author}")
            }
            editor.apply()
            books.removeAll { book -> booksToDelete.any { it.title == book.title && it.author == book.author } }
            scope.launch { booksToDelete.forEach { dao.deleteByKey(it.title, it.author) } }
            selectedBooks.clear()
        }
    }

    AnimatedVisibility(
        visible = selectedBook != null,
        enter = if (animateDetailsTransition) slideInHorizontally { it } + fadeIn() + scaleIn(initialScale = 0.96f) else androidx.compose.animation.EnterTransition.None,
        exit = if (animateDetailsTransition) slideOutHorizontally { it } + fadeOut() + scaleOut(targetScale = 0.96f) else androidx.compose.animation.ExitTransition.None,
        label = "book-details-enter-exit"
    ) {
        val bookState = selectedBook
        if (bookState != null) {
        BookDetailsScreen(
            book = bookState,
            onBack = { animateDetailsTransition = true; selectedBook = null; onExpandedBookKeyChange(null) },
            onReadPagesChanged = { readPages ->
                val index = books.indexOfFirst { it.title == bookState.title && it.author == bookState.author }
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
                    onExpandedBookKeyChange("${books[index].title}\u001f${books[index].author}")
                }
            },
            onBookChanged = { updatedBook ->
                val index = books.indexOfFirst { it.title == bookState.title && it.author == bookState.author }
                if (index >= 0) {
                    val identityChanged = bookState.title != updatedBook.title || bookState.author != updatedBook.author
                    books[index] = updatedBook
                    scope.launch {
                        if (identityChanged) dao.deleteByKey(bookState.title, bookState.author)
                        dao.upsert(updatedBook.toEntity())
                    }
                    selectedBook = updatedBook
                    onExpandedBookKeyChange("${updatedBook.title}\u001f${updatedBook.author}")
                }
            }
        )
        }
    }

    AnimatedVisibility(
        visible = selectedBook == null,
        enter = if (animateDetailsTransition) slideInHorizontally { -it / 3 } + fadeIn() + scaleIn(initialScale = 0.98f) else androidx.compose.animation.EnterTransition.None,
        exit = if (animateDetailsTransition) slideOutHorizontally { -it / 3 } + fadeOut() + scaleOut(targetScale = 0.98f) else androidx.compose.animation.ExitTransition.None,
        label = "library-enter-exit"
    ) {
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
                    Text("${tr("selected", language)} ${selectedBooks.size}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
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
                        label = { Text(tr(status.key, language)) },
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
                    val bookKey = "${book.title}\u001f${book.author}"
                    BookCard(
                        book = book,
                        selected = bookKey in selectedBooks,
                        onClick = {
                            if (selectionMode) {
                                if (bookKey in selectedBooks) selectedBooks.remove(bookKey) else selectedBooks.add(bookKey)
                            } else {
                                animateDetailsTransition = true
                                selectedBook = book
                                onExpandedBookKeyChange("${book.title}\u001f${book.author}")
                            }
                        },
                    onLongClick = {
                        if (bookKey !in selectedBooks) selectedBooks.add(bookKey)
                    }
                    )
                }
                if (filteredBooks.isEmpty()) item { EmptySearchResult() }
            }
        }
    }
    }

    if (showAddDialog) {
        AddBookDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { title, author, totalPages ->
                val newBook = Book(title, author, language = bookLanguage(language), totalPages = totalPages, readPages = 0)
                books.add(newBook)
                books.sortBy { it.title.lowercase() }
                scope.launch { dao.upsert(newBook.toEntity()) }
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
    val language = LocalAppLanguage.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("addBook", language)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth(),
                    label = { Text(tr("title", language)) }
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(tr("author", language)) }
                )
                OutlinedTextField(
                    value = totalPagesText,
                    onValueChange = { totalPagesText = it.filter(Char::isDigit) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(tr("pages", language)) }
                )
            }
        },
        confirmButton = {
            TextButton(enabled = canAdd, onClick = { onAdd(title.trim(), author.trim(), totalPages!!) }) {
                Text(tr("add", language))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("cancel", language)) } }
    )
}

@Composable
private fun BookCard(book: Book, selected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val language = LocalAppLanguage.current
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
            ) {
                CoverImage(book.coverUri, Modifier.fillMaxSize(), 24.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(book.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(book.author, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Text(book.progress(language), fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
            }
            Text("›", fontSize = 30.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CoverImage(uri: String, modifier: Modifier, fallbackSize: androidx.compose.ui.unit.TextUnit) {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(null, uri) {
        value = if (uri.isBlank()) null else withContext(Dispatchers.IO) {
            runCatching { context.contentResolver.openInputStream(Uri.parse(uri))?.use(BitmapFactory::decodeStream) }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(bitmap!!.asImageBitmap(), tr("cover", LocalAppLanguage.current), modifier, contentScale = ContentScale.Crop)
    } else {
        Box(modifier, contentAlignment = Alignment.Center) { Text("📖", fontSize = fallbackSize) }
    }
}

@Composable
private fun CoverPhotoButton(currentUri: String, modifier: Modifier = Modifier, onChanged: (String) -> Unit) {
    val context = LocalContext.current
    var menuVisible by remember { mutableStateOf(false) }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let {
            // Keep the Photo Picker grant after the activity/process is recreated.
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onChanged(it.toString())
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) pendingUri?.let { onChanged(it.toString()) }
    }
    IconButton(
        onClick = { menuVisible = true },
        modifier = modifier.padding(8.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_camera),
            contentDescription = tr("changeCover", LocalAppLanguage.current),
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
    if (menuVisible) {
        AlertDialog(
            onDismissRequest = { menuVisible = false },
            title = { Text(tr("cover", LocalAppLanguage.current)) },
            text = { Text(if (currentUri.isBlank()) tr("photoHint", LocalAppLanguage.current) else tr("photoExists", LocalAppLanguage.current)) },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End
                ) {
                    TextButton(onClick = {
                        menuVisible = false
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text(tr("choosePhoto", LocalAppLanguage.current)) }
                    TextButton(onClick = {
                        menuVisible = false
                        val values = ContentValues().apply {
                            put(MediaStore.Images.Media.DISPLAY_NAME, "book_cover_${System.currentTimeMillis()}.jpg")
                            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        }
                        pendingUri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        pendingUri?.let(camera::launch)
                    }) { Text(tr("takePhoto", LocalAppLanguage.current)) }
                    if (currentUri.isNotBlank()) {
                        TextButton(onClick = { menuVisible = false; onChanged("") }) { Text(tr("removePhoto", LocalAppLanguage.current)) }
                    }
                    TextButton(onClick = { menuVisible = false }) { Text(tr("cancel", LocalAppLanguage.current)) }
                }
            }
        )
    }
}

@Composable
private fun BookDetailsScreen(book: Book, onBack: () -> Unit, onReadPagesChanged: (Int) -> Unit, onBookChanged: (Book) -> Unit) {
    val language = LocalAppLanguage.current
    // The title alone is not unique: two books may have the same title but
    // different authors. Use the complete identity so state and cover edits
    // never leak from one book details screen into another.
    val bookKey = "${book.title}\u001f${book.author}"
    var readPages by rememberSaveable(bookKey) { mutableStateOf(book.readPages) }
    var rating by rememberSaveable(bookKey) { mutableStateOf(book.rating) }
    var notes by rememberSaveable(bookKey) { mutableStateOf(book.notes) }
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
                    ) {
                        CoverImage(book.coverUri, Modifier.fillMaxSize(), 72.sp)
                        CoverPhotoButton(book.coverUri, Modifier.align(Alignment.TopEnd)) { uri -> onBookChanged(book.copy(coverUri = uri, readPages = readPages, rating = rating, notes = notes)) }
                    }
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
                            tr(book.status.key, language),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(26.dp))
                    Text(tr("readingProgress", language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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
                            tr("tapProgress", language),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$readPages ${tr("pagesOf", language)} ${book.totalPages}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(progressPercent(book.copy(readPages = readPages)), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(28.dp))
                    Text(tr("aboutBook", language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text("${tr("publisher", language)}: ${book.publisher.ifBlank { tr("valueNotSet", language) }}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${tr("year", language)}: ${book.year.ifBlank { tr("valueNotSet", language) }}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${tr("genre", language)}: ${book.genre.ifBlank { tr("valueNotSet", language) }}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${tr("bookLanguage", language)}: ${book.language.ifBlank { tr("valueNotSet", language) }}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                     Spacer(Modifier.height(14.dp))
                      Text(tr("personalRating", language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                     Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                         PersonalRating.entries.forEach { option ->
                             FilterChip(
                                 selected = rating == option,
                                 onClick = {
                                     rating = option
                                     onBookChanged(book.copy(readPages = readPages, rating = option, notes = notes))
                                 },
                                  label = { Text(tr(option.key, language)) }
                             )
                         }
                     }
                     Spacer(Modifier.height(14.dp))
                      Text(tr("notes", language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                     OutlinedTextField(
                         value = notes,
                         onValueChange = {
                             notes = it
                             onBookChanged(book.copy(readPages = readPages, rating = rating, notes = it))
                         },
                          placeholder = { Text(tr("noNotes", language)) },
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
            title = { Text(tr("readingProgress", language)) },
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
                }) { Text(tr("save", language)) }
            },
            dismissButton = {
                TextButton(onClick = { showPageWheel = false }) { Text(tr("cancel", language)) }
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
    val language = LocalAppLanguage.current
    val state = rememberLazyListState(initialFirstVisibleItemIndex = currentPage.coerceIn(0, totalPages))
    val pageRange = 0..totalPages

    LaunchedEffect(state.firstVisibleItemIndex) {
        val centeredPage = state.firstVisibleItemIndex.coerceIn(0, totalPages)
        if (centeredPage != currentPage) onPageChanged(centeredPage)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(tr("readPages", language), fontWeight = FontWeight.SemiBold)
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
        Text("${tr("pagesOf", language)} $totalPages", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EditBookDialog(book: Book, onDismiss: () -> Unit, onSave: (Book) -> Unit) {
    val uiLanguage = LocalAppLanguage.current
    var title by rememberSaveable { mutableStateOf(book.title) }
    var author by rememberSaveable { mutableStateOf(book.author) }
    var publisher by rememberSaveable { mutableStateOf(book.publisher) }
    var year by rememberSaveable { mutableStateOf(book.year) }
    var genre by rememberSaveable { mutableStateOf(book.genre) }
    var bookLanguageValue by rememberSaveable { mutableStateOf(book.language) }
    var totalPages by rememberSaveable { mutableStateOf(book.totalPages.toString()) }
    val pageCount = totalPages.toIntOrNull()
    val canSave = title.isNotBlank() && author.isNotBlank() && pageCount != null && pageCount > 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("editBook", uiLanguage)) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(420.dp)) {
                item { EditField(tr("title", uiLanguage), title) { title = it } }
                item { EditField(tr("author", uiLanguage), author) { author = it } }
                item { EditField(tr("publisher", uiLanguage), publisher) { publisher = it } }
                item { EditField(tr("year", uiLanguage), year, KeyboardType.Number) { year = it.filter(Char::isDigit) } }
                item { EditField(tr("genre", uiLanguage), genre) { genre = it } }
                item { EditField(tr("bookLanguage", uiLanguage), bookLanguageValue) { bookLanguageValue = it } }
                item { EditField(tr("pages", uiLanguage), totalPages, KeyboardType.Number) { totalPages = it.filter(Char::isDigit) } }
            }
        },
        confirmButton = {
            TextButton(enabled = canSave, onClick = {
                onSave(book.copy(title = title.trim(), author = author.trim(), publisher = publisher.trim(), year = year.trim(), genre = genre.trim(), language = bookLanguageValue.trim(), totalPages = pageCount!!, readPages = book.readPages.coerceAtMost(pageCount)))
            }) { Text(tr("save", uiLanguage)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("cancel", uiLanguage)) } }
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
    val language = LocalAppLanguage.current
    Scaffold { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                tonalElevation = 2.dp,
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Box(
                        modifier = Modifier.size(72.dp).background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            CircleShape
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_book),
                            contentDescription = null,
                            modifier = Modifier.size(34.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        tr("welcomeMessage", language),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Box(
                        modifier = Modifier.width(48.dp).height(4.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                    )
                }
            }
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
            ThemeSelector(theme, tr("theme", currentLanguage), onThemeChange)
            Spacer(Modifier.height(24.dp))
            SettingGroup(tr("language", currentLanguage), listOf(tr("languageRussian", currentLanguage) to AppLanguage.RUSSIAN.name, tr("languageEnglish", currentLanguage) to AppLanguage.ENGLISH.name, tr("languageGerman", currentLanguage) to AppLanguage.GERMAN.name, tr("systemLanguage", currentLanguage) to AppLanguage.SYSTEM.name), language.name) { value -> onLanguageChange(AppLanguage.valueOf(value)) }
        }
    }
}

@Composable
private fun ThemeSelector(theme: AppTheme, title: String, onSelect: (AppTheme) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(8.dp))
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .clickable {
                onSelect(if (theme == AppTheme.DARK) AppTheme.LIGHT else AppTheme.DARK)
            },
        color = MaterialTheme.colorScheme.surfaceVariant,
        shadowElevation = 1.dp
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 2.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        if (theme == AppTheme.DARK) "☾" else "☼",
                        fontSize = 25.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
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
    val language = LocalAppLanguage.current
    Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(tr("notFound", language), style = MaterialTheme.typography.titleMedium)
        Text(tr("notFoundHint", language), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Preview(showBackground = true)
@Composable
private fun BookAppPreview() { BookTheme { BookApp() } }
