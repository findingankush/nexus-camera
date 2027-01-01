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
The selected look is applied to the live CameraX preview using a hardware-accelerated Android ColorMatrix on PreviewView's compatible TextureView path. The same ColorMatrix is applied to the captured full-resolution JPEG before it is saved. This is real live colour processing, not a decorative tint overlay. Preview and saved output use the same grading matrix, although sensor/HDR processing and display differences mean pixel-for-pixel identity is not guaranteed. Camera sensor output and maximum resolution depend on the phone.

## Important
This is a source project, not a prebuilt/verified APK. The GitHub Actions run is the build verification step. No signing key or secret is required for a debug APK.


## Filter and capture notes
- The selected Android `ColorMatrix` is applied to the hardware-accelerated CameraX preview view and reused to grade the full-resolution captured bitmap before saving.
- JPEG EXIF orientation is read and applied before processing. Photos are published through MediaStore in `Pictures/NexusCamera`; no broad storage permission is requested.
- Camera output resolution is selected by CameraX's available device configuration; actual maximum sensor resolution and HDR behaviour vary by handset.
- The APK workflow is configured, but the first GitHub Actions run is the authoritative build verification. Test on your Vivo Y21 (or target phone) before relying on it for important photos.
