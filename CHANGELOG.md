# Changelog

## [1.1.0] - 2027-01-01

### Added
- New premium visual identity and custom app icon.
- Online music search via iTunes Search API, preview playback and official source links.
- Smart Mix playlist suggestions based on artist, album and title similarity.
- Play-all action for playlists.
- Persistent storage for online tracks and playlist metadata.

### Improved
- Redesigned color system, cards, navigation, player and mobile layout.
- Improved playlist navigation on mobile: selecting a playlist now closes the sidebar and opens its content.
- Improved playback queue navigation.
- Updated PWA manifest and service-worker cache.

### Fixed
- Playlist sidebar remaining open after selecting a playlist on mobile.
- Online tracks added by direct URL not being persisted after refresh.
- Queue next-track behavior for queued playlists.

### Removed
- None.

### Notes
- Online discovery uses the public iTunes Search API and only offers previews where supplied by the catalog.
- Smart Mix is a local metadata-based recommender, not cloud AI.


## 1.2.0
- Fixed: local file/folder import
- Added: folder memory and rescan, Audius and YouTube full-track search, in-app version
- Changed: service worker is network-first so updates show up


## 1.3.0
- Fixed: tapping a track row plays it; mobile player overflowing the screen
- Added: edit/delete track, queue removal, lock-screen controls, search fallback with error details, Audius key


## 1.4.0
- Added: add-or-download dialog, optional relay for Audius/iTunes, recently played, library sorting, full-screen mobile player, mobile logo and icons


## 1.5.0
- Added: Spotify-style mini and full player, queue sheet, shuffle/repeat modes, bottom tabs, swipe gestures
- Fixed: shuffle and previous ignored the queue; playlist view lost on favorite; duplicate tracks on import
- Removed: unused Android (Kotlin) files

## 1.6.0
- Added: network indicator and stop button, timeouts, data saver, new smart mixes, play stats, resume last track
- Changed: search uses only the selected source

## 1.6.1
- Fixed: cover art from audio files and online tracks now shows in lists, queue and player
