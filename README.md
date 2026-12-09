# Pixel Forge

A pocket pixel art studio for Android and the web. Draw on 16, 32 or 64 pixel canvases, pick colors with a magnified eyedropper, and export transparent PNGs.

- Vercel serves the static site and signed Android test APK from `dist/`.
- Android source and test build script are in `android/`. The app uses bundled assets and does not request internet access.
- Run `node tests/editor-interaction.cjs` to check drawing, color-picking and sound controls.

For Android updates, keep the same app ID and signing key, increment the manifest version code and rebuild. Never commit a key or credentials.
