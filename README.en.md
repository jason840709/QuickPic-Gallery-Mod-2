<p align="right">
  <a href="README.md">繁體中文</a> · <strong>English</strong>
</p>

<p align="center">
  <img src="assets/QuickPic-icon.png" width="132" alt="QuickPic Gallery Mod II icon">
</p>

<h1 align="center">QuickPic Gallery Mod II</h1>

<p align="center"><strong>An Android image viewer rewritten at its core—built toward becoming the fastest image viewer in the world.</strong></p>

<p align="center">
  For Android phones, tablets, and e-paper readers, focused on instant browsing across large photo and comic libraries.<br>
  <strong>v12.5.3 (Rust Rewrite) · Android 5.0+ (ARM64 / ARMv7) · Jason Chen</strong>
</p>

<table align="center">
  <tr>
    <td align="center">
      <strong>About this project</strong><br><br>
      Independently maintained by Jason Chen as an unofficial continuation of <a href="https://github.com/WSTxda/QP-Gallery-Releases">WSTxda's QuickPic Gallery Mod</a>.<br>
      It keeps the lightweight feel of classic QuickPic while refactoring the app and rewriting its core in Rust starting with v12—so large libraries open faster and scroll smoothly.<br><br>
      <a href="https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/download/v12.5.3/QuickPic-Eink-12.5.3.apk"><strong>Download v12.5.3 (Rust Rewrite APK)</strong></a> · <a href="https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/download/v11.0.29/QuickPic-Gallery-Mod-2-11.0.29.apk">Download v11.0.29 (Classic Patched Final APK)</a><br>
      <sub><a href="CHANGELOG.md">Changelog</a> · <a href="FAQ.md">FAQ</a> · <a href="VALIDATION.md">Testing</a></sub>
    </td>
  </tr>
</table>

## Why Rewrite QuickPic

Classic QuickPic earned its reputation by being fast and lightweight, but the original app is years out of date, carries long-standing bugs, and struggles with modern devices and massive libraries.

Up through v11.0.29, this project maintained the app by decompiling and patching the original APK. That made it hard to change how the app scans folders, caches images and preloads pages. Starting with v12, the entire project was refactored into a maintainable source-built app with its core rewritten in Rust (while keeping the Android UI and parts of the app logic in Java), preserving the familiar QuickPic workflow and principles.

My goal is to build **the fastest image viewer in the world**. I want photos to appear as soon as you open the app and thumbnails to keep up as you scroll, even in libraries with tens of thousands of folders and millions of images.

## Download & Editions

Both editions support **Android 5.0 and above**. Most users should install the latest **Rust Rewrite**.

| Edition | Latest Version | Overview | Download |
| --- | --- | --- | --- |
| **Rust Rewrite** (Recommended) | v12.5.3 | New v12+ architecture with a Rust core, enabling direct improvements to scanning, caching, preloading, scaling, and bug fixes. Native ARM64 and ARMv7 support, including 64-bit-only devices. | [Direct APK](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/download/v12.5.3/QuickPic-Eink-12.5.3.apk) · [Release Page](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/tag/v12.5.3) |
| **Classic Patched Final** | v11.0.29 | The final release built by patching the decompiled original APK, kept available for users who prefer the legacy base. | [Direct APK](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/download/v11.0.29/QuickPic-Gallery-Mod-2-11.0.29.apk) · [Release Page](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/tag/v11.0.29) |

- **Side-by-side install** Both editions can be installed at the same time on the same device.
- **Updates & settings** Updates within the same edition install directly over previous versions. Settings do not transfer automatically between v11 and v12. Version 12 can export a backup of its settings.

## Faster startup and scrolling

With the Rust core in place, v12 puts work where you actually see it first—opening the home screen quickly and staying responsive while you browse:

- **Home screen first** On launch, albums visible on the first screen are prioritized so covers appear right away. When device resources allow, remaining albums load in parallel.
- **New folders checked early** Newly added folders are prioritized for verification as soon as they are discovered, instead of waiting behind every older album.
- **Smart scrolling and page turns** While scrolling, visible thumbnails take priority and off-screen preloading is deferred during fast drags. When you stop on an image, the current page decodes first before adjacent pages are preloaded.

### Measured Performance So Far

The scale mentioned above (tens of thousands of folders and up to millions of images) reflects the target the design aims for, not a benchmark claim. The numbers below reflect actual recorded runs under their stated baselines:

- **On-device first screen (v12.5.3)** In a real-device log on a Bigme B1051C e-paper reader (single source, 3,681 existing album records), drawing the first 20 home-screen covers took **1.66 seconds** from the scan request. This measures how long the app took to draw the first screen. It excludes the panel refresh and does not measure a full library scan.
- **Large-library scan & search (Linux host, v12.4.2 vs. earlier Rust release v12.3.7)** Across 5,000 folders and 500,000 JPEGs, a full initial scan ran about **5× faster**, and a full reopen scan ran about **4× faster** (single run for v12.4.2). Searching for `漫畫` across 12,000 filenames ran about **16× faster**.

<details>
<summary>Additional test · E-ink image scaling in 12.5.3 vs. 11.0.29</summary>

On an Apple M3 Mac, both versions resized the same two synthetic images from 2400 × 3200 to 1200 × 1600. After warm-up, we alternated versions for 10 runs each per image and algorithm and compared median times. Both versions produced pixel-identical output.

| Scaling algorithm | Speed of 12.5.3 relative to 11.0.29 |
| --- | ---: |
| Area resampling | ~4× on both images |
| Lanczos3 (high-detail image) | ~2× |
| Lanczos3 (large areas of solid color) | ~3× |

The timings cover scaling alone and exclude decoding, file access and screen refresh.

</details>

## Reading & E-Paper Features

Beyond everyday gallery browsing on phones and tablets, QuickPic Gallery Mod II includes dedicated tools for comic reading and e-ink devices (some of these features were already available in v11):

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

I rebuilt QuickPic for v12 and rewrote the core in Rust. I can now build and maintain the app directly from the new codebase. I’ll publish the full source once I’ve confirmed that I have the rights to do so. See [LICENSING.md](LICENSING.md) for details.
