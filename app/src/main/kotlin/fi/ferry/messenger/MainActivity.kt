package fi.ferry.messenger

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import fi.ferry.messenger.ui.AccountScreen
import fi.ferry.messenger.ui.AccountsSheet
import fi.ferry.messenger.ui.ConnectingScreen
import fi.ferry.messenger.ui.FerryTheme
import fi.ferry.messenger.ui.FolderScreen
import fi.ferry.messenger.ui.InboxScreen
import fi.ferry.messenger.ui.NameAccountScreen
import fi.ferry.messenger.ui.NewMessageScreen
import fi.ferry.messenger.ui.NotificationsPrompt
import fi.ferry.messenger.ui.ReloginDialog
import fi.ferry.messenger.ui.StoryViewer
import fi.ferry.messenger.ui.ThreadScreen
import fi.ferry.messenger.ui.Welcome
import java.io.File
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    companion object {
        /** A notification's chat. */
        const val OPEN_ROOM = "fi.ferry.messenger.room"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_Ferry_App) // from the launch theme (the manifest's) to the plain one, before the first frame
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Debug builds: `--ez demo true` shows made-up data only, and nothing connects (`Demo`); `--es request_room <room>`
        // has the engine treat that real chat as a request and hold back its sends (iOS's FERRY_DEBUG_AS_REQUEST).
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        // With the demo, `--ez signed_out true` signs Kivo Studio out and `--ez naming true` opens O5 for Tamo Veska,
        // `--ez connecting true` O4 then O5 (for Kivo, failed, with `signed_out`);
        // `--ez incoming true` and `--ez reaction true` bring a message and a reaction 10 s in, `--ez busy true` many
        // new messages in Harbor Coffee, `--ei group_older <n>` has the group page back from five messages (n pages
        // of 20 made-up ones after its own), `--ei group_extra <n>` adds n unread messages to the group (see `Demo`),
        // `--ez clipboard true` puts two photos on the clipboard to paste into a chat's field (iOS 1.7's paste), `--ez update
        // true` asks GitHub for the latest release now, for the update banner (a real check and download, A79). Stories
        // (iOS 1.10, `Demo`): `--es story ended|offline|failed|noreplies` opens the made-up ones that way, `--ez story_video
        // true` makes their second item the debug clip, `--ei story_seconds <n>` keeps a photo up n seconds; `--ez one
        // true` is the demo with Tamo only (no marks, no account labels); `--ei sync <n>` shows "Updating…" for n seconds on
        // each open (design v5 D).
        val demo = debuggable && intent.getBooleanExtra("demo", false)
        if (demo) {
            Demo.storyOutcome = intent.getStringExtra("story").orEmpty()
            Demo.storyVideo = intent.getBooleanExtra("story_video", false)
            Demo.storyPhotoMS = intent.getIntExtra("story_seconds", 0).takeIf { it > 0 }?.let { it * 1000L }
            Demo.syncMS = intent.getIntExtra("sync", 0).takeIf { it > 0 }?.let { it * 1000L }
        }
        AppModel.start(applicationContext, demo, requestRoom = intent.getStringExtra("request_room")?.takeIf { debuggable },
            demoSignedOut = demo && intent.getBooleanExtra("signed_out", false),
            // A live account shown signed out (nothing reaches Instagram) until it logs in again: A3's live check.
            signedOut = intent.getStringExtra("signed_out_account")?.takeIf { debuggable && !demo },
            demoIncoming = demo && intent.getBooleanExtra("incoming", false),
            demoBusy = demo && intent.getBooleanExtra("busy", false),
            demoReaction = demo && intent.getBooleanExtra("reaction", false),
            demoGroupOlder = if (demo) intent.getIntExtra("group_older", 0) else 0,
            demoGroupExtra = if (demo) intent.getIntExtra("group_extra", 0) else 0,
            demoOne = demo && intent.getBooleanExtra("one", false))
        AppModel.openRoom = intent.getStringExtra(OPEN_ROOM)
        if (demo && intent.getBooleanExtra("naming", false)) AppModel.naming = Demo.TAMO
        if (demo && intent.getBooleanExtra("connecting", false)) Demo.connecting(intent.getBooleanExtra("signed_out", false)).let {
            AppModel.justConnected = it
            AppModel.naming = it
        }
        if (demo && intent.getBooleanExtra("clipboard", false)) demoClipboard()
        if (demo) demoVideos()
        if (demo && intent.getBooleanExtra("update", false)) Updates.check(applicationContext, force = true)
        setContent { FerryTheme { App() } }
    }

    /** Two made-up 600 × 400 photos, one colour each, in the outgoing folder and on the clipboard as one clip. */
    private fun demoClipboard() {
        val uris = listOf(0xFF2F80ED.toInt(), 0xFFF2994A.toInt()).mapIndexed { i, colour ->
            val file = File(File(cacheDir, "outgoing").apply { mkdirs() }, "demo-paste-${i + 1}.jpg")
            val bitmap = Bitmap.createBitmap(600, 400, Bitmap.Config.ARGB_8888).apply { eraseColor(colour) }
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            FileProvider.getUriForFile(this, "$packageName.files", file)
        }
        val clip = ClipData("Demo photos", arrayOf("image/jpeg"), ClipData.Item(uris[0])).apply { addItem(ClipData.Item(uris[1])) }
        getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
    }

    /**
     * The demo's videos (`Demo.videos`, and the made-up story's) as already downloaded: a 6 s clip of debug builds' own
     * (`src/debug/assets`), so the player can be checked without Instagram. The made-up story's three photos are drawn
     * here (iOS's: a sky's gradient and a sun's glow, 720 × 1280) and filed the same way, so its viewer asks the network
     * for nothing.
     */
    private fun demoVideos() = thread {
        val skies = listOf(0xFF2B2D5C to 0xFFE9A26B, 0xFF9FD3F0 to 0xFF12395A, 0xFF243B2F to 0xFFC9D98A)
        skies.forEachIndexed { i, (top, bottom) ->
            val photo = Bitmap.createBitmap(720, 1280, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(photo)
            canvas.drawPaint(android.graphics.Paint().apply {
                shader = android.graphics.LinearGradient(0f, 0f, 0f, 1280f, top.toInt(), bottom.toInt(), android.graphics.Shader.TileMode.CLAMP)
            })
            val x = 720 * (0.35f + 0.15f * i)
            val y = 1280 * (0.6f - 0.2f * i)
            canvas.drawCircle(x, y, 260f, android.graphics.Paint().apply {
                shader = android.graphics.RadialGradient(x, y, 260f, 0xD9FFFFFF.toInt(), 0x00FFFFFF, android.graphics.Shader.TileMode.CLAMP)
            })
            val file = File(cacheDir, "demo-story.jpg")
            file.outputStream().use { photo.compress(Bitmap.CompressFormat.JPEG, 80, it) }
            MediaFiles.adopt(file, Demo.storyPhotos[i], "image/jpeg")
            file.delete()
        }
        val clip = File(cacheDir, "demo-clip.mp4")
        try {
            assets.open("demo-clip.mp4").use { input -> clip.outputStream().use { input.copyTo(it) } }
        } catch (_: java.io.IOException) {
            return@thread
        }
        (Demo.videos + Demo.STORY_VIDEO).forEach { MediaFiles.adopt(clip, it, "video/mp4") }
        clip.delete()
    }

    /**
     * Rotation, dark mode, font size (`configChanges`): no recreation, Compose redraws. The system bars' icons are set
     * light or dark once by `enableEdgeToEdge`, so they're set again for the new mode.
     */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        enableEdgeToEdge()
    }

    /** A notification tapped while Ferry was open (`singleTop`). */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(OPEN_ROOM)?.let { AppModel.openRoom = it }
    }

    override fun onStart() {
        super.onStart()
        AppModel.foreground = true
        AppModel.back() // "Updating…", and the story rings read again (at most once a minute)
        Updates.check(applicationContext) // at most once a day, and only from here: never in the background (A79)
    }

    override fun onStop() {
        super.onStop()
        AppModel.foreground = false
        VoiceRecorder.cancel() // a note isn't recorded in the background (as on iOS)
        VoicePlayer.stop()
        AppModel.save()
    }

    /** Closed, not just recreated: E8's service keeps the process, so the drafts go here (iOS drops them on quit). */
    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) AppModel.dropComposers()
    }
}

private sealed interface Screen {
    data object Inbox : Screen
    data class Folder(val folder: fi.ferry.messenger.model.Inbox.Folder, val scope: fi.ferry.messenger.model.Inbox.Scope) : Screen
    data class Thread(val room: String) : Screen
    /** O3, or A3 for `relogin`. */
    data class Login(val relogin: String? = null) : Screen
    data class Account(val id: String) : Screen
    data object NewMessage : Screen
}

// ponytail: a stack of screens in state, no navigation library; one when deep links or saved state need it.
@Composable
private fun App() {
    var stack by remember { mutableStateOf(listOf<Screen>(Screen.Inbox)) }
    // A notification's chat, over the inbox.
    val openRoom = AppModel.openRoom
    LaunchedEffect(openRoom) {
        if (openRoom != null) {
            stack = listOf(Screen.Inbox, Screen.Thread(openRoom))
            AppModel.openRoom = null
        }
    }
    var accountsOpen by remember { mutableStateOf(false) }
    var reloginOf by remember { mutableStateOf<String?>(null) }
    fun push(screen: Screen) {
        stack = stack + screen
    }
    fun pop() {
        stack = stack.dropLast(1)
    }

    val screen = stack.last()
    val naming = AppModel.naming
    val justConnected = AppModel.justConnected
    when {
        // The login's answer can come after the stack changed (a notification opened a chat): only the login goes.
        screen is Screen.Login -> LoginScreen(screen.relogin, close = ::pop, connected = { stack = stack.filterNot { it is Screen.Login } })
        // O4, O5, then O6: a new account connects, then gets its name, colour and mark before anything else.
        justConnected != null && justConnected in AppModel.loginIDs ->
            ConnectingScreen(justConnected, retry = { push(Screen.Login(relogin = justConnected)) }) { AppModel.justConnected = null }
        naming != null && naming in AppModel.loginIDs -> NameAccountScreen(naming) { addAnother ->
            AppModel.naming = null
            if (addAnother) push(Screen.Login())
        }
        // The last account removed: what was open goes with it.
        AppModel.accounts.isEmpty() -> Welcome { stack = listOf(Screen.Inbox, Screen.Login()) }
        screen is Screen.Account -> AccountScreen(screen.id, ::pop) { reloginOf = it }
        screen is Screen.Thread -> ThreadScreen(screen.room, ::pop) { reloginOf = it }
        screen is Screen.Folder -> FolderScreen(screen.folder, screen.scope, { push(Screen.Thread(it)) }, ::pop)
        // The chat it opens takes its place, ready to type (DESIGN N1).
        screen == Screen.NewMessage -> NewMessageScreen({ AppModel.focusComposer = it; stack = stack.dropLast(1) + Screen.Thread(it) }, ::pop)
        else -> InboxScreen(
            openThread = { push(Screen.Thread(it)) },
            openFolder = { folder, scope -> push(Screen.Folder(folder, scope)) },
            openAccounts = { accountsOpen = true },
            relogin = { reloginOf = it },
            newMessage = { push(Screen.NewMessage) },
        )
    }
    if (accountsOpen) AccountsSheet(
        dismiss = { accountsOpen = false },
        addAccount = { accountsOpen = false; push(Screen.Login()) },
        open = { accountsOpen = false; push(Screen.Account(it)) },
        relogin = { accountsOpen = false; reloginOf = it },
    )
    reloginOf?.let { id -> ReloginDialog(id, dismiss = { reloginOf = null }) { push(Screen.Login(relogin = id)) } }
    // A story (design v4), over whatever opened it (the inbox, a chat, Chat Info, a person's card), which it closes back to.
    AppModel.storyTarget?.let { target -> key(target) { StoryViewer(target) { AppModel.storyTarget = null } } }
    if (AppModel.accounts.isNotEmpty() && naming == null) NotificationsPrompt()
    // An update Android wants confirmed: its own dialog, from the activity on screen.
    val context = LocalContext.current
    Updates.confirm?.let { LaunchedEffect(it) { Updates.confirm = null; context.startActivity(it) } }
}
