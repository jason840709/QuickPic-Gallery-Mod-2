<p align="right">
  <a href="README.md">繁體中文</a> · <strong>English</strong>
</p>

<p align="center">
  <img src="assets/QuickPic-icon.png" width="132" alt="QuickPic Gallery Mod II icon">
</p>

<h1 align="center">QuickPic Gallery Mod II</h1>

<table align="center">
  <tr>
    <td align="center">
      <strong>My goal is to build the fastest image viewer in the world.</strong><br><br>
      QuickPic is an image viewer for Android phones, tablets and e-readers. I kept the familiar controls of classic QuickPic and rewrote the core in Rust. I want photos to appear as soon as you open the app and thumbnails to keep up as you scroll, even with millions of images spread across thousands of folders.
    </td>
  </tr>
</table>

## Why I rewrote QuickPic

The original QuickPic was known for being fast and lightweight. My favorites were **4.5.2 and earlier**. After the acquisition, the app that carried the QuickPic name on Google Play changed substantially.

[WSTxda’s QuickPic Gallery Mod](https://github.com/WSTxda/QP-Gallery-Releases) carried the classic design forward, building on 4.5.2 and continuing through version 10. I picked up that work with versions 11 and 12.

- **Version 11 · Patching the APK** — The app had gone some time without an update, and several bugs remained. I fixed them one by one, but as the patches accumulated, some operations actually got slower. Patches could only take the 4.5.2 architecture so far. I stopped patching after v11.0.29.
- **Version 12 · Rewriting the core** — I worked through the decompiled core one operation at a time, aiming for a 1:1 match with the original behavior in Rust. The first port ran at about the same speed as the old app. Once I could build and maintain the entire app from source, I could change how it scans folders, caches thumbnails and preloads images. That’s where the bigger speed gains came from.

## Download and choose an edition

| Edition | What you get |
| --- | --- |
| **[Rust edition](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/latest) (recommended)** | v12.5.3. Rebuilt around the original QuickPic logic, then optimized for startup, scrolling and large libraries. Runs natively on 64-bit ARM and 32-bit ARMv7. |
| [Classic patched edition](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/tag/v11.0.29) | v11.0.29. The last version made by decompiling and patching the original APK. |

Both editions run on Android 5.0 or later and can be installed side by side. Settings don’t transfer automatically between editions. Within the same edition, install updates over the existing app.

## Faster startup and scrolling

- **Opening the gallery.** QuickPic prioritizes enough album covers to fill the screen. When resources allow, it loads several albums in parallel.
- **Adding folders.** Newly discovered folders get priority during scanning, so recent photos and comics can appear sooner.
- **Scrolling and turning pages.** Visible thumbnails load first during fast scrolling. When you flip through several pages, QuickPic decodes the page you stop on before preloading adjacent pages.

### How fast is QuickPic with a large library?

On a Bigme B1051C with 3,681 albums already indexed, **12.5.3 drew the first 20 album covers in 1.7 seconds** and listed 50 albums in 3.1 seconds, measured from the start of the scan.

The tables below highlight 20 improvements measured during the 12.4 series. Each row compares the same task before and after optimization. [See the 12.4.3 release notes](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/tag/v12.4.3).

| Opening the gallery and scanning albums | Approx. speedup |
|:--|--:|
| First full scan of 500,000 photos in 5,000 folders | **5×** |
| Rescan 500,000 photos after reopening | **4×** |
| Load the first 20 albums after reopening | **2×** |
| Show a newly added album after reopening | **3×** |
| Show the first available album with a simulated SD card delay | **3×** |
| Check 5,000 unchanged folders | **2×** |

| Searching 12,000 filenames | Approx. speedup |
|:--|--:|
| Search for “漫畫” | **16×** |
| Search for “812” | **13×** |
| Search for “page” | **2×** |
| Search for “漫畫p” | **2×** |
| Find the last photo by filename 25 times | **2×** |

| Organizing photos and albums | Approx. speedup |
|:--|--:|
| Sort by creation date | **44×** |
| Sort by modification date | **27×** |
| Initialize numeric filename sorting | **19×** |
| Read the file list and sort by modification date | **11×** |
| Sort by file size | **2×** |
| Insert albums in descending order of creation date | **3×** |
| Insert albums in ascending order of modification date | **3×** |
| Read a JPEG header 5,000 times | **6×** |
| Check 5,000 file paths after folder deletion | **13×** |

## Reading & E-Paper Features

- **Zero-animation page turns (animations kept for GIF/WebP)** Under slideshow animation settings, you can set page transitions to **None** to cut out flicker while keeping animated GIF and WebP playback intact.
- **Reading and e-paper settings** (`Settings → Reading and e-paper`):
  - **Tap-to-turn zones** Six tap-zone layouts with reversible directions for comfortable one-handed reading.
  - **Page counter** Track your place cleanly across long comics or image sets.
  - **Reader Mode** Waits until the next page is ready before swapping frames to reduce mid-load flicker on e-paper screens, at the cost of a slight pause between pages (see [READER_MODE.md](READER_MODE.md)).
  - **E-ink rendering optimization** Defaults to original display. Optionally switch to Area Averaging or Lanczos3 downscaling for sharper line art and halftones (see [EINK-RENDERING.md](EINK-RENDERING.md)).
- **E-reader screensaver cropping** Crop standby screensaver images directly from an image's **Set as** menu, with customizable dimensions and output folder. Supports compatible BOOX devices, the Bigme B1051C, and PNG export (see [SCREENSAVER.md](SCREENSAVER.md)).

## Everyday Gallery Tools

- **Album source switching & memory** Switch between album sources and remember your last selection.
- **Reorderable action buttons** Drag and drop quick-action buttons to fit your workflow.
- **Settings export & import** Save your preferences and load them on another device or fresh install.
- **Hidden albums & slideshow intervals** Keep private folders out of sight and tune slideshow timing.
- **Complete folder deletion** Deleting an entire folder also removes non-image files, hidden files, and subfolders inside it—double-check before confirming.

## Documentation

| Document | Description |
| --- | --- |
| [FAQ.md](FAQ.md) | Frequently asked questions and troubleshooting |
| [CHANGELOG.md](CHANGELOG.md) | Release history and version notes |
| [READER_MODE.md](READER_MODE.md) | How Reader Mode reduces e-paper flicker and its trade-offs |
| [EINK-RENDERING.md](EINK-RENDERING.md) | E-ink rendering and scaling algorithm options |
| [SCREENSAVER.md](SCREENSAVER.md) | Guide to cropping e-reader screensavers |
| [VALIDATION.md](VALIDATION.md) | Test procedures and coverage |
| [BUILDING.md](BUILDING.md) | Build notes |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Bug reports and how to contribute |

## Author & Licensing

Maintained independently by **Jason Chen** as an unofficial continuation of [WSTxda's QuickPic Gallery Mod](https://github.com/WSTxda/QP-Gallery-Releases). See [CONTRIBUTORS.md](CONTRIBUTORS.md) for contributors.

Version 12 uses Rust for the rewritten core and Java for the Android interface and some of the app logic. I’ll publish the full source once I’ve confirmed that I have the rights to do so. See [LICENSING.md](LICENSING.md) for details.
