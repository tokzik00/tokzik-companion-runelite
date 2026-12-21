# Tokzik Companion

Plugin Hub review candidate for standard RuneLite. This source tree contains only the in-client component. There is no launcher patch, bundled client, network service, external program invocation, game input, chat modification, scouting or overlay.

After approval, install from Plugin Hub and enable local export in the plugin settings. Continue to select a character and play normally via Jagex Launcher. The plugin reads the logged-in player's own skill levels and XP, quest states, diary flags, selected observed equipment, personal KDR changes, personal Wilderness visit totals, deaths, supply changes, and confirmed loot events. Observations do not establish ownership or Bronzeman eligibility. Missing-item and supply estimates are not proof of loss. No opponent names or positions, player name, current world or region are exported.

The optional export is off by default. A single local JSON snapshot in .runelite/plugin-data/tokzik-companion/tokzik-tracker.json is replaced roughly every three seconds on a bounded background worker. The desktop companion is separate. The local snapshot includes pseudonymous identifiers and progress and must be kept private. The optional Bronzeman link is disabled by default. Enable it only to let the desktop component match a local unlock file. Account switches reset the session. Closing the client or disabling export stops updates. The last snapshot remains on disk until removed or replaced. A reader must reject stale snapshots after 15 seconds.

## Review checks

Run gradle clean test jar with Java 21 and Gradle 8.14.3. Java source targets release 11. CI checks the reference client and latest release. Tests use synthetic character changes, quest scanning, item observations and privacy checks. Verify live client event ordering, export directory permissions, logout, character switching, loot events and desktop integration on an approved test installation before release. No Plugin Hub approval is claimed.
