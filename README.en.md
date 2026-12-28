<p align="right">
  <strong>English</strong> · <a href="README.md">繁體中文</a>
</p>

<p align="center">
  <img src="assets/QuickPic-icon.png" width="132" alt="QuickPic app icon">
</p>

<h1 align="center">快圖 · QuickPic Gallery Mod II</h1>

<p align="center"><strong>An Android gallery tuned for e-readers, E-Ink screens and modern Android</strong></p>

<p align="center">
  Stable <strong>11.0.29</strong> · Development <strong>12.4.48</strong> · Jason Chen
</p>

[Download APKs](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases) · [FAQ](FAQ.md) · [Compare image scaling and contribute](CONTRIBUTING.md#english)

<table align="center">
  <tr>
    <td align="center">
      <strong>Version 12 uses Rust and Java</strong><br><br>
      The reading core uses Rust and the Android interface uses Java. The default branch omits the full version 12 source while redistribution rights are reviewed. See <a href="LICENSING.md">licensing scope</a>.<br><br>
      <sub>Version 12 is a development build. For stable use, choose 11.0.29.</sub>
    </td>
  </tr>
</table>

[12.4.48](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/tag/v12.4.48) fixes missing dot-prefixed folders in Albums and Explorer when Show hidden is on. The Edit icon now matches Share and Delete across all five themes.

## Which version should I download?

| | 11.0.29 (stable) | 12.4.48 (development) |
| --- | --- | --- |
| Status | Stable; recommended for everyday use | Unstable; feedback welcome |
| Core | Historical app code plus this repository's patches | Reading core rewritten in Rust |
| App name | 快圖 | 快圖Eink |
| App icon | Original icon | New icon |
| Package name | `io.github.jason840709.quickpic` | `io.quickpic.eink` |
| Installing | Updates 11.x in place | **Cannot be installed over 11.x**; installs as a separate app, settings are not carried over |
| Download | [v11.0.29](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/tag/v11.0.29) | [v12.4.48](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/tag/v12.4.48) |

> The feature descriptions below mostly cover 11.x. For the detailed differences between 12.2.7 and 11.0.29, see the [release notes](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/tag/v12.2.7).

QuickPic Gallery Mod II is an Android gallery maintained by Jason Chen. It builds on [WSTxda’s QuickPic Gallery Mod](https://github.com/WSTxda/QP-Gallery-Releases), adding viewing controls for e-readers, E-Ink screens and modern Android devices. It works on phones and tablets.

## Project features

### E-readers and E-Ink screens

- Enable **Settings → View → Behavior → Show page numbers** to display a small current/total count at the bottom center, such as 07/50. It is off by default.
- View → Image → E-ink rendering optimization offers area or scale-aware Lanczos3 resampling for reduced static images. Original is the default; reopen the image after changing this setting. Optional modes can increase loading and resampling time and limit zoom detail; see [E-ink sampling notes](EINK-RENDERING.md).
- Choose None for image transitions. New installations also default to no slideshow transition, reducing visual changes between images.
- Enable **Reader mode** in Settings → View → Image to keep the current page until the next complete image is ready, without a blurry preview or loading text. It reduces flicker but increases page-turn delay. Off by default.
- Settings → View → Controls → Tap to turn pages offers six layouts with portrait 3:4 diagrams, including an L-shaped layout. Enable and Reverse checkboxes share the top row. Reverse swaps previous/next actions and updates every diagram. Tap navigation is off by default. Enabled page zones respond on release; repeated taps turn successive pages. Double-tap zoom remains available outside those zones, and swipe, pinch and menu controls keep their native handling.
- Settings switches use distinct on/off backgrounds and a small check mark in the thumb when enabled.
- Screensaver size and menu visibility are grouped under Settings → View → Screensaver settings.
- Edit included and excluded folder paths directly to choose where the gallery looks for images.
- Choose whether to show hidden items at startup under Settings → Security, on by default. Manual visibility controls and existing password protection remain available.

### Slideshows and display intervals

Start a slideshow directly from the viewer. Both phone and tablet toolbars provide slideshow playback and a Slideshow interval button. Delete, edit and share are in the three-dot menu.

New installations display each image for 3 seconds by default. The interval control opens a dialog with 3, 5, 10, 30 and 60 seconds, plus a custom value from 1 to 86400 seconds. The input remembers the last custom value even after switching to a preset. Tap Custom to apply that saved value immediately, or enter a new value and tap Apply custom to save and use it. It sets how long each image stays on screen. Slideshows use the current image list and offer sequential or shuffled playback.

### Folder scanning and date sorting

Scanning explores new or recently changed folders before revisiting known paths, so newly downloaded comics can be found sooner. Creation/added-time and modification sorting are separate choices. Existing files without a reliable creation time initially use modification time; later additions retain their first observed time.

### Deleting images and folders

Local folders in search results support long-press selection, multi-select and select all. When folders are selected, the action menu keeps deletion and select all; image sharing and editing actions are hidden.

Deleting a folder removes the whole directory, including non-image files, hidden files and subfolders. Access to the selected SD-card location must be granted first. Failed or cancelled items remain in the list; after a successful parent deletion, its child albums are removed too.

Individual and selected-image deletion use the available storage permissions and media records to reduce redundant cleanup. Per-image progress remains; no diagnostic report appears after deletion.

### Screensaver images

Open an image, then choose **Set as** from the three-dot menu. The screensaver actions are:

| Action | Purpose |
| --- | --- |
| Set as screensaver (設置為屏保) | Creates a PNG and opens Android’s app chooser directly. Choose an image app, then finish assigning the screensaver in that app or the device settings. |
| Set as B1051C screensaver (設置為 B1051C 屏保) | Uses the corresponding original screensaver component on B1051C firmware 4.8.8 or 4.9.0. The current image becomes a separate 1860 × 2480 PNG before being handed to the system. |
| Set as BOOX screensaver (設置為文石屏保) | Hands the current image to the original BOOX screensaver service. It requires a compatible BOOX system and original components; it is not available on ordinary Android phones. |

Under **Settings → View → Screensaver settings → Show screensaver options** (顯示屏保選項), select the actions to keep and tap Save. Each of the three actions can be shown or hidden, including hiding all three. Wallpaper remains available. Cancel keeps the saved settings.

A clean first installation detects the device once to choose an initial screensaver action. Reopening or updating the app does not repeat detection or overwrite manual choices. Updates from older versions preserve existing choices; the new BOOX action is hidden until enabled manually.

**12.4.47** · Go to **Settings → Reading and e-paper → Screensaver settings → Screensaver folder** to choose where new images are saved. Existing files stay in their original folder.

**11.x** · The general PNG action saves files in `QuickPic-Screensaver`. Under **Settings → View → Screensaver settings → Screensaver image size** (設定屏保圖尺寸), enter a width and height or detect the current screen pixels, then save. QuickPic crops the largest centered area matching the target aspect ratio and resizes it to the exact output dimensions. The default is 1860 × 2480 pixels. Restore defaults (恢復預設) fills in that size; Save applies it.

Direct actions prepare a separate image copy and keep the original. You can cancel before confirming. B1051C firmware 4.8.8 and 4.9.0 use different original components, whose identity and version are checked before use. The BOOX action also requires a supported original service; compatibility does not extend automatically to every BOOX model or firmware. See [VALIDATION](VALIDATION.md) for tested scope.

### Modern Android and animated images

The app supports devices that run only 64-bit apps. Animated WebP and GIF play automatically, while static WebP remains a still image. Turning off image transitions keeps animated-image playback available.

## Installation and use

Download the stable APK from [GitHub Releases](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases) (choose 11.0.29 for stable; 12.4.48 is a development build) and open it in your phone or tablet’s file manager. Grant image or file access when Android requests it, then choose a folder to browse.

Updates to the same app package keep preferences. Older clones use separate packages and need their own setup. Leave off the trailing `/` when editing a folder path.

## Developer and sources

This is an unofficial community project independently maintained by **Jason Chen**.

Follow the [developer guide](CONTRIBUTING.md#english) to compare area and Lanczos3 scaling on your own images, or test folder ordering and date caching. All you need is Python 3 and a JDK.

The upstream project is [WSTxda / QP-Gallery-Releases](https://github.com/WSTxda/QP-Gallery-Releases). This repository provides newly written code, patches, build scripts and tests. The complete historical app source is unavailable. See [LICENSING](LICENSING.md) and [CONTRIBUTORS](CONTRIBUTORS.md) for licensing and credits.

See [FAQ](FAQ.md) for usage, [CHANGELOG](CHANGELOG.md) for releases, and [BUILDING](BUILDING.md) and [VALIDATION](VALIDATION.md) for development and testing.
