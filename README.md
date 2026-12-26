# Donut Tracker (Fabric, Minecraft 1.21.11) - UNTESTED FIRST DRAFT

## Build (Minecraft 1.21.11, Fabric, Yarn)
I could not compile in my sandbox, so build it yourself with either route:

**A) GitHub Actions (no installs):** make a free GitHub repo, upload this whole folder (keep `.github/`),
open the Actions tab > "build" > the latest run > download artifact `donut-tracker-jar` (zip containing the jar).

**B) Locally:** install JDK 21 and Gradle 9.2.1, run `gradle build` in this folder; the jar is in `build/libs/`
(use the one without `-sources`).

Put the jar in `.minecraft/mods` with Fabric Loader 0.18+ and Fabric API for 1.21.11.
If a version in `gradle.properties` is rejected, take the current ones from https://fabricmc.net/develop/ .

## Use
- **Right Shift** opens the GUI (rebind in Controls > Donut Tracker). Tabs: HUD, Look, Tracking, Streaming. In the move screen, drag a HUD and use the mouse wheel to resize it.
- Profit HUD shows StrafeCow + your skin head, net profit (session / today / lifetime), per-hour rate,
  payments / auction / orders breakdown, In/Out tally, last transaction and floating +/- numbers.
- Commands: `/dt gui`, `/dt test 300m` (fake popup), `/dt sim pay_in 5m` (fake transaction, session only),
  `/dt log` (unmatched money lines), `/dt debug`, `/dt found <name>`, `/dt resetrules`, `/dt reload`.
- Config: `.minecraft/config/donuttracker.json` (the `rules` list holds the chat regexes).

## IMPORTANT: chat rules
Payments: `Name paid you $5M` is confirmed wording. The auction-bought/sold and /orders lines are BEST GUESSES.
Do a real auction buy/sell and an order, then open `/dt log` (or Tracking > Money Log), press Copy all, and send the
lines to get the rules fixed. Rules are anchored with `^` so players can't fake money lines in public chat.
## Giveaways
1. GUI > Giveaways & Games. Enter keyword (default `!strafecow`), Twitch channel, YouTube live video ID + API key.
2. Click Connect Stream Chats, then set Entries: OPEN. Viewers type `!strafecow TheirMinecraftName`.
   (One entry per viewer per platform; re-typing replaces it; a MC name can only be claimed once.)
3. Pick a game, Start Game. Messages go to the GUI log and, if enabled, to Minecraft chat (rate-limited).
   The mod never pays anyone - pay the winner yourself.
- **YouTube** uses the Data API; each poll costs quota (default 10,000 units/day, ~5 per poll, polled every 8s+).
  Connect only while a giveaway is running.
- **TikTok** has no official chat API. `tiktok-bridge/` uses the unofficial `tiktok-live-connector`:
  `cd tiktok-bridge && npm install && node bridge.js yourTikTokName`. It pushes chat to the mod on 127.0.0.1:8765.
- Games are capped at `maxGamePlayers` (default 10) randomly drawn from entrants to keep chat spam sane.
- Hide & Seek: random seeker, hide timer, seek timer; mark finds with `/dt found <name>`.
