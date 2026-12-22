# Changelog

What changes for people who use the app, in plain words. The format is
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/); versions will follow [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Fixed

- Story rings further down your chat list are now up to date when you come back to the app, for the people you
  follow. Before, only the chats at the top were checked again, so a new story further down didn't show, and one you
  had already watched on Instagram still looked new.

### Security

- The app's connection to Instagram now uses klauspost/compress 1.20.2, which fixes a known issue: malformed
  compressed data from the network could make the app quit (CVE-2026-116591).

## [1.12] - 2026-12-12

The iPhone app's 1.12.

### Added

- When you open Ferry Messenger or come back to it, the title says "Updating…" while it catches up with Instagram,
  then shows a green tick once your messages, accounts and story rings are up to date.

### Changed

- A story now counts as seen as soon as it shows, as in Instagram's app (it took about a second on screen), so a
  quick tap past the newest one no longer leaves its ring new.

### Fixed

- Opening a chat where someone reacted to your message now marks the reaction as seen on Instagram too. Before, Ferry
  Messenger showed the chat as read while Instagram's app still had the reaction unread.
- A story posted while Ferry Messenger was in the background now shows its ring when you come back to the app, not
  only once you open that chat or the app restarts.

## [1.11] - 2026-12-11

The iPhone app's 1.10 and 1.11 (Android had no 1.10).

### Added

- Stories of the people you chat with. A ring around someone's picture means they have a story: solid for a new
  one, thin and grey once you've seen it, with a small green star when it's for close friends. Tap the ringed picture
  (in the inbox, at the top of a chat, in Chat Info, or "View Story" on a group member's card or in a chat's ⋮ menu) to
  watch it, reply or like it. As on Instagram, the person can see that you viewed their story; the app says so the
  first time. Rings update when the inbox loads or a chat is opened.

### Changed

- Your own pictures no longer have a ring in the account's colour. With two or more accounts, the small badge says
  which account a picture is: your accounts at the top of the inbox and the signed-out banner now have it too. With
  one account there is no badge and no account label under a chat's name.
- The login screen now says it's Instagram's own login page, and that Ferry Messenger never sees or stores your
  username or password, only the session Instagram gives it, kept on your phone.

### Fixed

- "Load video" on a story someone shared in a chat.

## [1.9] - 2026-12-02

The iPhone app's 1.9.

### Added

- Leaving a chat keeps what you were writing: the text, the message you were replying to or editing, and attached
  photos and videos are still there when you come back. The chat moves to the top of the list with a red "Draft:"
  until you send or clear it. Closing the app clears drafts.

## [1.8] - 2026-11-18

The iPhone app's 1.8.

### Added

- Ferry tells you when there's a new version, with a banner in the inbox: tap **Update** and it downloads and
  installs it, or **Later**. It looks once a day, only while the app is open; turn it off with **Check for updates** in
  Accounts.

### Fixed

- After an update, Ferry reconnects in the background on its own, so notifications keep coming without opening it first.

## [1.7.1] - 2026-11-17

The first version for friends: what the iPhone app has up to its 1.7.1.

### Added

- Log in to Instagram on its own web page, inside the app.
- The inbox: every account's chats in one list, newest first, with who wrote last, an unread dot and the time. Each of
  your accounts has its own colour and letter, and the chips at the top show one account's chats at a time.
- Folders, top right: General (business and creator accounts), Requests and Archived. New message requests show as a
  card at the top of the list, with who's waiting but not what they wrote.
- Search your chats by name.
- Open a chat to read it: your messages in your account's colour, replies, reactions, edits, unsent messages, "Seen",
  and in groups who wrote what and who has seen it. Scroll up for older messages.
- Write back: send a message, reply to one, react (long press, or double tap for a heart), edit within 15 minutes,
  unsend, copy. Your message shows at once; if it can't be sent, tap it to try again. The other side sees when you're
  typing.
- Message requests: accept, delete, or reply (which accepts). Until you do, they don't see that you've read them.
- Archive a chat (long press, or the ⋯ menu in the chat). It's on this phone only, and a new message brings it back.
- New message: choose which of your accounts it's from, search Instagram for someone and start the chat.
- Stickers and GIFs from Instagram's GIPHY picker are named as such, instead of "a message Ferry can't show".
- A chat that opens unread shows where the new messages start, even when only the newest has arrived.
- Photos, videos, GIFs, stickers and voice messages show in the chat; tap one to see it full screen or play it. Shared
  reels and stories load when you tap them. Photos and videos sent together show as a pile you can open.
- Send photos, videos and GIFs (the + in the message bar), and voice messages (tap the mic, or hold it). Where a photo
  was taken never leaves your phone: location and other details are removed first.
- A welcome screen, and after each login a name, colour and mark for the account, so its chats are easy to tell apart.
- The welcome screen shows Ferry's ferry crossing the sea with two accounts aboard, and logging in, connecting, naming
  an account, adding another and the Accounts pages look as they do on the iPhone. The login page says when it's
  loading and connecting, and offers "Try again" when it can't connect.
- The rest of the app looks as it does on the iPhone: Delete and Accept under each message request in the Requests list;
  Chat Info and New Message on the same grey page and cards in light and dark; the inbox's banner with the account's
  picture, "Can't reach Instagram" with Try Again when the first load can't connect, a darker Archive swipe, and the
  requests card ending in "+2" instead of cutting a name; photos, videos and cards shaped like their bubble, a solid play
  button on voice messages, an error sign on "Not sent", a one-line signed-out bar in a chat, and the account's colour on
  the voice message's Send and held microphone. The app opens on a dark window in dark mode, and on the launch colour
  before Android 12.
- Accounts: see each account's state, rename it or change its colour and mark, log in again when Instagram signs you
  out (a banner and the chat say so), or remove an account from this phone.
- Notifications for new messages, saying which of your accounts each one is for. Ferry stays connected in the
  background for this, with a quiet notification of its own; message requests and General don't notify.
- The app has Ferry's icon (the ferry with two speech bubbles) and its launch screen.
- A chat with many new messages opens where they start, under the last one you read. A button takes you to the newest
  message, with how many arrived since.
- Listen to a voice message before sending it: tap the mic, then Stop, play it back, and Send or delete it.
- Touch and hold a message for big buttons with the reactions you used last, and "+" for any emoji.
- Search sits at the bottom of the inbox, next to the new-message button.
- Your login stays on this phone, encrypted, and out of backups.
- Chat Info: tap a chat's name at the top to see which of your accounts it belongs to, a group's members, their
  Instagram profiles, and Archive.
- Tap someone's picture in a group chat, or a member in Chat Info, to see a bigger picture, their name and @handle, and
  open their Instagram profile.
- Share a photo from the full-screen viewer. Photos and videos sent together have Share All: touch and hold them.
- The video player looks and works as on the iPhone: close and sound on/off at the top, a thin bar to skip through, and
  at the bottom who posted a shared reel (with Open in Instagram), its caption (tap it for the rest), and who shared it
  and when, with your account's tag. Swipe down or up to go back to the chat.
- Swipe a chat left to archive it, or to bring it back from Archived.
- Pull down the chat list to reconnect an account that couldn't connect.
- Touch and hold an account in Accounts, then drag it, to change their order.
- A link's preview shows its picture, and a tap on it opens the link.
- Touching and holding a message brings up the reactions sooner.
- When someone reacts to your message, the chat moves to the top of your inbox, unread, and says "Liked a message" or
  "Reacted 😂 to your message", as in Instagram. Reactions don't send a notification.
- Photos and videos taken with Instagram's own camera in a chat show as photos and videos when they're kept in the
  chat.
- Every message shows its time in the bubble, and each day starts with a chip ("Today", "Yesterday", then the weekday and date).
  While you scroll, the day floats at the top and goes a second after you stop.
- With TalkBack, each message says who sent it and when.
- Links in messages, yours and theirs, are underlined and open when tapped. Touching and holding a message with a link
  still opens its menu, and with TalkBack each link is one of the message's actions.
- Reactions hang a little lower, so the message's time stays readable, and a row of reactions wider than a short
  message of yours no longer moves the message out of line.
- Swipe a message to the right to reply to it.
- Mark a chat as unread from the chat list: swipe right on it, or touch and hold it. This is on this phone only;
  Instagram isn't told, and its own app still shows the chat as read.
- Pick up to 10 photos and videos at once with +, or paste them into the message field or insert them from the keyboard.
  They're sent one after another, in the order you picked them, and then your text.
- Take a photo or record a video with the camera from + in a chat (Take Photo, Record Video, Choose from Library).
  Ferry doesn't need permission to use the camera.
- Turning the phone, switching to dark mode or changing the text size keeps you in the chat, with what you were
  writing.
- The chat list shows a new message as it arrives: the row's words, time and unread dot change at once.

### Fixed

The iPhone app's 1.7.1.

- A link's preview card showed l.instagram.com or l.facebook.com, Instagram's redirect, instead of the site's address,
  and opened the link through that redirect. It now shows the site and opens the link itself.
