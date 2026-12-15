# Setter Manager

A dual-pane file manager designed for tablets and phones. On tablets in landscape it uses a sidebar with left/right dual panes; on phones and in portrait it switches to a drawer sidebar with single-pane browsing. Appearance follows the system light/dark mode by default, with multiple light and dark color schemes and three glass effects (No Glass / Soft Glow / Liquid Glass, Soft Glow by default), all with rounded corners.

- Package: `com.settermanager.poli`
- Version: 1.6.0 (versionCode 32)
- Requirements: Android 7.0 (API 24) or later, targetSdk 34
- Tech stack: pure Java programmatic UI, no third-party libraries
- Language: Simplified Chinese / English / Follow system (default: Simplified Chinese)

Setter Manager is an independently developed file management tool.

- Developer: [Yuyu-Eric](https://github.com/Yuyu-Eric)
- QQ: 3953430260 (QQ mail: 3953430260@qq.com)
- Email: 19055350973@163.com
- Normal edition repository: https://github.com/Yuyu-Eric/SetterManager
- FFmpeg edition repository: https://github.com/Yuyu-Eric/SetterManager-FFmpeg
- 中文说明: [README.md](README.md)

## Two editions

The normal and FFmpeg editions live in two separate repositories sharing the same source tree; both can be installed side by side:

| Edition | Package | App name | Notes |
| --- | --- | --- | --- |
| Normal | `com.settermanager.poli` | Setter管理器 | Under 200 KB, no FFmpeg, see [`normal/`](normal/README.md) |
| FFmpeg | `com.settermanager.poli_ffmpeg` | Setter管理器 FFmpeg版 | Bundled FFmpeg arm64; tap an audio/video file to convert, also in long-press menu and Toolbox, see [`ffmpeg/`](ffmpeg/README.md) |

Build both with `./build-variants.sh` (set `SETTER_KEYSTORE_PASS` first; the FFmpeg edition also needs `ffmpeg-bin/arm64-v8a/libffmpeg.so`).

## Installation

1. Install the APK for the edition you want: `Setter管理器.apk` / `setter-manager.apk` (normal, under 200 KB) or `Setter管理器-FFmpeg版.apk` / `setter-manager-ffmpeg.apk` (FFmpeg edition, arm64 only). If Android warns about unknown sources, allow installs from that source.
2. On first launch, grant "Allow management of all files" when prompted. Without it the app still opens, but some folders stay hidden.
3. Updates install over the old version with the same signature; settings and data are kept. The two editions have different package names and can coexist.
4. Language defaults to Simplified Chinese; switch to English in Settings (简体中文 / English / Follow system).

## Audio/video conversion (FFmpeg edition)

The FFmpeg edition bundles FFmpeg 7.1.5 (arm64) for format conversion. The Convert entry is easy to find:

- Tap an audio file (mp3 / flac / wav / ogg / m4a / aac, etc.): the player page has a prominent **Convert format** button with a drawn icon.
- Tap a video file (mp4 / mkv / mov / webm, etc.): the player page has a **Convert / extract audio** button next to Full screen.
- Long-press an audio/video file: the menu contains the same Convert entry near the top.
- Toolbox: the top two entries are **Audio format conversion (FFmpeg)** and **Video conversion / extract audio (FFmpeg)**.

On the conversion page, follow the three steps: 1) choose the output format (audio: MP3 / AAC / M4A / WAV / FLAC / OGG; video: extract MP3/M4A audio or convert to MP4), 2) choose the bitrate (128 / 192 / 256 / 320 kbps; higher means better quality and a larger file), 3) tap **Start converting**. Progress is shown and conversion can be cancelled. Results are saved to `Download/Setter转换` with the correct extension and audio/video icon in the file list; the completion dialog can play the result or open its folder.

### About ncm files

`.ncm` is NetEase Cloud Music's encrypted format. FFmpeg cannot decode ncm directly, so Setter Manager does not pretend to convert or play it. Tapping an ncm file shows a notice explaining this, with options to view file details, share it, or open it with another app. Decrypt the ncm file to mp3/flac first, then tap the decrypted file here and use **Convert format**.

## Features

- Independent left/right dual-pane browsing with a draggable divider and tap-to-enter paths; touching, scrolling, tapping or long-pressing either pane makes it the active pane, with the selection border and bottom status in sync; with two fingers operating both panes at once, both panes show the active border and the bottom status reads "Both panes (simultaneous)" with both paths
- Prominent search: permanent top-bar and sidebar entries; search the current folder or all internal storage; filter by keyword and type (all / folders / images / videos / audio / documents / archives / APK); background search with cancel, up to 500 results, tap to open, long-press for menu, locate in folder
- Tap a file for in-app viewing: APK viewer (icon, package, version, permissions, signature SHA-256, install/uninstall, extract icon), image preview and wallpaper, audio playback, video playback (immersive landscape full screen, seek bar, 0.5/1/1.5/2x speed, double-tap sides to seek 10s, swipe up/down for brightness/volume, position kept when exiting full screen), ZIP contents with single-item extract, text/XML viewing and editing (syntax highlighting, formatting, UTF-8/GBK/UTF-16 auto-detection, binary XML restored read-only; JSON/USTX/YAML and other text formats open in-app) and file details; system UI only for Share / Open with another app
- Multi-select, select all, invert selection; copy, cut, paste, move to other pane, rename; rich long-press bottom glass menu
- File Health Check: large files, possible duplicates, empty folders and file-type breakdown with cleanup suggestions
- Time Machine: recently modified files grouped by today / yesterday / this week / earlier
- Space Map: top-level folder sizes as bars with percentages, tap to open
- Favorites, Clipboard Inbox (save clipboard text as files with history), Holding Box (deletions go here by default, with restore and permanent delete)
- Toolbox: (FFmpeg edition) audio/video conversion at the top, batch rename, image resize, hash checksums, ZIP compress/extract, Quick Notes text editor, Command Console, LAN Sharing, Activity Log
- App Overview: app list, search, sort, details and APK extraction
- Appearance: follows system by default, light/dark switchable in Settings; light schemes include Pure White, Mist Blue, Rose Pink, Mint, Lavender, Peach and Cream; dark schemes include Pure Black, Deep Sea Blue, Charcoal, Deep Purple, Forest Green, Wine Red and Midnight; three glass effects
- Auto-detects resolution, density, smallest width and orientation for responsive layout; portrait drawer sidebar slide animation with drag gestures, animated resident sidebar in tablet landscape
- File Access Permission center: one-tap all-files-access grant with auto-refresh, per-folder SAF authorization for Android/data and Android/obb, Root read-only browsing

## Build

Requirements: JDK 17 and Android SDK platform android-34 with build-tools 34.0.0 (default path `~/workspace/android-sdk`, editable in `build.sh`).

```bash
export SETTER_KEYSTORE_PASS="your signing password"
./build.sh            # normal edition only
./build-variants.sh   # both editions (FFmpeg edition needs ffmpeg-bin/arm64-v8a/libffmpeg.so, see ffmpeg-bin/FFMPEG-BUILD.md)
```

Outputs: normal `Setter管理器.apk` / `setter-manager.apk` / `setter-manager-v1.6.0.apk`; FFmpeg `Setter管理器-FFmpeg版.apk` / `setter-manager-ffmpeg.apk` / `setter-manager-ffmpeg-v1.6.0.apk`.

The launcher icon is an original colorful liquid-glass droplet design: adaptive icon `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` (foreground `drawable/ic_launcher_foreground.png` over a gradient background), with per-density `mipmap-*/ic_launcher.png` for older systems. Text-only snapshot pushes may omit the binary icons; make sure they exist before building a clone.

The output is a signed APK. Signing uses a local self-signed keystore (not committed to the repository; the password is passed via the `SETTER_KEYSTORE_PASS` environment variable and must never be written into scripts). Updates must be signed with the same key.

## Permissions

| Permission | Purpose |
| --- | --- |
| All-files access (MANAGE_EXTERNAL_STORAGE) | Browse and manage files on device storage |
| Read/write external storage (older Android) | File access on Android 10 and below |
| Network and network state | LAN Sharing |
| Query all packages (QUERY_ALL_PACKAGES) | App list in App Overview |

All data stays on the device; the app does not collect or upload user data. LAN Sharing only runs when started manually; use it only on trusted networks.

## Known limitations

- Normal edition views/extracts ZIP / TAR / TAR.GZ / GZ; use the FFmpeg edition for 7Z / XZ / BZ2 / TAR.XZ / TAR.BZ2 / RAR (RAR4 and password-protected; RAR5 may fail with a prompt)
- Text editor limit 2 MB; search results capped at 500
- LAN Sharing supports browsing and downloading only, no upload; the service stops if the app is killed by the system
- Command Console has no root access; folders must be compressed to ZIP before sharing
- Duplicate detection in File Health Check uses size and file-header sampling; confirm before deleting

## Changelog

### v1.6.0 (2026-12-15)

- Frost/fog moved to the right place: not over the dual panes, but at the bottom of the left sidebar, above the Settings and Dark buttons, where the sidebar list fades out.
- Settings and Dark buttons are now full pill/capsule shapes (corner radius = half the height, 26dp), no longer squarish; the file-access permission box and every sidebar box use the same capsule corners.
- Every popup, Settings included, now has a fully opaque background (window, decor and content layers), so text never overlaps what is underneath.
- Removed the four file-access permission buttons from Settings.

### v1.5.6 (2026-12-15)

- Removed the yellow edge refraction: folders at the list edge and dragged glass no longer glow yellow.
- The top dual-pane button bar frame is now rounded, matching the sidebar/bottom bar (20dp).
- All popups now have an opaque frosted background; text no longer overlaps the content underneath.

### v1.5.5 (2026-12-15)

- Liquid Glass buttons can be long-pressed and dragged sideways: they stretch with your finger, the highlight follows, and they spring back on release. No frame.
- Yellow edge refraction: folders scrolling to the top/bottom edge and glass dragged near an edge glow yellow, stronger the closer they get.
- Removed the square black shadow outside rounded corners (buttons/dialogs); content is clipped to the rounded corners.
- Long-press the centre divider for 5 seconds to lock the split against accidental drags; long-press 3 seconds to unlock, with a small lock indicator.
- Panel frames are back as liquid-glass refraction edges (white/cyan/violet-blue), not grey; Liquid Glass is clearly visible in light mode.
- Comfortable layout proportions restored, all buttons get a transparent glass outline; settings single-choice is mutually exclusive.
- Fixed the refresh icon (arrowhead now meets the arc); tapping it spins once.

### v1.5.4 (2026-12-15)

- Removed the thick frame around the active pane. It looked heavy; the pane in use now just gets a small dot before its label and a slightly brighter background. Two fingers on both panes means both get a dot. The status line at the bottom is unchanged.
- The single-pane switch buttons and selected files no longer get an outline either — a darker background and the checkbox are enough.
- Toned down the coloured glow in the background. The last version was a bit much to look at for long; the glass is still there, just calmer.
- Picking pure white and still getting a gradient was wrong; fixed. Pure white is pure white and pure black is pure black now. If you want a gradient, pick one yourself under Settings > Background colour — a few presets, or choose your own 2-3 colours.
- Added edge refraction/dispersion and a specular highlight to the glass, following the open-source AndroidLiquidGlass and Liquid-Glass-Android projects; licences are in the repo LICENSES folder.
- Layout redone to stock Android Material sizing: app bar, navigation drawer items, pill buttons, round icon buttons, list row height and spacing. The glass stays in the panel finish.
- Portrait phones got their own pass: the top bar is no longer crammed with icons, and drawer width, bottom pane switch and list spacing follow phone sizes.
- Launcher icon is back to the transparent 1.3.0 one, untouched — no backing plate, no highlight. New splash animation, about a second and a half, tap to skip, can be turned off in Settings.
- Three layouts in Settings: stock Android (default), simple side navigation, and bottom navigation with cards. Your choice is remembered.

### v1.5.2 (2026-12-15)

- Liquid Glass redesign: an aurora color backdrop (cyan/violet/pink/mint glows) shows through translucent frosted-glass panels with a dome highlight, diagonal sheen, refraction edge light (bright top, dark bottom) and a colored bottom refraction; sidebar, top bar, both panes, bottom action bar, bottom sheets, buttons and text fields are all glass with floating rounded shadows
- Liquid Glass is now the default (one-time switch on upgrade); Settings can switch back to Soft Glow or No Glass, the three modes look clearly different and include a preview strip; Pure White/Pure Black keep the aurora backdrop so the glass stays visible
- Pressed buttons deepen with a lit edge; selected rows, pane labels and the divider handle are glass too; fixed double sheet backgrounds and rectangular shadows
- Performance: static glass drawing, no per-frame live blur, list rows carry no glass, scrolling stays smooth

### v1.4.13 (2026-12-14)

- FFmpeg edition: prominent Convert buttons (drawn icon) in audio/video viewers, long-press menu and toolbox top
- ncm files: honest notice that ncm is NetEase encrypted format and FFmpeg cannot decode it directly; decrypt to mp3/flac first
- Conversion page: 3 clear steps; done dialog can play the result or open its folder; outputs show correct audio/video icons

### v1.4.12 (2026-12-14)

- Emergency fix for the FFmpeg edition crashing on launch: use fully-qualified Activity/Provider class names under the dual-install package name; optional startup initialization now degrades gracefully
- Removed the unused authorization module: no more authorization prompts; restricted folders use all-files access, per-folder SAF authorization, and Root read-only browsing

### v1.4.11 (2026-12-14)

- Fixed XML files not opening: tapping an XML opens the in-app text viewer/editor with syntax highlighting (tags/attributes/values in different colors), indent formatting, copy-all, share and open-with; UTF-8, GBK/GB18030 and UTF-16 encodings are auto-detected and preserved on save
- Android binary XML (such as AndroidManifest.xml inside an APK) is parsed back to readable XML read-only (string pool plus tag/attribute parsing), with a hex preview fallback instead of crashing
- JSON, TXT, MD, LOG, INI, CFG, PROPERTIES, YAML/YML, HTML, CSS, JS, Java, Kotlin, Python, Shell, CSV, USTX and other text formats open in-app; unknown extensions are sniffed by content and oversized text is previewed truncated read-only
- Archive support expanded: normal edition adds TAR / TAR.GZ / GZ viewing and extraction (ZIP already supported) with path-traversal protection; FFmpeg edition also extracts 7Z / XZ / BZ2 / TAR.XZ / TAR.BZ2 / RAR (RAR4 and password-protected) and compresses to 7Z / TAR.GZ, with a password prompt and an unsupported-format prompt when RAR cannot be extracted
- New FFmpeg edition (package `com.settermanager.poli_ffmpeg`, installs alongside the normal edition) with audio conversion and video conversion/audio extraction in the Toolbox
- File details now edit owner permissions (read/write/execute toggles, chmod on save, refreshed in place); system/restricted folders require Root authorization with a confirmation, and failures are explained
- Fullscreen video controls: top title bar (file name), resolution/quality label (e.g. 1920x1080 - 1080P), Fit/Fill/Stretch aspect modes, and a visible speed button in fullscreen; all bars hidden by default for immersive viewing, tap to show, tap again to hide, auto-hide after 3 seconds
- New Open Source Licenses page listing each third-party component's real license and source link; full license texts live in the repository LICENSES folder
- Bottom sheets now move smoothly with the input method: panels (search, rename, create, path input, notes, command console) rise with the keyboard and settle back smoothly instead of dropping

### v1.4.10 (2026-12-14)

- Portrait/drawer sidebar now slides in and out (about 280ms decelerate) with scrim fade, left-edge swipe to open, drag-to-follow with snap, and animated close on scrim tap; tablet landscape resident sidebar expand/collapse is animated too (width animation without squeezing content)
- Dual-pane divider refined to a 1-2dp hairline with a small central capsule handle, themed colors (light gray on Pure White, soft matching tones on color schemes, dark gray in dark mode); visually thin with a 12dp touch target and highlight while dragging
- New File Access Permission center (sidebar and Settings): all-files-access status with one-tap grant and auto-refresh on return; restricted folders show clear grant guidance
- Android/data and Android/obb can be browsed after per-folder SAF authorization (persisted)
- Root read-only browsing when su is available; without root the app explains the limit and explains the limit. Privileged mode is read-only by default: no deleting or writing system folders

### v1.4.9 (2026-12-14)

- About page and documentation wording streamlined to focus on Setter Manager itself

### v1.4.8 (2026-12-14)

- Two-finger dual-pane control: touches are tracked per pointer for each pane; when two fingers are truly down at the same time, one on each pane, both panes show the active border and the bottom status reads "Current: Both panes (simultaneous)" with both pane paths; lifting one finger returns to a single active pane (the still-touched / last-touched pane), and lifting all fingers keeps the last-touched pane; rapid alternating taps are not mistaken for simultaneous touch
- While both panes are operated at once, each pane scrolls and taps independently; actions that depend on the active pane (New, Paste, search scope, etc.) follow the last-touched pane

### v1.4.7 (2026-12-14)

- Fixed active-pane mismatch: previously only tapping the pane-head label switched the active pane, so scrolling or working in the right pane left the border and bottom status on the left; now touching anywhere in a pane (file tap/long-press, list scrolling, blank area, pane-head buttons) switches the active pane with border and status in sync, without affecting opening files or scroll gestures, symmetric for both panes
- New, Paste, search scope, Move to other pane, the bottom action bar and Back-key up navigation all follow the real active pane; the active pane survives rotation, split-ratio changes and restart, and phone single-pane switching stays in sync
- New launcher icon: a colorful liquid-glass droplet (original design, color gradient with glass highlight, adaptive icon included); new startup animation where the droplet spins and morphs into the launcher icon with the app name fading in, about 1.5s, tap to skip, can be turned off in Settings (on by default)

### v1.4.6 (2026-12-14)

- Video playback now supports true full screen: tap Full screen for immersive landscape playback (status and navigation bars hidden, video fit to screen with black bars), with play/pause, seek bar, time, speed control, tap to show/hide controls with auto-hide; exiting full screen (or pressing Back first) restores the original orientation and keeps your playback position
- Video gestures and speed: double-tap left/right to seek back/forward 10 seconds, swipe up/down for brightness (left half) / volume (right half), 0.5/1/1.5/2x playback speed

### v1.4.5 (2026-12-14)

- Fixed the Toolbox and top-right More menu still dropping from the middle: long menus are height-capped before showing, so they slide in from and sit flush with the bottom
- Every dialog is now a bottom sheet with no exceptions, including file details, search results, Notes and Space Map

### v1.4.4 (2026-12-14)

- Up navigation can reach `/storage/emulated`, `/storage` and the system root `/`; More and pane-head menus add Root / Internal storage entries and typed-path jumps; unreadable folders show a hint and Up returns
- Every dialog now slides in from and sits flush with the screen bottom (no gap, rounded top): More, Settings, Favorites, Recent, history, Toolbox and its tools, About, changelog, search, long-press menu and file viewer are no longer centered or dropping from the middle
- Default light scheme is Pure White and default dark scheme is Pure Black; manually chosen schemes are kept

### v1.4.3 (2026-12-14)
- File viewer and long-press menu are now bottom sheets flush with the screen bottom (rounded top, square bottom); Settings, About and other dialogs are strictly centered
- Calibrated the center and size of all line icons for tidier icon-text alignment

### v1.4.2 (2026-12-14)
- Tapping a file now opens an in-app viewer: APK viewer, image preview, audio/video playback, archive contents and file details
- System UI is used only for sharing or opening with another app; richer long-press menu
- Redesigned adaptive pane headers and top bar; no squeezing at any split ratio

### v1.4.1 (2026-12-14)
- All interface icons redrawn: sidebar, top bar, long-press menu, bottom action bar and file list now use unified hand-drawn line icons, with color-coded file types
- Restored the classic launcher icon (`ic_launcher.png`; binary icons may be omitted by text-only snapshot pushes, keep the file for local builds)
- Fixed empty list when navigating above the internal storage root

### v1.4.0 (2026-12-14)
- Added English language support; choose Simplified Chinese / English / Follow system in Settings (default: Simplified Chinese)
- About page now shows developer contact and project repository link

### v1.3.3 (2026-12-14)
- About page now shows developer and project repository link
- Project is now open source; source and changelog are in the repository

See [README.md](README.md) for the full changelog of earlier versions.

## Feedback

Please report issues via [Issues](https://github.com/Yuyu-Eric/SetterManager/issues) in the project repository, with your device model, system version and steps to reproduce. You can also contact the developer on QQ: 3953430260, QQ mail: 3953430260@qq.com, or email: 19055350973@163.com.

## License

Setter Manager itself is open source under the [MIT License](LICENSE).

The FFmpeg edition bundles third-party components, each under its own real license (full texts in the [`LICENSES/`](LICENSES/README.md) folder, also listed in the app under More - Open Source Licenses):

- FFmpeg 7.1.5: LGPL-2.1-or-later (this build enables no GPL/nonfree components such as x264), source https://ffmpeg.org/download.html
- LAME 3.100 (MP3 encoding): LGPL-2.0, source https://lame.sourceforge.io
- libogg 1.3.6 / libvorbis 1.3.7 (OGG encoding): BSD-3-Clause, source https://xiph.org
- Apache Commons Compress / Commons IO / Commons Lang: Apache License 2.0
- XZ for Java: BSD Zero Clause (0BSD)
- Junrar (RAR extraction): UnRar License (extraction only; must not be used to develop RAR compression), source https://github.com/junrar/junrar

The normal edition contains no third-party components.

## Repositories

- Normal edition: https://github.com/Yuyu-Eric/SetterManager
- FFmpeg edition: https://github.com/Yuyu-Eric/SetterManager-FFmpeg
- 中文说明: [README.md](README.md)
