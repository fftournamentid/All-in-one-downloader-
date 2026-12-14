# Master Prompt: Simple Media Downloader App

Build a clean, modern, mobile-first Android-style app called **GetIt** (name can be changed). It is a simple file and media downloader with a built-in browser. Keep it basic, friendly and fast, with the look and feel of a polished consumer app like Zomato: bold clean cards, generous spacing, rounded corners, clear icons, and one strong accent colour.

## Important rules

- Do NOT include any feature that downloads from YouTube, or that extracts or downloads streams from sites that forbid it in their terms (Play Store policy). Block youtube.com and youtu.be links with a friendly message: "This site is not supported."
- Only download direct file links (mp4, mp3, pdf, jpg, png, zip, etc.) and files that the user is allowed to save.
- Add a short disclaimer in Settings: "Download only content you own or have permission to save."

## Design system

- Style: Zomato-like. Clean white background, soft grey cards, big rounded corners (16 px), subtle shadows, friendly rounded sans-serif font (Inter or Poppins).
- Colours: primary accent a warm red-pink (#E23744) for buttons, active tab and progress bars; dark text (#1C1C1C); secondary text grey (#696969); light background (#F8F8F8); success green (#24963F). Provide a full dark mode with the same accent.
- Large tap targets, clear icons, smooth transitions, skeleton loaders, and friendly empty states with a simple illustration and one line of text.
- Everything must be easy for a first-time user with no instructions.

## Bottom navigation (4 tabs)

1. **Browser**
2. **Link** (paste and download)
3. **Progress**
4. **Finished**

## Top bar (on every main screen)

Title on the left. On the right: a settings gear icon, a help icon (?) that opens a "How to download" guide, and a three-dot menu (clear history, share app, rate app, about).

## Tab 1: Browser

- Search or type URL bar at the top with a go button.
- Grid of quick-access shortcuts (Facebook, Instagram, Vimeo, Dailymotion, TikTok, Twitter, WhatsApp, Ringtones) as round icons with labels. Let the user add and remove shortcuts.
- Tapping a shortcut or searching opens the page in an in-app browser with back, forward, refresh, tab count, and a floating download button.
- When the page contains a downloadable direct media or file link, the floating download button lights up with a count badge. Tapping it shows a bottom sheet listing the files with name, type and size, each with a Download button.
- Support multiple tabs with a tab switcher.
- A "How to download" button below the shortcuts opens a 3-step visual guide.

## Tab 2: Link (paste and download)

- A big, friendly input box: "Paste a download link here", with a Paste button and a Clear button.
- A large primary button: **Check link**.
- After checking, show a preview card with file name, thumbnail if available, type, and size.
- Show the available options as selectable chips or cards (for example Video 1080p, 720p, 480p, 360p, Audio MP3, Original file) only when the link actually provides them. Show file size beside each option.
- A big **Download** button starts the download and moves it to the Progress tab with a small toast and a "View" action.
- Show clear errors: invalid link, unsupported site, no internet, file not found.

## Tab 3: Progress

- List of active downloads as cards: thumbnail, file name, progress bar, percentage, speed, size downloaded of total, time left.
- Buttons on each card: pause, resume, cancel.
- Top banner "Waiting for Wi-Fi" when the Wi-Fi only setting is on and Wi-Fi is not connected, with a settings shortcut.
- Support background downloads, resume after interruption, and a notification with progress.
- Empty state: "No active downloads".

## Tab 4: Finished

- Sub-filters at the top: All, Videos, Music, Images, Documents.
- List or grid of finished downloads with thumbnail, name, size, date.
- Tap to open in the built-in player (video and audio, with play, pause, seek, speed, and background audio) or in the default app for other files.
- Long-press or three-dot menu on each item: Play, Share, Rename, Move to private folder, Delete, File info.
- Search bar to find downloaded files. Sort by date, name or size.
- A private folder (lock icon) protected by PIN or fingerprint.
- Empty state: "No history".

## Settings screen (open from the gear icon)

- Download location (internal storage or SD card).
- Download over Wi-Fi only (on or off).
- Maximum simultaneous downloads (1 to 5).
- Download speed boost or multi-connection (on or off).
- Ask where to save each time (on or off).
- Theme: light, dark, system.
- Language.
- Default browser search engine.
- Clear browser history, cookies and cache.
- Privacy lock (PIN or fingerprint) for the private folder.
- Notifications on or off.
- Terms, Privacy Policy, Disclaimer, About and app version.
- Remove ads (placeholder for in-app purchase).

## Extra friendly touches

- Short onboarding of 3 screens on first launch, then straight to the app.
- Clipboard detection: if a link is copied, show a small prompt "Download this link?".
- Share-to-app support, so a link shared from another app opens in the Link tab.
- Haptic feedback and success animation when a download completes.
- Storage indicator showing free space.

## Tech guidance

- Build as a responsive mobile web app (React with Tailwind CSS) that I can later wrap or convert to Android with Capacitor. Use local storage for settings and the download list. Mock the download engine with realistic progress so the full UI can be tested.
- Clean, commented, modular code with reusable components, and a single theme file for colours and spacing.

## Output

Generate the complete working app with all four tabs, the settings screen, the empty states, dark mode, and the animations described above.
