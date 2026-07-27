# Implementation Plan - Live Video Feed on Screen A

This plan outlines the steps to integrate a live video feed into "Screen A" using Jetpack Media3 (ExoPlayer).

## User Review Required

> [!IMPORTANT]
> To display the video, I need the URL of your live feed (e.g., `rtsp://...` or `https://.../playlist.m3u8`). I will use a placeholder for now.

## Proposed Changes

### Build Configuration

#### [MODIFY] [libs.versions.toml](file:///C:/Users/s0nic/AndroidStudioProjects/Test_UGV_controller/gradle/libs.versions.toml)
- Add Jetpack Media3 versions and library definitions for ExoPlayer, UI, and RTSP support.

#### [MODIFY] [build.gradle.kts](file:///C:/Users/s0nic/AndroidStudioProjects/Test_UGV_controller/app/build.gradle.kts)
- Add Media3 dependencies.

### Permissions

#### [MODIFY] [AndroidManifest.xml](file:///C:/Users/s0nic/AndroidStudioProjects/Test_UGV_controller/app/src/main/AndroidManifest.xml)
- Add `INTERNET` permission to allow streaming from network sources.

### UI Implementation

#### [MODIFY] [MainActivity.kt](file:///C:/Users/s0nic/AndroidStudioProjects/Test_UGV_controller/app/src/main/java/com/example/test_ugv_controller/MainActivity.kt)
- Remove the broken `VideoView` code and imports.
- Implement a `LiveVideoPlayer` Composable using `AndroidView` to wrap `androidx.media3.ui.PlayerView`.
- Update `ScreenA` to display the `LiveVideoPlayer`.

### Cleanup

#### [DELETE] [layout_cam.xml](file:///C:/Users/s0nic/AndroidStudioProjects/Test_UGV_controller/app/src/main/res/layout/layout_cam.xml)
- Remove the unused and invalid XML layout file.

## Verification Plan

### Automated Tests
- Build the project to ensure dependencies are correctly resolved.

### Manual Verification
- Deploy to a device.
- Navigate to Screen A.
- Verify that the video player initializes (even if the placeholder URL fails, the UI should be present).
