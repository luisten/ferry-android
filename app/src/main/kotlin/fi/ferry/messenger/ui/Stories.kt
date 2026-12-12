package fi.ferry.messenger.ui

import android.graphics.BitmapFactory
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import fi.ferry.messenger.AppModel
import fi.ferry.messenger.Demo
import fi.ferry.messenger.MediaFiles
import fi.ferry.messenger.VoicePlayer
import fi.ferry.messenger.model.Story
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

// Stories of the people you chat with (design v4, iOS 1.10; the iOS repo's docs/design/mockups-v4-stories.html). The
// rules about what Instagram is asked are the engine's (core/chat/stories.go), reached through `AppModel`.

// The ring (design v4 A)

/**
 * A story's ring around a round picture `diameter` across, drawn outside it (so nothing moves when a story goes up):
 * solid ink for new, thin grey for seen, and for close friends the new ring with a green star on a disc of the surface's
 * colour (`LocalMarkRing`) at the top end, where it mirrors the account's mark. Without a ring, the picture alone. Said
 * in words by whatever carries the picture.
 */
@Composable
fun StoryRing(ring: Story.Ring?, diameter: Dp, picture: @Composable () -> Unit) {
    if (ring == null) return picture()
    val metrics = Story.Metrics(diameter.value)
    val ink = if (ring == Story.Ring.SEEN) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground
    val surface = LocalMarkRing.current ?: MaterialTheme.colorScheme.background
    val star = rememberVectorPainter(Icons.star)
    val green = StoryColor.closeFriends
    val end = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 0.16f else 0.84f
    Box(Modifier.size(diameter).drawWithContent {
        drawContent()
        val line = (if (ring == Story.Ring.SEEN) metrics.seenLine else metrics.line).dp.toPx()
        drawCircle(ink, size.minDimension / 2 + metrics.gap.dp.toPx() + line / 2, style = Stroke(line))
        if (ring == Story.Ring.CLOSE_FRIENDS) {
            val disc = metrics.star.dp.toPx()
            val at = Offset(size.width * end, size.height * 0.16f)
            drawCircle(surface, disc / 2, at)
            val glyph = disc * 0.78f
            translate(at.x - glyph / 2, at.y - glyph / 2) { with(star) { draw(Size(glyph, glyph), colorFilter = ColorFilter.tint(green)) } }
        }
    }) { picture() }
}

// The tap (design v4 B)

/**
 * A ringed picture as a button that opens the story (the viewer over whatever is on screen, `AppModel.storyTarget`):
 * only the picture dims while pressed, and sliding off before lifting opens nothing. `hold`: the long press of the row
 * it sits in, so holding the picture still opens the row's menu. `modifier` sizes the target around the picture.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StoryButton(
    target: Story.Target, ring: Story.Ring, name: String, diameter: Dp, modifier: Modifier = Modifier, hold: (() -> Unit)? = null,
    picture: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val account = AppModel.storyAccount(AppModel.rooms[target.room])?.name
    Box(
        modifier.combinedClickable(interaction, indication = null, role = Role.Button, onClickLabel = "View story", onLongClick = hold) {
            AppModel.storyTarget = target
        }.semantics { contentDescription = "$name's story, ${ring.state}. ${Story.openHint(name, account)}" },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.alpha(if (pressed) 0.45f else 1f)) { StoryRing(ring, diameter, picture) }
    }
}

/** A chat's own "View story" action for TalkBack (an inbox row, which stays one element): "View story as Studio". */
fun storyAction(room: fi.ferry.messenger.model.Room, target: Story.Target): CustomAccessibilityAction =
    CustomAccessibilityAction("View story" + AppModel.storyAccount(room)?.let { " as ${it.name}" }.orEmpty()) { AppModel.storyTarget = target; true }

// The viewer (design v4 C, DESIGN M3; iOS `StoryViewer`)

private sealed interface StoryMedia {
    data object Loading : StoryMedia
    data class Photo(val image: ImageBitmap) : StoryMedia
    data class Video(val file: File) : StoryMedia
    data object Failed : StoryMedia
}

/** Our reply for a moment, over the field. */
private data class SentReply(val id: Int, val text: String, val item: Story.Item, val state: State = State.SENDING) {
    enum class State { SENDING, SENT, FAILED }
}

/**
 * One person's story, full screen, then back to where it was opened: the player's sibling (black, close at the top start,
 * swipe down or up to leave), with one bar per item on top and a reply field and a heart at the bottom. No next person,
 * no tray.
 *
 * What Instagram is asked: one read when it opens (after the notice, the first time ever), nothing by itself after a
 * failure, "seen" for an item as soon as it shows, as in Instagram's app, and what the heart and the field send. All of
 * it goes through the engine's rules (`AppModel.loadStory` and its neighbours).
 */
@Composable
fun StoryViewer(target: Story.Target, close: () -> Unit) {
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { StoryContent(target, close) }
}

@Composable
private fun StoryContent(target: Story.Target, close: () -> Unit) {
    val room = AppModel.rooms[target.room]
    if (room == null) { // its account went while it was open
        LaunchedEffect(Unit) { close() }
        return
    }
    val context = LocalContext.current
    val density = LocalDensity.current
    val name = room.displayName(target.user, AppModel.profiles[target.user])
    val first = Story.firstName(name)
    val identity = identityOf(room)
    val login = AppModel.accounts.firstOrNull { it.id == room.bridge?.receiver }
    /** The account, named only when there's another to tell it from. */
    val account = AppModel.storyAccount(room)
    val reduceMotion = remember { animationsOff(context) }
    // ponytail: TalkBack only; Switch Access isn't told apart from other services, so a photo still moves on by itself there.
    val assisted = remember { context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true }
    val power = remember { context.getSystemService(PowerManager::class.java) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val resumed = lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    val focus = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val photoMS = (if (AppModel.demo) Demo.storyPhotoMS else null) ?: Story.PHOTO_MS

    // "View Story" has been said once (ever): until then the notice shows and nothing is fetched.
    var noticed by remember { mutableStateOf(AppModel.storyNoticeShown) }
    // Each "Try Again" is one more read.
    var attempt by remember { mutableIntStateOf(0) }
    var load by remember { mutableStateOf<Story.Load?>(null) }
    var index by remember { mutableIntStateOf(0) }
    // Items that count as seen: Instagram's when the story was read, then each one shown, liked or replied to. Their
    // bars fill; one skipped before it loaded stays dim.
    var counted by remember { mutableStateOf(setOf<String>()) }
    var liked by remember { mutableStateOf(mapOf<String, Boolean>()) }
    val media = remember { mutableStateMapOf<String, StoryMedia>() }
    val fetches = remember { mutableMapOf<String, Deferred<Unit>>() }
    // How long the photo on screen has shown (ms), and how far the video is.
    var elapsed by remember { mutableLongStateOf(0L) }
    var videoProgress by remember { mutableFloatStateOf(0f) }
    var videoFailed by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var userPaused by remember { mutableStateOf(false) }
    var holding by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var drag by remember { mutableFloatStateOf(0f) }
    var draft by remember { mutableStateOf("") }
    var replying by remember { mutableStateOf(false) }
    var reply by remember { mutableStateOf<SentReply?>(null) }
    var replies by remember { mutableIntStateOf(0) }

    val reel = (load as? Story.Load.Opened)?.reel
    val item = reel?.items?.getOrNull(index)
    val isLiked = item?.let { liked[it.id] ?: it.liked } ?: false
    val isReady = when (item?.let { media[it.id] }) {
        is StoryMedia.Photo -> true
        is StoryMedia.Video -> !videoFailed
        else -> false
    }
    val isPaused = userPaused || holding || dragging || replying || !resumed
    val ready by rememberUpdatedState(isReady)
    val paused by rememberUpdatedState(isPaused)

    val player = remember {
        ExoPlayer.Builder(context).setAudioAttributes(AudioAttributes.DEFAULT, true).build().apply { repeatMode = Player.REPEAT_MODE_OFF }
    }
    SideEffect {
        player.playWhenReady = !isPaused
        player.volume = if (muted) 0f else 1f
    }

    // These read the state itself, not this composition's copies: the gesture, the player and the clock call them later.
    fun current(): Story.Item? = (load as? Story.Load.Opened)?.reel?.items?.getOrNull(index)
    fun dismiss() {
        focus.clearFocus()
        close()
    }
    /** After the last item the viewer closes back to where it was opened. It never moves on to another person. */
    fun next() {
        val items = (load as? Story.Load.Opened)?.reel?.items ?: return
        if (index + 1 < items.size) index++ else dismiss()
    }
    /** On the first item: starts it again. */
    fun previous() {
        if (index > 0) index-- else {
            elapsed = 0
            player.seekTo(0)
        }
    }
    fun count(item: Story.Item) {
        if (item.id in counted) return
        counted = counted + item.id
        AppModel.storySeen(item, target, last = item.id == (load as? Story.Load.Opened)?.reel?.items?.lastOrNull()?.id)
    }

    DisposableEffect(player) {
        VoicePlayer.stop()
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                // Played once, then the next item; it rests on its last frame when nothing should move on by itself.
                if (state == Player.STATE_ENDED && !reduceMotion && !assisted) next()
            }

            override fun onPlayerError(error: PlaybackException) {
                videoFailed = true
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // Opening asks Instagram once (after the notice, the first time). It starts on the first item Instagram doesn't have
    // as seen, or on the first one if it has them all.
    LaunchedEffect(noticed, attempt) {
        if (!noticed) return@LaunchedEffect
        load = null
        val result = suspendCancellableCoroutine { c -> AppModel.loadStory(target) { if (c.isActive) c.resume(it) } }
        if (result is Story.Load.Opened && result.reel.items.isNotEmpty()) {
            index = result.reel.start.coerceIn(0, result.reel.items.size - 1)
            counted = result.reel.items.filter { it.seen }.map { it.id }.toSet()
        }
        load = if (result is Story.Load.Opened && result.reel.items.isEmpty()) Story.Load.Ended else result
    }

    val screen = remember { context.resources.displayMetrics.let { maxOf(it.widthPixels, it.heightPixels) } }
    /**
     * One download per item, whoever asks (the item itself, or the one before it fetching ahead): a second caller waits
     * for the first, so a video fetched ahead still starts when its turn comes. In the viewer's scope: a skip doesn't
     * cancel it, closing does.
     */
    suspend fun fetch(item: Story.Item) {
        fetches[item.id]?.let { return it.await() }
        if (media[item.id] is StoryMedia.Photo || media[item.id] is StoryMedia.Video) return
        media[item.id] = StoryMedia.Loading
        val job = scope.async {
            try {
                // A failure is the item's "Couldn't play this one": thrown here, it would cancel the viewer's scope.
                val file = withContext(Dispatchers.IO) { runCatching { MediaFiles.download(item.url, item.mimetype) }.getOrNull() }
                media[item.id] = when {
                    file == null -> StoryMedia.Failed
                    item.isVideo -> StoryMedia.Video(file)
                    else -> withContext(Dispatchers.IO) { decode(file, screen) }?.let { StoryMedia.Photo(it) } ?: StoryMedia.Failed
                }
            } finally {
                fetches.remove(item.id)
            }
        }
        fetches[item.id] = job
        job.await()
    }

    // The item on screen: its file (downloaded once, then from the cache), and the next one's ahead of time unless
    // battery saver is on.
    LaunchedEffect(item?.id) {
        elapsed = 0
        userPaused = false
        videoFailed = false
        videoProgress = 0f
        player.stop()
        player.clearMediaItems()
        val shown = item ?: return@LaunchedEffect
        fetch(shown)
        (media[shown.id] as? StoryMedia.Video)?.let {
            player.setMediaItem(MediaItem.fromUri(it.file.toURI().toString()))
            player.prepare()
        }
        val items = reel?.items.orEmpty()
        if (index + 1 < items.size && power?.isPowerSaveMode != true) fetch(items[index + 1])
    }

    // Seen as soon as the item shows, loaded (Instagram's app counts a view at once: a second's wait left a quick skip
    // past the newest item new on both sides, iOS 1.12). Fetched ahead, behind the notice or a failure isn't shown.
    LaunchedEffect(item?.id, isReady, resumed, noticed) {
        val shown = item
        if (noticed && isReady && resumed && shown != null) count(shown)
    }

    // A photo's five seconds, then the next item. With animations off or TalkBack a photo waits for a tap; on battery
    // saver the bar steps four times a second.
    LaunchedEffect(Unit) {
        var last = SystemClock.uptimeMillis()
        while (true) {
            delay(if (power?.isPowerSaveMode == true) 250 else 33)
            val now = SystemClock.uptimeMillis()
            val step = now - last
            last = now
            val shown = current() ?: continue
            if (shown.isVideo) {
                videoProgress = player.duration.takeIf { it > 0 }?.let { (player.currentPosition.toFloat() / it).coerceIn(0f, 1f) } ?: 0f
                continue
            }
            if (!ready || paused || reduceMotion || assisted) continue
            elapsed += step
            if (elapsed >= photoMS) next()
        }
    }

    // As the player: no status bar over a story. The navigation bar stays, for Back.
    val view = LocalView.current
    DisposableEffect(view) {
        (view.parent as? DialogWindowProvider)?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.statusBars())
                isAppearanceLightNavigationBars = false
            }
        }
        onDispose {}
    }

    fun deliver(text: String, item: Story.Item) {
        val opened = (load as? Story.Load.Opened)?.reel ?: return
        val new = SentReply(++replies, text, item)
        reply = new
        count(item) // a reply means you looked, whatever the clock says
        AppModel.replyToStory(text, item, opened, target) { ok ->
            if (reply?.id != new.id) return@replyToStory
            reply = new.copy(state = if (ok) SentReply.State.SENT else SentReply.State.FAILED)
            if (ok) scope.launch {
                delay(2_000)
                if (reply?.id == new.id) reply = null
            }
        }
    }
    fun send() {
        val text = draft.trim()
        val shown = current() ?: return
        if (text.isEmpty()) return
        draft = ""
        focus.clearFocus()
        deliver(text, shown)
    }
    /** The heart turns at once; if Instagram doesn't take it, it turns back. */
    fun like(on: Boolean) {
        val shown = current() ?: return
        liked = liked + (shown.id to on)
        haptics.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        if (on) count(shown)
        AppModel.setStoryLiked(on, shown, target) { ok -> if (!ok) liked = liked + (shown.id to !on) }
    }

    // Swipe down or up past 120 dp to close (a haptic there); short of it, back into place.
    val limit = with(density) { 120.dp.toPx() }
    val offset by animateFloatAsState(drag, if (dragging || reduceMotion) snap() else spring(), label = "drag")
    val past = abs(drag) > limit
    LaunchedEffect(past) { if (past) haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) }
    val fade = (abs(offset) / with(density) { 500.dp.toPx() }).coerceAtMost(0.6f)
    val chrome by animateFloatAsState(if (holding) 0f else 1f, tween(150), label = "chrome")
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 1 - fade))) {
        Box(Modifier.fillMaxSize().offset { IntOffset(0, offset.roundToInt()) }, contentAlignment = Alignment.Center) {
            // The photo or video, edge to edge, under everything; it takes the touches that aren't a control's.
            // Leading third: previous. The rest: next. Hold: pause, and everything but the story hides. Swipe down or
            // up: close. No double tap: two quick taps are two skips.
            Box(
                Modifier.fillMaxSize().pointerInput(rtl) {
                    val slop = 20.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var released = false
                        var moved = Offset.Zero
                        val decided = withTimeoutOrNull(250) {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                moved = change.position - down.position
                                if (!change.pressed) { released = true; break }
                                if (abs(moved.y) > slop && abs(moved.y) > abs(moved.x)) { dragging = true; break }
                            }
                        } != null
                        if (released) {
                            val leading = if (rtl) down.position.x > size.width * 2 / 3f else down.position.x < size.width / 3f
                            if (abs(moved.x) < slop && abs(moved.y) < slop) when {
                                replying -> focus.clearFocus()
                                !noticed || load !is Story.Load.Opened -> {}
                                leading -> previous()
                                else -> next()
                            }
                            return@awaitEachGesture
                        }
                        if (!decided && !dragging) holding = true
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val d = change.position - down.position
                            if (!holding && !dragging && abs(d.y) > slop && abs(d.y) > abs(d.x)) dragging = true
                            if (dragging) {
                                drag = d.y
                                change.consume()
                            }
                        }
                        holding = false
                        if (dragging) {
                            dragging = false
                            if (abs(drag) > limit) dismiss() else drag = 0f
                        }
                    }
                }.semantics {
                    contentDescription = item?.let { Story.spokenItem(name, it, index, reel?.items?.size ?: 0, System.currentTimeMillis()) } ?: "$name's story"
                    customActions = listOf(CustomAccessibilityAction("Next") { next(); true }, CustomAccessibilityAction("Previous") { previous(); true })
                },
                contentAlignment = Alignment.Center,
            ) {
                when (val shown = item?.let { media[it.id] }) {
                    is StoryMedia.Photo -> Image(shown.image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    is StoryMedia.Video -> ContentFrame(player, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    else -> item?.preview?.let { preview ->
                        Pictures.load(preview, screen)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                    }
                }
            }
            val failure = load?.let { Story.failure(it, name) }
            when {
                !noticed -> Notice(name, identity, login, account, notNow = ::dismiss) {
                    AppModel.storyNoticeShown = true
                    noticed = true
                }
                failure != null -> StoryMessage(failure.title, failure.body) {
                    if (failure.retry) Capsule("Try Again", Icons.retry) { attempt++ }
                    Capsule("Close") { dismiss() }
                }
                load == null -> CircularProgressIndicator(Modifier.semantics { contentDescription = "Opening $first's story" }, color = Color.White)
                item != null && (media[item.id] == StoryMedia.Failed || videoFailed) ->
                    StoryMessage("Couldn't play this one", "The rest of $first's story still works.") {
                        Capsule("Try Again", Icons.retry) {
                            media.remove(item.id)
                            videoFailed = false
                            scope.launch {
                                fetch(item)
                                (media[item.id] as? StoryMedia.Video)?.takeIf { current()?.id == item.id }?.let {
                                    player.setMediaItem(MediaItem.fromUri(it.file.toURI().toString()))
                                    player.prepare()
                                }
                            }
                        }
                        Capsule("Skip") { next() }
                    }
                item != null && !isReady -> CircularProgressIndicator(color = Color.White)
            }
            Column(Modifier.fillMaxSize().alpha(chrome)) {
                // Bars, who and when on top.
                Column(
                    Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent)))
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 30.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val progress = when {
                        reduceMotion -> 1f
                        item?.isVideo == true -> videoProgress
                        else -> elapsed.toFloat() / photoMS
                    }
                    Bars(reel?.items.orEmpty(), index, progress, counted)
                    Header(name, room.avatarURL(target.user, AppModel.profiles[target.user]), item, replying, muted, ::dismiss) { muted = !muted }
                }
                Spacer(Modifier.weight(1f))
                if (assisted && reel != null && noticed) Row(
                    Modifier.align(Alignment.CenterHorizontally).padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    // Previous, Pause, Next as real buttons, for TalkBack (design v4 S4).
                    RoundButton(Icons.chevronBack, "Previous", 48.dp) { previous() }
                    RoundButton(if (userPaused) Icons.play else Icons.pause, if (userPaused) "Play" else "Pause", 48.dp) { userPaused = !userPaused }
                    RoundButton(Icons.chevron, "Next", 48.dp) { next() }
                }
                // The reply field and the heart at the bottom.
                Column(
                    Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))))
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                        .padding(start = 12.dp, end = 12.dp, top = 30.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    reply?.let { sent -> Sent(sent, identity?.color?.fillColor, first, Modifier.align(Alignment.End)) { deliver(sent.text, sent.item) } }
                    if (replying && account != null) Row(
                        Modifier.height(30.dp).background(mediaGlass, CircleShape).padding(start = 7.dp, end = 12.dp).clearAndSetSemantics {},
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AccountMark(account, 16.dp)
                        Text(buildAnnotatedString { append("Replying as "); withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(account.name) } },
                            color = Color.White, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val canReply = item?.canReply == true && reel?.replyRoom != null
                        val repliesOff = item?.canReply == false
                        when {
                            noticed && canReply -> Row(
                                Modifier.weight(1f).heightIn(min = 48.dp).background(mediaGlass, CircleShape)
                                    .padding(start = if (account == null) 18.dp else 10.dp, end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                // With two or more accounts the field is also the account's cue: its picture and mark,
                                // and its name in the placeholder. With one account nothing names it.
                                if (account != null) CompositionLocalProvider(LocalMarkRing provides Color.White) {
                                    AccountAvatar(identity, login?.profile?.avatar, login?.displayName.orEmpty(), 28.dp, mark = true)
                                }
                                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (draft.isEmpty()) Text(
                                        account?.let { buildAnnotatedString { append("Reply as "); withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.SemiBold)) { append(it.name) } } }
                                            ?: buildAnnotatedString { append("Reply to $first…") },
                                        color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                    BasicTextField(
                                        draft, { draft = it },
                                        Modifier.fillMaxWidth().onFocusChanged { replying = it.isFocused }
                                            .semantics { contentDescription = "Reply to $first's story" + account?.let { ", sending as ${it.name}" }.orEmpty() },
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White), cursorBrush = SolidColor(Color.White),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                                        keyboardActions = KeyboardActions(onSend = { send() }),
                                    )
                                }
                                if (draft.isNotBlank()) Box(
                                    Modifier.size(32.dp).clip(CircleShape).background(identity?.color?.fillColor ?: Color.Gray).clickable(onClick = ::send)
                                        .semantics { contentDescription = "Send reply" + account?.let { " as ${it.name}" }.orEmpty(); role = Role.Button },
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.send, null, Modifier.size(18.dp), tint = Color.White) }
                            }
                            // Where there's no field: the account (two or more), and why when replies are off.
                            noticed && (account != null || repliesOff) -> {
                                ViewingAs(identity, login, account, "$first turned off replies".takeIf { repliesOff })
                                Spacer(Modifier.weight(1f))
                            }
                            else -> Spacer(Modifier.weight(1f))
                        }
                        if (reel != null && noticed && !replying) Heart(isLiked, first, account?.name) { like(!isLiked) }
                    }
                }
            }
        }
    }
}

/** One bar per item (one dim bar until the story arrives). With animations off the running bar is drawn full. */
@Composable
private fun Bars(items: List<Story.Item>, index: Int, progress: Float, counted: Set<String>) {
    Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(4.dp)) { // the item says "2 of 4"
        for (i in 0 until maxOf(items.size, 1)) {
            val fill = if (items.isEmpty()) 0f else Story.barFill(i, index, progress, items[i].id in counted)
            Box(Modifier.weight(1f).height(2.5.dp).background(Color.White.copy(alpha = 0.38f), CircleShape)) {
                Box(Modifier.fillMaxWidth(fill).height(2.5.dp).background(Color.White, CircleShape))
            }
        }
    }
}

/** Close, then who and how long ago (the item says it to TalkBack), the close-friends star alone, and a video's sound. */
@Composable
private fun Header(name: String, avatar: String?, item: Story.Item?, replying: Boolean, muted: Boolean, close: () -> Unit, mute: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RoundButton(Icons.close, "Close", 44.dp, action = close)
        Row(Modifier.weight(1f).clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Picture(avatar, name, 32.dp)
            val style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.4f), Offset(0f, 2f), 3f))
            Text(name, Modifier.weight(1f, fill = false), color = Color.White, style = style, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (item != null) {
                Text("· ${Story.age(item.ts, System.currentTimeMillis())}${if (replying) " · Paused" else ""}", color = Color.White.copy(alpha = 0.82f),
                    style = style, maxLines = 1)
                if (item.closeFriends) Box(Modifier.size(17.dp).background(Color.Black, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.star, null, Modifier.size(11.dp), tint = StoryColor.closeFriendsOnBlack) // only the star: no words
                }
            }
        }
        if (item?.isVideo == true) RoundButton(if (muted) Icons.muted else Icons.sound, if (muted) "Unmute" else "Mute", 44.dp, action = mute)
    }
}

/** Plain ink: a white outline on dark glass, or a black heart on a white disc. Two differences, neither a colour. */
@Composable
private fun Heart(on: Boolean, first: String, account: String?, toggle: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(if (on) Color.White else mediaGlass)
            .then(if (on) Modifier.border(1.dp, Color.Black.copy(alpha = 0.28f), CircleShape) else Modifier)
            .clickable(role = Role.Button, onClickLabel = if (on) "remove your like" else "like it. $first will see that ${account ?: "you"} liked this", onClick = toggle)
            .semantics { contentDescription = if (on) "Liked" else "Like"; selected = on },
        contentAlignment = Alignment.Center,
    ) { Icon(if (on) Icons.heartFilled else Icons.heart, null, Modifier.size(26.dp), tint = if (on) Color.Black else Color.White) }
}

/** Where there's no field: "Viewing as Studio" (two or more accounts), and why when replies are off. */
@Composable
private fun ViewingAs(identity: fi.ferry.messenger.model.AccountIdentity?, login: fi.ferry.messenger.model.BridgeAPI.Login?,
                      account: fi.ferry.messenger.model.AccountIdentity?, note: String?) {
    Row(
        Modifier.heightIn(min = 48.dp).background(mediaGlass, CircleShape).padding(start = if (account == null) 18.dp else 10.dp, end = 16.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        if (account != null) CompositionLocalProvider(LocalMarkRing provides Color.White) {
            AccountAvatar(identity, login?.profile?.avatar, login?.displayName.orEmpty(), 28.dp, mark = true)
        }
        Column {
            if (account != null) Text(buildAnnotatedString { append("Viewing as "); withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(account.name) } },
                color = Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            note?.let {
                Text(it, color = Color.White.copy(alpha = if (account == null) 1f else 0.78f),
                    style = if (account == null) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall, maxLines = 1)
            }
        }
    }
}

/** Our reply for a moment, as our bubble: at 60% while it's on its way, gone two seconds after it's sent. */
@Composable
private fun Sent(reply: SentReply, fill: Color?, first: String, modifier: Modifier, retry: () -> Unit) {
    Column(modifier, horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val shape = RoundedCornerShape(18.dp)
        Text(reply.text, Modifier.alpha(if (reply.state == SentReply.State.SENDING) 0.6f else 1f).background(fill ?: Color.Gray, shape)
            .border(1.5.dp, Color.White.copy(alpha = 0.9f), shape).padding(horizontal = 12.dp, vertical = 7.dp),
            color = Color.White, style = MaterialTheme.typography.bodyLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
        val failed = reply.state == SentReply.State.FAILED
        // One line for TalkBack, said as it changes.
        Row(
            Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.66f)).then(if (failed) Modifier.clickable(onClick = retry) else Modifier)
                .heightIn(min = if (failed) 44.dp else 26.dp).padding(horizontal = 10.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val style = MaterialTheme.typography.labelMedium
            when (reply.state) {
                SentReply.State.SENDING -> Text("Sending…", color = Color.White, style = style)
                SentReply.State.SENT -> {
                    Icon(Icons.check, null, Modifier.size(14.dp), tint = Color.White)
                    Text("Sent · it's in your chat with $first", color = Color.White, style = style)
                }
                SentReply.State.FAILED -> {
                    Icon(Icons.failed, null, Modifier.size(14.dp), tint = Color.White)
                    Text("Not sent. Tap to retry.", color = Color.White, style = style)
                }
            }
        }
    }
}

/**
 * Once ever, before anything is fetched: watching is visible, and as which account. "Not Now" (or ✕, Back or a swipe)
 * closes and sends nothing, and doesn't use it up.
 */
@Composable
private fun Notice(name: String, identity: fi.ferry.messenger.model.AccountIdentity?, login: fi.ferry.messenger.model.BridgeAPI.Login?,
                   account: fi.ferry.messenger.model.AccountIdentity?, notNow: () -> Unit, view: () -> Unit) {
    val words = Story.notice(name, account?.let { it.name to login?.profile?.username })
    val card = Color(0xFF2C2C30)
    Column(
        Modifier.padding(horizontal = 20.dp).widthIn(max = 440.dp).background(card.copy(alpha = 0.94f), RoundedCornerShape(32.dp))
            .padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CompositionLocalProvider(LocalMarkRing provides card) {
            AccountAvatar(identity, login?.profile?.avatar, login?.displayName.orEmpty(), 64.dp, mark = account != null)
        }
        Text(words.title, Modifier.padding(top = 16.dp).semantics { heading() }, color = Color.White,
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        // The account's name stands out: it's what the notice is there to say.
        val body = buildAnnotatedString {
            val shown = account?.name.orEmpty()
            val at = if (shown.isEmpty()) -1 else words.body.indexOf(shown)
            if (at < 0) append(words.body) else {
                append(words.body.substring(0, at))
                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.SemiBold)) { append(shown) }
                append(words.body.substring(at + shown.length))
            }
        }
        Text(body, Modifier.padding(top = 8.dp), color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center)
        Column(Modifier.fillMaxWidth().padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            WideButton("View Story", identity?.color?.fillColor ?: Color.Gray, view)
            WideButton("Not Now", Color.White.copy(alpha = 0.16f), notNow)
        }
        Text("You'll see this once.", Modifier.padding(top = 12.dp), color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun WideButton(label: String, fill: Color, action: () -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(CircleShape).background(fill).clickable(role = Role.Button, onClick = action),
        contentAlignment = Alignment.Center) {
        Text(label, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** What stands in for the story, or an item, when it can't show. */
@Composable
private fun StoryMessage(title: String, body: String, buttons: @Composable RowScope.() -> Unit) {
    Column(Modifier.padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(body, Modifier.widthIn(max = 280.dp), color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center)
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), content = buttons)
    }
}

/** The viewer's buttons on black: dark capsules, 44 dp tall. */
@Composable
private fun Capsule(label: String, icon: ImageVector? = null, action: () -> Unit) {
    Row(Modifier.clip(CircleShape).background(mediaGlass).clickable(role = Role.Button, onClick = action).heightIn(min = 44.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        icon?.let { Icon(it, null, Modifier.size(18.dp), tint = Color.White) }
        Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp), fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun RoundButton(icon: ImageVector, label: String, size: Dp, action: () -> Unit) {
    Box(Modifier.size(size).clip(CircleShape).background(mediaGlass).clickable(role = Role.Button, onClick = action)
        .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(22.dp), tint = Color.White)
    }
}

/** A story's photo, scaled down to about the screen. */
private fun decode(file: File, px: Int): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= px / 2 && bounds.outHeight / (sample * 2) >= px / 2) sample *= 2
    BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
}.getOrNull()
