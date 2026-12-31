<p align="center">
  <img src="assets/QuickPic-icon.png" alt="QuickPic" width="88">
</p>

<h1 align="center">QuickPic Gallery Mod II</h1>

<p align="center">
  <a href="README.md">繁體中文</a> · <strong>English</strong>
</p>

<p align="center"><strong>A faster gallery for Android phones, tablets and e-readers, with a core rebuilt in Rust</strong></p>

<p align="center">
  <a href="https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/download/v12.5.3/QuickPic-Eink-12.5.3.apk"><strong>Download QuickPic Eink 12.5.3 · Rust edition</strong></a>
  <br>
  <a href="https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/download/v11.0.29/QuickPic-Gallery-Mod-2-11.0.29.apk">Download QuickPic 11.0.29 · Final classic patch</a>
</p>

When you copy a manga series to your SD card, you want to open the first volume right away. Waiting for thousands of older albums to load first gets in the way.

I want to keep the familiar feel of the original and build **the fastest QuickPic in the world**. I started rewriting the core in Rust with version 12. In a test resizing full-page images, area resampling ran at **about 4× the speed of 11.0.29**.

## What loads first in 12.5.3?

- **Albums you can see.** QuickPic counts how many covers fit on screen. When the device has resources to spare, it checks several albums at once so the first page fills in sooner.
- **New folders.** QuickPic gives newly discovered folders priority as the scan progresses. If you add several volumes at once, they can appear before the rest of the library finishes scanning.
- **The page you stop on.** When you flip through several images, QuickPic prioritizes decoding the current page, then preloads nearby pages.

On a Bigme B1051C with 3,681 albums already indexed, 12.5.3 took **about 1.7 seconds to display all 20 covers on the first screen** from the start of the scan. That’s one run on one device. SD card speed and cache state affect the result.

## From patching an APK to rebuilding the core

**11.0.29** was the last version I made by decompiling and patching an earlier QuickPic APK. That let me add reading features but left little room to change how the app loaded images.

**Version 12** keeps the controls and design principles of the original. Rust handles core work such as scanning albums, caching thumbnails, preloading pages and resizing images. The Android interface and some of the app logic still use Java. I can now change each stage directly to fix long-standing bugs and cut down on waiting.

### How much faster is image scaling than in 11.0.29?

Both versions produced pixel-identical output on both test images. The timings cover scaling alone and exclude file access, decoding and screen refresh.

| E-ink scaling test on a Mac | 12.5.3 speed relative to 11.0.29 |
|:--|--:|
| Area resampling, both images | **~4×** |
| Lanczos3, fine detail throughout | **~2×** |
| Lanczos3, large areas of solid white | **~3×** |

<details>
<summary>How we measured scaling, plus earlier scan and search results</summary>

On an Apple M3 Mac, I used the Java implementation from 11.0.29 and the Rust core from 12.5.3 to resize two synthetic images from 2400 × 3200 to 1200 × 1600. After warm-up, I alternated the two versions for 10 runs each per image and algorithm, then compared median times.

A separate Linux benchmark compared **12.4.2 with 12.3.7**. The initial full scan of 500,000 JPEGs ran at about **5×** the earlier speed. Searching 12,000 filenames for “漫畫” ran at about **16×** the earlier speed. The scan result for 12.4.2 came from a single run.

</details>

## Reading on phones and e-ink displays

QuickPic Eink runs natively on **64-bit ARM** devices, including phones that only run 64-bit apps. It also supports 32-bit ARMv7.

Find the main reading controls under **Settings → Reading and e-paper**.

- **Tap to turn pages.** Choose from six tap layouts, reverse the direction and show page numbers. The page turns as soon as you lift your finger.
- **Reader mode.** Keep the current page visible until the next one is ready. Skipping blurry previews and loading messages reduces flicker, though a large page may take a moment longer to appear. [How reader mode works](READER_MODE.md)
- **Choose how to scale images.** Static images use the original display mode by default. If manga halftones turn into stripes, try area resampling under **E-ink rendering optimization**. Try Lanczos3 for sharper lettering and line art. [Compare the algorithms](EINK-RENDERING.md)
- **Make a screensaver.** Open an image and choose **Set as**. Center the crop or adjust it by hand. QuickPic supports compatible BOOX readers and the Bigme B1051C, and can save a PNG for other apps. Choose the dimensions and destination folder in **Screensaver settings**. [Screensaver guide](SCREENSAVER.md)

**Page transitions.** To turn off the animation, choose **Settings → Slideshow → Animation → Transition animation → None**. GIFs and animated WebP images still play.

<details>
<summary>Album sources, shortcuts, settings backup and other changes</summary>

- Set up included folders and tap **Albums ▾** to switch sources. QuickPic remembers your last choice. If you choose one source, only that location is scanned.
- Drag actions into your preferred order under **Settings → View → Controls → Viewer quick buttons**. Checked actions get toolbar space first. The rest follow the same order in the ⋮ menu.
- Export your settings and preview changes before importing a backup. You can also adjust the slideshow interval while viewing a photo.
- **Show hidden** reveals photo folders with names that start with a dot. Password protection still applies. The Edit icon now matches the toolbar theme.
- **Deleting a folder also deletes its subfolders, hidden files and non-image files.** Check the contents before confirming.

</details>

## Installation and updates

[QuickPic Eink 12.5.3](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/tag/v12.5.3) is the Rust edition I actively maintain. [QuickPic 11.0.29](https://github.com/jason840709/QuickPic-Gallery-Mod-2/releases/tag/v11.0.29) is the final release of the classic patched app. Both require Android 5.0 or later.

You can install both editions side by side. Settings don’t transfer automatically from v11 to v12. Within the same series, install updates over the existing app. On first launch, grant access to your photos and choose which folders to browse.

## Source code

I rebuilt QuickPic from the ground up and rewrote the core in Rust. I can now build and maintain the app directly from the new codebase. I’m still working through the copyright and licensing questions. Once I’ve confirmed that I can publish the full source, I will.

---

Maintained independently by Jason Chen, this unofficial community edition builds on [WSTxda’s QuickPic Gallery Mod](https://github.com/WSTxda/QP-Gallery-Releases).

[FAQ](FAQ.md) · [Changelog](CHANGELOG.md) · [Contributing](CONTRIBUTING.md) · [Build guide](BUILDING.md) · [Validation](VALIDATION.md) · [Contributors](CONTRIBUTORS.md) · [Licensing](LICENSING.md)
