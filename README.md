# MHA Music Player

Android music player starter project. Includes:
- Local audio library using MediaStore
- Two sample SomaFM internet radio streams
- Media3 ExoPlayer playback
- Google AdMob banner integration
- GitHub Actions workflow to build a debug APK

## Build on GitHub
1. Create a GitHub repository named `MHA-Music-Player`.
2. Upload the contents of this ZIP to the repository root (not the ZIP file itself).
3. Open **Actions** and allow workflows if GitHub asks.
4. Run **Build MHA Music Player APK** (or push to `main`).
5. Open the completed workflow run and download the `MHA-Music-Player-debug` artifact.

## Important notes
- This is a starter build, not yet a signed Play Store release.
- The included AdMob IDs are the IDs previously supplied for this project. For real ad serving, confirm the app and ad unit in the AdMob account and comply with Google policies. Use test ads during development.
- The sample radio stream URLs are third-party public streams and may change or be unavailable.
- Background playback/lock-screen controls, favorites, playlists, and equalizer are planned for the next development pass.
- Do not upload signing keys or passwords to GitHub.
