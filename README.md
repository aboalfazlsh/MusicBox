# MusicBox

A Persian RTL responsive music player PWA. Static HTML/CSS/JS; deployable to GitHub Pages.

## Run locally

Open `index.html` in a modern browser. For install/offline PWA support, serve the folder over HTTPS or localhost (for example `python -m http.server 8000`).

## Features in this starter

- Local audio file playback (multiple selection and folder selection where supported)
- Direct audio URL / stream entry
- Playback controls, seek, volume, shuffle, repeat
- Favorites, playlists, search, queue
- Five-band Web Audio equalizer
- Sleep timer, dark/light theme
- JSON export/import of metadata and playlists
- Responsive RTL interface and PWA service worker

## Important limitations

- Local file bytes are not uploaded or persisted across browser sessions. Re-select local files after reload. Metadata persistence and durable local media storage are planned next.
- Online playback requires a direct, browser-accessible audio URL and CORS-compatible media where applicable. A normal webpage URL or protected streaming page will not work.
- Spotify/Apple Music catalog access requires official APIs, authorization, and compliance with their terms. This project does not scrape or bypass DRM.
- Equalizer support depends on browser Web Audio API support.
