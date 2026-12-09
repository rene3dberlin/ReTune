# ReTune — Music Restoration Studio

Native Android app built with Kotlin and Jetpack Compose.

## Product principles
- Audio processing is designed to run on the device; ReTune has no audio-upload server.
- Imported originals are never overwritten.
- Online services are used only for identification, metadata and artwork lookup.
- Import replacement audio only from user-provided files or sources that explicitly permit downloading and reuse. ReTune will not rip protected streams or bypass access controls.
- FLAC preserves the samples supplied to the encoder; it cannot recreate information already lost in a lossy or damaged recording.

## Current implementation
- Native Android project foundation (Kotlin, Compose, Material 3).
- Audio file picker using Android Storage Access Framework.
- Reads embedded title and artist metadata from selected audio.
- Editable title and artist fields.
- Destination folder selection with persisted SAF access.
- Dark ReTune interface.
- GitHub Actions debug APK build workflow.

## Not yet implemented
The first commit is a project/UI foundation, not a finished restoration tool. The actual on-device DSP, fingerprint/source matching, source alignment, FLAC encoder, metadata/cover writer, preview player and final export pipeline still need to be implemented and tested before the app can be described as complete.

## Build
GitHub Actions runs `gradle assembleDebug` on pushes and pull requests and uploads the debug APK as an artifact.

## Roadmap
1. Local audio inspection and fingerprint generation.
2. MusicBrainz and Cover Art Archive metadata search with user-confirmed candidates.
3. User-authorized replacement-source import and identity/alignment checks.
4. Local DSP for wow/flutter, speed drift, noise and clipping analysis.
5. On-device FLAC encoding, tags/cover writing, preview playback and SAF export.
6. Automated tests for supported formats, long tracks, cancellation, temporary-file cleanup and Android storage permissions.
