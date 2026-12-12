Copied unchanged from github.com/luisten/ferry-messenger `FerryTests/Fixtures/` at 70aa388; unchanged there up to a47e971,
which added `engine_stories.json` and `engine_story.json` (iOS 1.10's stories), copied from that commit; unchanged again up
to 581ca6e, the engine this repo pins.

- `engine_*.json`: what the engine (`core/chat`) makes of Instagram's captures, written there by `go test ./chat -update`.
  When the pin moves and the engine's output changed, copy them again from the new commit.
- The rest: Matrix-style events and syncs from Ferry's bridge (live checks M2–M8), scrubbed. The engine kept the bridge's
  shapes, so they still describe what the app reads; the bridge-only parts in them (its bot, personal spaces, send
  statuses) are not modelled here, and the tests that load them say where that matters.
