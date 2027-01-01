# Nexus Camera

A native Android CameraX project with a dark navy + electric-cyan camera interface.

## Included
- Rear/front camera switching
- CameraX photo capture using maximum-quality capture mode and JPEG quality 100
- Four selectable looks: Natural, Warm, Cool, Cinematic
- Full-resolution JPEG processing and saving to `Pictures/NexusCamera`
- Camera permission flow and capture error handling
- GitHub Actions workflow that builds a debug APK and uploads it as an artifact
- One-command Git push helper

## Build the APK
1. Create the GitHub repository `findingankush/nexus-camera` (or change the remote in `push-to-github.sh`).
2. From this folder run:
   ```bash
   chmod +x push-to-github.sh
   ./push-to-github.sh
   ```
3. Open the repository's **Actions** tab, select **Build Nexus Camera APK**, and download the `NexusCamera-debug` artifact after the workflow succeeds.

## Camera and filter behavior
The selected look is applied to the saved full-resolution JPEG. The live view has a subtle color-tinted preview overlay to indicate the selected look; it is a visual guide, not a calibrated per-pixel live color-grade. The captured image receives the actual pixel transformation. Camera sensor output and maximum resolution depend on the phone.

## Important
This is a source project, not a prebuilt/verified APK. The GitHub Actions run is the build verification step. No signing key or secret is required for a debug APK.
