package fi.ferry.messenger.model

import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Stories (design v4), the iOS app's StoryTests: the ring the engine's state gives, its sizes, the viewer's bars and
 * words. Instagram's rules are tested in core/chat (stories_test.go); the engine's output is read here from its golden
 * files.
 */
class StoryTests {
    private val now = 1_796_210_000_000L

    // The ring

    @Test fun theRingFollowsTheEnginesStateAndOurClock() {
        val later = now + 3_600_000
        assertNull(Story.ring(null, now))
        assertEquals(Story.Ring.NEW, Story.ring(Story.State(seen = false, until = later), now))
        assertEquals(Story.Ring.SEEN, Story.ring(Story.State(seen = true, until = later), now))
        assertEquals(Story.Ring.CLOSE_FRIENDS, Story.ring(Story.State(seen = false, until = later, closeFriendsUntil = later), now))
        // Seen is grey with no star, whoever it was for.
        assertEquals(Story.Ring.SEEN, Story.ring(Story.State(seen = true, until = later, closeFriendsUntil = later), now))
        // Our copy can be a day old: the story's 24 hours end the ring, and the star's own end it sooner.
        assertNull(Story.ring(Story.State(seen = false, until = now), now))
        assertNull(Story.ring(Story.State(seen = true, until = now - 1), now))
        assertEquals(Story.Ring.NEW, Story.ring(Story.State(seen = false, until = later, closeFriendsUntil = now), now))
    }

    /** The engine's rings for each state of the live run (`engine_stories.json`, written by `go test ./chat -update`). */
    @Test fun theEnginesRingsDecode() {
        val rings = Fixture.engine<Map<String, List<IG.Update>>>("stories")
        val user = "@ig_17841400000000302"
        fun ring(name: String, seconds: Long): Story.Ring? {
            val update = rings[name]?.firstOrNull()?.takeIf { it.kind == "Stories" } ?: return null
            assertNull(update.room) // the account's, not a chat's
            return Story.ring(update.stories?.get(user), seconds * 1000)
        }
        val live = 1_796_230_000L // while every one of them was up
        assertEquals(Story.Ring.NEW, ring("new", live))
        assertEquals(Story.Ring.SEEN, ring("seen", live))
        assertEquals(Story.Ring.NEW, ring("partly_seen", live))
        assertEquals(Story.Ring.CLOSE_FRIENDS, ring("close_friends", live))
        assertEquals(Story.Ring.CLOSE_FRIENDS, ring("close_friends_then_new", live))
        assertNull(ring("new", live + 100_000)) // a day on
        // The newer ordinary story outlasts the close-friends one by 439 s: then it's a plain new ring.
        assertEquals(Story.Ring.NEW, ring("close_friends_then_new", 1_796_228_869L + 86_400 + 60))
    }

    /** No story any more comes as null (`"@ig_…": null`), which takes the ring away. */
    @Test fun anEndedStoryDecodesAsNoStory() {
        val text = """{"account": "1", "kind": "Stories", "stories": {"@ig_2": null, "@ig_3": {"seen": true, "until": 5}}}"""
        val stories = checkNotNull(json.decodeFromString<IG.Update>(text).stories)
        assertEquals(2, stories.size)
        assertTrue(stories.containsKey("@ig_2"))
        assertNull(stories["@ig_2"])
        assertEquals(Story.State(seen = true, until = 5), stories["@ig_3"])
    }

    /** The sheet's table: gap, line (new / seen) and the star's disc at each picture size. */
    @Test fun theRingsSizes() {
        for ((size, expected) in listOf(
            28f to listOf(1.5f, 2f, 1f, 13f), 36f to listOf(1.5f, 2f, 1f, 14f), 52f to listOf(2f, 2f, 1f, 18f),
            64f to listOf(2.5f, 3f, 1.5f, 20f), 88f to listOf(3f, 3f, 1.5f, 24f), 120f to listOf(3f, 3.5f, 1.5f, 30f),
        )) {
            val m = Story.Metrics(size)
            assertEquals("$size", expected, listOf(m.gap, m.line, m.seenLine, m.star))
        }
        // Across: 35 / 33 at 28 dp, 60 / 58 at 52 dp.
        assertEquals(35f, 28 + 2 * Story.Metrics(28f).reach(Story.Ring.NEW))
        assertEquals(33f, 28 + 2 * Story.Metrics(28f).reach(Story.Ring.SEEN))
        assertEquals(60f, 52 + 2 * Story.Metrics(52f).reach(Story.Ring.CLOSE_FRIENDS))
        assertEquals(58f, 52 + 2 * Story.Metrics(52f).reach(Story.Ring.SEEN))
    }

    // The viewer

    /** The engine's reel for the live run's first story (`engine_story.json`): a video, then a photo. */
    @Test fun theEnginesReelDecodes() {
        val reel = Fixture.engine<Story.Reel>("story")
        assertEquals("@ig_17841400000000302", reel.user)
        assertEquals(listOf("4000000000000000001", "4000000000000000004"), reel.items.map { it.id })
        assertEquals(0, reel.start)
        assertEquals("!ig-17841400000000301-1700000000000301", reel.replyRoom)
        val (video, photo) = reel.items
        assertTrue(video.isVideo)
        assertEquals(20.01, video.duration!!, 0.0)
        assertNotNull(video.preview)
        assertEquals("video/mp4", video.mimetype)
        assertFalse(photo.isVideo)
        assertNull(photo.preview)
        assertEquals("image/jpeg", photo.mimetype)
        assertTrue(photo.canReply)
        assertFalse(photo.liked || photo.seen || photo.closeFriends) // left out when false
        assertEquals(1_796_203_263_000L, photo.ts)
    }

    /** Bars fill only for what counted: one skipped before it loaded stays dim although a later item shows. */
    @Test fun barsFillOnlyForWhatCounted() {
        assertEquals(1f, Story.barFill(0, 2, 0.4f, counted = true))
        assertEquals(0f, Story.barFill(1, 2, 0.4f, counted = false)) // skipped before it loaded
        assertEquals(0.4f, Story.barFill(2, 2, 0.4f, counted = false))
        assertEquals(1f, Story.barFill(2, 2, 1.7f, counted = true))
        assertEquals(0f, Story.barFill(3, 2, 0.4f, counted = true)) // seen before, but after this one
    }

    @Test fun howLongAgo() {
        fun ms(secondsAgo: Long) = now - secondsAgo * 1000
        assertEquals("now", Story.age(ms(20), now))
        assertEquals("12m", Story.age(ms(12 * 60 + 5), now))
        assertEquals("3h", Story.age(ms(3 * 3600 + 59 * 60), now))
        assertEquals("just now", Story.spokenAge(ms(20), now))
        assertEquals("1 minute ago", Story.spokenAge(ms(60), now))
        assertEquals("3 hours ago", Story.spokenAge(ms(3 * 3600), now))
        val item = Story.Item(id = "1", ts = ms(3 * 3600), url = "https://example.invalid/a.jpg", closeFriends = true)
        assertEquals("Maya Chen's story, photo, 2 of 4, 3 hours ago, for close friends", Story.spokenItem("Maya Chen", item, 1, 4, now))
    }

    // Words

    /** With two or more accounts the notice names the one that will be seen; with one, nothing names it. */
    @Test fun theNoticeNamesTheAccountOnlyWhenThereAreSeveral() {
        val several = Story.notice("Maya Chen", "Alex Studio" to "alexstudio")
        assertEquals("Maya will see that you viewed it", several.title)
        assertEquals("Instagram shows people who viewed their story. You're opening this one as Alex Studio (@alexstudio), the " +
            "account this chat belongs to. Replies and likes come from it too.", several.body)
        val one = Story.notice("Maya Chen", null)
        assertEquals(several.title, one.title)
        assertFalse("Alex" in one.body)
        assertTrue("you'll be in Maya's list" in one.body)
        assertEquals("Opens it as Alex Studio. Maya will see that you viewed it.", Story.openHint("Maya Chen", "Alex Studio"))
        assertEquals("Opens it. Maya will see that you viewed it.", Story.openHint("Maya Chen", null))
    }

    @Test fun whatStandsInWhenAStoryCantShow() {
        assertNull(Story.failure(Story.Load.Opened(Story.Reel("@ig_2", emptyList())), "Maya Chen"))
        assertEquals("This story has ended", Story.failure(Story.Load.Ended, "Maya Chen")?.title)
        assertEquals(false, Story.failure(Story.Load.Ended, "Maya Chen")?.retry) // nothing to try again for
        assertEquals("Maya's story will open when you're back online.", Story.failure(Story.Load.Offline, "Maya Chen")?.body)
        assertEquals("Couldn't load Maya's story", Story.failure(Story.Load.Failed, "Maya Chen")?.title)
        assertEquals(true, Story.failure(Story.Load.Failed, "Maya Chen")?.retry)
        assertEquals("new story for close friends", Story.Ring.CLOSE_FRIENDS.spoken)
        assertEquals("seen", Story.Ring.SEEN.state)
    }
}
