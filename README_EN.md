# XBing

[简体中文](README.md) | **English**

**XBing** is an Android AI agent: give it a goal in one sentence, and the model plans, uses on-device tools, and works across apps to finish the task.

> XBing is maintained by **Xiaobing (小丙)** and is based on the GPL-3.0 open-source project [Eta](https://github.com/Mangi-11/Eta). Copyright in the upstream project and its contributions remains with its authors.
> This project is licensed under **GPL-3.0**. The license text and third-party notices are in [LICENSE](LICENSE) and [docs/THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md).
> Source repository: [Xiaobing-XBing/XBing](https://github.com/Xiaobing-XBing/XBing) · [Updates and downloads](https://github.com/Xiaobing-XBing/XBing/releases)

## What changed in 0.0.10

### Fixes

- Unified brand art and title proportions, matched settings icon and text sizes, and removed the extra tiny tagline from the drawer brand header.
- Switched the splash screen to lossless WebP, recompressed PNG icons without quality loss, and enabled high-quality scaling for brand marks, provider logos, and chat images while keeping their aspect ratios.

### Added

- Reworked page transitions with a short damped spring and added subtle press scale to the main cards for an iOS-like feel.
- XBing checks for updates on launch and shows a reminder dialog with in-app and browser download options when a new version is available.

## What changed in 0.0.9

### Fixes

- Simplified the home screen by removing the four suggestion cards and three capability labels, and unified title and caption sizes.
- Simplified the model provider pages by removing the bonus balance line, shortening entry descriptions, and unifying page titles.
- Removed extra tiny labels from the settings brand banner and reduced font-size levels.

### Added

- The About page now checks for updates, with an in-app download and a browser download.
- Added a source repository entry on the About page.
- Switched the About page update channel to QQ.

## What changed in 0.0.8

### Fixes

- Fixed the colors of switches in the on and off states.
- Unified button colors with the theme.
- Extended the splash screen display and fade-out time.
- Refined interface colors, cards, and icon depth.
- Improved text, card, and border contrast in dark mode.
- Changed permission statuses to green/gray capsules.
- Added a gradient glow and fine border to the settings brand banner.
- Switched the brand mark, splash screen, and app icon to the light XB logo with its original white background; light images now open on a white viewer background; added a View about hint to the settings brand card.
- Added fine borders to settings and About cards.
- Fixed white rectangles appearing behind card content on settings and About pages.
- Signed-in account details are now shown on the model provider page.
- All tools are enabled by default, and the tool list entry is hidden.
- Changed the version history page to a timeline.
- Tool call cards now use type-specific icons and colors.

### Added

- Wallet balance, monthly usage, and monthly tokens after DeepSeek sign-in.
- A View usage entry after DeepSeek sign-in.
- A Top up entry in the wallet card.
- Time-based greetings on the home page.
- The Update details page keeps the full version history from 0.4 onward, and future entries are only appended.
- Messages can now be quoted and replied to, with the quoted content kept in the conversation.
- AI-generated images stay inside the app by default; only Save to gallery writes to the system gallery.

## What changed in 0.7

### Fixes

- Fixed DeepSeek account sign-in.
- The permission page now shows only whether each permission is granted, without descriptions or extra buttons.
- Removed the duplicate About group from Settings.
- Adjusted the overall color palette.
- Removed leftover original-project names and update remnants.
- The Kuaishou entry now shows Xiaobing.

### Added

- The Xiaobing update channel entry on the About page.
- The Update details page on the About page.

## What changed in 0.6

- **DeepSeek account sign-in**: the model provider **Sign in** entry now includes DeepSeek. Sign in with a DeepSeek account to sync DeepSeek models and switch to that provider automatically, with no API key required.
- **About the author**: a thank-you message at the top, the author's Kuaishou homepage (tap to open with no URL shown), then the version and GPL-3.0 license information, using glass cards and icons.
- **Settings and background**: settings groups use translucent glass cards with colored icons on most rows; secondary pages no longer show the screen below; typography is consistent and regular-weight.

## What changed in 0.5

- **Model sign-in entry**: the model provider page now separates **Sign in** from **Custom**. Sign in authorizes with an official ChatGPT (Codex) or Grok account and syncs available models; Custom still takes a Base URL and API key.

## What changed in 0.4

- **New visual language**: a deep-ocean + electric-cyan XBing design system with a rebuilt home, empty state, top bar, sidebar header, chat bubbles, composer, and settings page.
- **A fuller launch sequence**: the splash screen stays visible longer and fades out smoothly.
- **Smoother throughout**: no full-screen glass capture or progressive blur; solid layered surfaces remove heavy off-screen composition. Startup snapshots, streaming coalescing, and background parsing caches remain.
- **Typography and icons**: new global sizes, weights, line heights, and tracking; heavier chat-action icons and a custom bold send arrow.
- **Scheduled tasks removed**: screens, AI management tools, alarm scheduling, boot restore, notifications, database tables, and related permissions have been deleted. Upgrading drops the obsolete tables while keeping other conversation data.
- **Visible branding cleaned up**: brand, notifications, prompts, tool descriptions, and the interface consistently use the XBing name. GPL-3.0 and third-party notices remain in the repository. The About page shows the author, version, update details, and license information.

## Build

Build locally with Android SDK and JDK 25:

```bash
./gradlew :app:assembleRelease
```

The public repository does not contain the release signing key. Official releases are built by the maintainer with protected signing credentials; local developers can set `ETA_RELEASE_STORE_FILE`, `ETA_RELEASE_STORE_PASSWORD`, `ETA_RELEASE_KEY_ALIAS`, and `ETA_RELEASE_KEY_PASSWORD` to sign locally. Without them, the release build is unsigned.

When the maintainer manually runs **Build XBing** in GitHub Actions, signing credentials are injected through repository Actions Secrets. The workflow never publishes a release automatically; releases are created manually after version and signature checks. See [.github/RELEASING.md](.github/RELEASING.md).

> If an older debug-signed test build is still installed, uninstall it before installing 0.4. Uninstalling clears the old test data. Later release builds signed with the same fixed key can be installed over each other.

## Data and compatibility

- Existing conversations, characters, model settings, and MCP configuration are kept. The Room database name and legacy tables are not renamed.
- Installing 0.0.10 over an older version preserves app data; do not uninstall first. Its version code is higher than the previous version, so Android treats it as an upgrade. If installation is rejected because the signature differs, back up in Settings → Data backup, then uninstall, reinstall, and import the backup.
- Obsolete scheduled-task tables are removed on the first 0.4 launch; no other tables are touched.
- Internal package names, some preference keys, the database filename, and backend protocol identifiers keep their historical names for old-data and MCP-client compatibility. They are not shown in the interface.

## Source and license

- Upstream project: [Mangi-11/Eta](https://github.com/Mangi-11/Eta) (GPL-3.0)
- Maintainer: 小丙
- License: [GPL-3.0](LICENSE)
- Third-party notices: [docs/THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md)
- Issues and updates: [GitHub Issues](https://github.com/Xiaobing-XBing/XBing/issues) · [GitHub Releases](https://github.com/Xiaobing-XBing/XBing/releases)
