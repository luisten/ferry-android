package fi.ferry.messenger.ui

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A chat's kept composer (iOS issue #29): the inbox row's "Draft: …" line and when the entry can go. */
class ComposerDraftTests {
    @Test fun previewIsTheTextOnOneLineElseWhatIsAttached() {
        val draft = ComposerDraft()
        assertTrue(draft.isEmpty)
        assertNull(draft.preview)

        draft.items += listOf(ComposerItem(1, video = false), ComposerItem(2, video = true), ComposerItem(3, video = false))
        assertEquals("2 photos, 1 video", draft.preview) // still preparing counts too
        assertFalse(draft.isEmpty)

        draft.text.setTextAndPlaceCursorAtEnd("  See you\n\nat six \n")
        assertEquals("See you at six", draft.preview)

        draft.discard()
        draft.text.setTextAndPlaceCursorAtEnd("")
        assertTrue(draft.isEmpty)
        draft.replyingInstead = true // a request's "Reply instead" alone: kept, but no line
        assertFalse(draft.isEmpty)
        assertNull(draft.preview)
    }

    /** The time that lifts the chat moves only when the "Draft: …" line changes, not when it's looked at again. */
    @Test fun changedMovesOnlyWithTheLine() {
        val draft = ComposerDraft()
        draft.touch(5)
        assertEquals(0L, draft.changed) // nothing shown yet
        draft.text.setTextAndPlaceCursorAtEnd("Hi")
        draft.touch(10)
        draft.touch(20) // reopened, same line
        assertEquals(10L, draft.changed)
        draft.text.setTextAndPlaceCursorAtEnd("Hi there")
        draft.touch(30)
        assertEquals(30L, draft.changed)
    }
}
