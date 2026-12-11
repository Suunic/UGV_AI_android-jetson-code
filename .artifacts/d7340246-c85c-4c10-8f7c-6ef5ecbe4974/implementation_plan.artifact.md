# Fix ExoPlayer Source Error in LiveVideoPlayerVid

The application is experiencing a `Source error` when trying to play a raw resource video in `LiveVideoPlayerVid`. This is primarily due to an incorrect URI format for the raw resource and potentially other implementation issues in the Composable.

## User Review Required

> [!IMPORTANT]
> The fix involves changing how the resource URI is constructed. I will use the recommended `android.resource://` format without the file extension, or ideally use the resource ID if I can easily reference `R.raw.kickback`.

## Proposed Changes

### MainActivity

#### [MODIFY] [MainActivity.kt](file:///C:/Users/s0nic/AndroidStudioProjects/Test_UGV_controller/app/src/main/java/com/example/test_ugv_controller/MainActivity.kt)

- **Fix URI format**: Remove the `.mp4` extension from the `android.resource` URI. `RawResourceDataSource` expects the resource name, not the file name with extension.
- **Remove Shadowing**: The `linkVid` variable inside `LiveVideoPlayerVid` shadows the parameter. I will clean this up to either use the parameter or define a clear internal constant if the parameter is intended to be overridden.
- **Fix Double AndroidView**: Remove the duplicate `AndroidView` call in `LiveVideoPlayerVid` which currently renders two `PlayerView` instances for the same player.

## Verification Plan

### Manual Verification
- Deploy the app and navigate to the screen that triggers `LiveVideoPlayerVid` (Screen A when `setting2` is true).
- Verify that the video `kickback.mp4` plays correctly without the "Source error" in Logcat.
- Check that only one `PlayerView` is visible and behaving as expected.
