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
      <strong>The goal of this project is to build the fastest image viewer in the world.</strong><br><br>
      QuickPic is an image viewer for Android phones, tablets, and e-paper readers. I rewrote the core in Rust while preserving the classic QuickPic experience. Even with tens of thousands to millions of images spread across thousands or tens of thousands of folders, I want photos to appear the moment you open QuickPic and thumbnails to keep up with your finger as you scroll.
    </td>
  </tr>
</table>

## Why Rewrite QuickPic

The classic Android image viewer QuickPic 4.5.2 has long been known for being lightweight and fast. [WSTxda's QuickPic Gallery Mod](https://github.com/WSTxda/QP-Gallery-Releases) continued that classic lineage by modifying v4.5.2 all the way up to v10, but it eventually accumulated compatibility issues and bugs and went without updates for a long time, so I followed up with v11 and v12.

- **v11 | Continuing with Patches** — At the time, QuickPic hadn't been updated in a while and still had many issues to fix. I patched them one by one on top of the existing architecture, only to find that as more patches piled up, some operations actually became slower. Relying on patches alone made it hard to break past the speed ceiling of the old 4.5.2 architecture, so I ended this branch at v11.0.29.
- **v12 | Rewriting from the Core** — I first went through the decompiled core logic of the older version piece by piece and rewrote it in Rust, aiming to preserve the original behavior 1:1. Once the entire app could be compiled and modified directly from source, I began heavily improving album scanning, thumbnail caching, and image preloading starting in v12.4, allowing today's QuickPic to truly surpass the classic—yet aging—v4.5.2.

## Choosing a Version

| Version | Description |
| --- | --- |
| **[Rust Rewrite](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/latest) (Recommended)** | v12.5.3. Rewritten from the classic QuickPic core logic, then accelerated for startup, scrolling, and loading large image libraries. Native support for 64-bit ARM and 32-bit ARMv7. |
| [Classic Patched Edition](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/tag/v11.0.29) | v11.0.29. The final release built by decompiling and patching the original APK. |

Both versions support Android 5.0 and above and can be installed side by side; settings do not transfer automatically. Releases within the same series can be updated directly in place.

## Performance Improvements

### Large Library Benchmarks

Below is a summary of 20 speedups in the v12.4 series, measured before and after optimizing each feature. [View v12.4.3 release notes](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/tag/v12.4.3)

| Opening QuickPic & Scanning Albums | Speedup (approx.) |
| :--- | ---: |
| First full scan of 5,000 folders and 500,000 photos | **5×** |
| Re-scanning 500,000 photos after relaunch | **4×** |
| Loading the first 20 albums after relaunch | **2×** |
| Newly added albums appearing in the list after relaunch | **3×** |
| Displaying the first readable album under simulated SD card read latency | **3×** |
| Checking 5,000 unchanged folders | **2×** |

| Searching Across 12,000 Filenames | Speedup (approx.) |
| :--- | ---: |
| Searching Chinese "漫畫" | **16×** |
| Searching numbers "812" | **13×** |
| Searching English "page" | **2×** |
| Searching mixed Chinese/English "漫畫p" | **2×** |
| Finding the last photo by filename, 25 consecutive times | **2×** |

| Organizing Photos & Albums | Speedup (approx.) |
| :--- | ---: |
| Sorting by creation time | **44×** |
| Sorting by modification time | **27×** |
| Enabling numeric filename sorting (initialization) | **19×** |
| Reading file list and sorting by modification time | **11×** |
| Sorting by file size | **2×** |
| Inserting albums by creation time (newest first) | **3×** |
| Inserting albums by modification time (oldest first) | **3×** |
| Reading JPEG headers 5,000 times | **6×** |
| Verifying 5,000 file paths after deleting a folder | **13×** |

## New Reading & E-Paper Features

Starting from v12, the installer filename has been changed to QuickPic Eink—both to clearly distinguish it from other editions and because this app was designed from the start to perform well even on underpowered devices like e-book readers, while also adding dedicated e-reader features.

- **Disable Page-Turn Transition Animation (Keep Animated Images)** — Select "None" under `Settings → Slideshow → Animation → Transition animation` to avoid ghosting or flickering caused by page-turn animations on e-readers, while keeping normal playback for GIF and animated WebP files.
- **Settings → Reading and e-paper — all of the following features can be toggled freely**
  - **Tap to Turn Pages** — Designed for comfortable reading, offering six tap-zone layouts with zone reversal support for easy left-handed, right-handed, or one-handed use.
  - **Page Number Display** — Keep track of your current page at any time when reading manga or browsing large image collections.
  - **Reader Mode** — Waits until each page is fully loaded before switching the screen, skipping the quick low-resolution preview to reduce flickering from mid-load e-paper refreshes (adds a slight delay when switching pages; see [READER_MODE.md](READER_MODE.md) for details).
  - **E-ink Rendering Optimization** — Uses original rendering by default; when you want cleaner fine manga lines and grayscale screentones, you can select area-sampling or Lanczos3 scaling algorithms (see [EINK-RENDERING.md](EINK-RENDERING.md) for details).
- **E-Reader Screensaver Cropping** — From an image's "Set as" menu, you can crop an image directly for an e-reader standby screensaver, with customizable dimensions and save location. Supports compatible ONYX BOOX devices and Bigme B1051C, or saving as PNG (see [SCREENSAVER.md](SCREENSAVER.md) for details).

## Everyday Gallery Management

- **Album Source Switching & Memory** — Switch between different album sources while remembering your last selection.
- **Drag-and-Drop Quick Action Reordering** — Drag to reorder frequently used action buttons.
- **Export & Import Settings** — Easily back up personal preferences or apply them quickly on a new device.
- **Complete Folder Deletion** — Deleting an entire folder also removes non-image files, hidden files, and subfolders inside it (older versions only deleted image files, leaving useless clutter behind). Please double-check before confirming.

...etc

## Documentation

| Document | Description |
| --- | --- |
| [FAQ.md](FAQ.md) | Frequently asked questions and troubleshooting |
| [CHANGELOG.md](CHANGELOG.md) | Release notes for each version |
| [READER_MODE.md](READER_MODE.md) | Design and trade-offs of Reader Mode |
| [EINK-RENDERING.md](EINK-RENDERING.md) | E-ink rendering optimization and scaling algorithms |
| [SCREENSAVER.md](SCREENSAVER.md) | Guide to cropping e-paper reader screensaver images |
| [VALIDATION.md](VALIDATION.md) | Testing and verification methods |
| [BUILDING.md](BUILDING.md) | Build instructions |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Bug reports and how to contribute |

## Author & License

This project is independently maintained by **Jason Chen**, continuing from [WSTxda's QuickPic Gallery Mod](https://github.com/WSTxda/QP-Gallery-Releases), and is not an official release. See [CONTRIBUTORS.md](CONTRIBUTORS.md) for past contributors.

The v12 core is rewritten in Rust, while the Android UI and parts of the logic are written in Java. The source code is not public at this time; if open-sourcing is confirmed to be feasible in the future, I will release the full source code. For more licensing information, see [LICENSING.md](LICENSING.md).
