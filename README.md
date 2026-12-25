# Nuviofy (Android / Jetpack Compose)

A native Android streaming hub rewritten in **Kotlin** and **Jetpack Compose** from the imported Atlas/Nuviofy repository.

## Features

- **Home**: Full-bleed hero carousel, Continue Watching shelf with progress bars, Top 10 ranking row, curated cinematic collections, and Films/Series shelves backed by the bundled 40-title catalog.
- **Discover**: Single-card recommendation stack with **Skip**, **Seen**, and **Save** actions that adapt future picks to your ratings.
- **Title Detail**: Ratings breakdown sheet (Composite, IMDb, Rotten Tomatoes, TMDB, Trakt), technical badges, parental guide icons, cast portraits, and multi-season episode guides with stills.
- **Media3 Video Player**: Fullscreen ExoPlayer with custom overlay controls, **Plasma** loading rings, live HLS recovery (`LiveWindowRecovery`), stream format probing (`TipoMidia`), multichannel-to-stereo downmixing (`DownmixAudioProcessor`), and soft-limited **0–200% PCM volume boost** (`GanhoAudioProcessor` / `GanhoMath`).
- **Live TV Guide**: Recommended public Stremio live TV add-on directory, M3U/M3U8 playlist import, category filtering, and on-demand stream resolution.
- **Library & Search**: Persistent watchlist, watch progress, seen history, and instant search across titles, cast, genres, and years.
- **Settings**: Audio boost & stereo downmix defaults, reduced motion with live Plasma preview, interface layout preference, source management, and optional TMDB API key storage (DataStore).

## Notes & Limitations

- The original repository contained C/SDL2 Android wrapper files and workflow scripts whose native core sources were not present in the repo. Those native wrapper files have been replaced with a pure Kotlin/Compose + Media3 implementation.
- Account sign-in/cloud sync (Nuvio cloud, Trakt, Simkl, Floppy) and remote self-update APK installation are omitted from this standalone build.
- Movie/episode playback prompts for an HLS/DASH/MP4 stream URL (pre-filled with a public Mux HLS test stream for quick testing), while Live TV channels fetch real manifests/catalogs/streams over HTTP.
