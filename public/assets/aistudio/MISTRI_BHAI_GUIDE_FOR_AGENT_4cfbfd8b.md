# Mistri Bhai: speed, smoothness and animation brief

You are working on an existing Android app (Kotlin, Jetpack Compose BOM 2026.06.01, Firebase Auth and Firestore, `minSdk 24`, `targetSdk 37`). Goal: it should feel fast and fluid, including on cheap 2–3 GB phones. Paths are under `app/src/main/`.

## Rules

1. Do not remove or change any feature, screen, text or color. Change speed and motion only.
2. Do not touch `signingConfigs` or their assignments.
3. Animate only in `graphicsLayer` or the draw phase (translation, scale, alpha). Shared elements are the exception.
4. Respect the phone's animation settings.
5. One task at a time, in the order below. After each, build `assembleRelease`, run the tests and try it on a real phone.
6. The code here is a starting point and has not been compiled. Add imports and any opt-ins the compiler asks for. Report only what you actually checked or measured.

Keep what already works: the shared spring that moves the three tabs and the bottom pill together, the background-thread search indexing, and the area picker.

## Part 1: broken animations (fix first)

These come from reading `MainActivity.kt`.

**1.1 Closing a worker profile has no slide-out.** `activeDetailWorker = null` empties the `AnimatedVisibility` content before the exit can play. Keep the last value:

```kotlin
private class Last<T>(var value: T?)

@Composable
private fun <T> keepLast(value: T?): T? {
    val last = remember { Last(value) }
    if (value != null) last.value = value
    return last.value
}

val shownWorker = keepLast(syncedDetailWorker)
// visible = syncedDetailWorker != null, content = shownWorker?.let { ... }
```

Freeze `selectedReviewsState` the same way, so reviews don't reset during the exit.

**1.2 Closing “Edit profile” turns into a blank “Create” form while sliding out**, because `existing` becomes null.

```kotlin
private data class FormTarget(val existing: WorkerProfile?)

val formOpen = isCreatingNewWorker || showFormForWorker != null
val form = keepLast(if (formOpen) FormTarget(showFormForWorker) else null)
// visible = formOpen, WorkerFormScreen(existing = form?.existing, ...)
```

## Part 2: speed

**2.1 Decode photos off the UI thread.** In `MistriViewModel`, `ensurePhotoLoaded` and `uploadWorkerPhoto` call `decodeDataUri` on the main thread, which can stutter scrolling.

**2.2 Update only the row whose photo arrived.** Today each photo creates a new `Map`, collected at the top of the app, so the whole shell and all three tabs recompose. Use one state per worker:

```kotlin
private val photoStates = HashMap<String, MutableState<Bitmap?>>()
fun photo(id: String): MutableState<Bitmap?> = photoStates.getOrPut(id) { mutableStateOf(null) }

// after fetching
photo(worker.id).value = withContext(Dispatchers.Default) {
    ImageCompressor.decodeDataUri(dataUri)?.also { it.prepareToDraw() }
}
```

Pass `viewModel::photo` to the screens and read it inside each row. Update removal and deletion too.

**2.3 Turn on R8.** In `app/build.gradle.kts` set `isMinifyEnabled = true` and add `isShrinkResources = true` to `release`. This also strips the unused icons in `material-icons-extended`. The Firestore models already have `@Keep`; leave it. Add to `proguard-rules.pro`:

```
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }
```

Then test Google sign-in, every list, reviews, notifications, photo upload and update check on the release APK.

**2.4 Add a baseline profile** in `baseline-prof.txt`, plus `implementation("androidx.profileinstaller:profileinstaller:1.4.1")`:

```
HSPLcom/example/**->**(**)**
Lcom/example/**;
```

**2.5 Make search typing solid.** The field's value comes back through a `StateFlow`, which can make the cursor jump or break Bangla keyboard input. Hold the text as Compose state in the view model (`var searchText by mutableStateOf("")`), update it at once in `setSearchQuery` and `resetFilters`, and read it only at the text field.

**2.6 Warm tabs one at a time.** After 120 ms two whole screens are built together. Build Workers, then Account, a few hundred ms apart, after the first screen has data. A tab the user opens must appear at once, and a built tab must never be removed.

**2.7 Shrink the icon's memory.** Move `drawable/ic_mistri_brand_fg.jpg` to `drawable-nodpi/`. On a 3x screen it now decodes at about 9 MB instead of 1 MB. It looks the same.

## Part 3: new motion

Put the springs in one `ui/theme/Motion.kt`, reusing the current values (tabs 0.90 / 440, screens 0.92 / 420).

**3.1 Swipe back that follows the finger** (Android 14+; older versions behave as now). Add `android:enableOnBackInvokedCallback="true"` to `<application>`. In the detail and form screens, replace `BackHandler`:

```kotlin
val scope = rememberCoroutineScope()
val swipe = remember { Animatable(0f) }

PredictiveBackHandler { events ->
    try {
        events.collect { swipe.snapTo(it.progress) }
        onBack()
    } catch (e: CancellationException) {
        scope.launch { swipe.animateTo(0f) }
        throw e
    }
}
// first modifier on the screen root, before its background
Modifier.graphicsLayer { translationX = swipe.value * size.width }
```

**3.2 Press feedback** on worker cards, category tiles, Call, WhatsApp and the two big home buttons:

```kotlin
@Composable
fun Modifier.pressScale(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(if (pressed) 0.97f else 1f, spring(0.7f, 900f), label = "press")
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}
```

**3.3 The worker's photo flies from the card into the profile.** Wrap the shell in `SharedTransitionLayout`. Tabs stay composed and can show the same worker, so put the tab in the key:

```kotlin
// card avatar
Modifier.sharedElementWithCallerManagedVisibility(
    rememberSharedContentState("avatar-$tab-${worker.id}"),
    visible = openAvatarKey != "avatar-$tab-${worker.id}"
)
// profile avatar, inside AnimatedVisibility (keep the last key during exit)
Modifier.sharedElement(rememberSharedContentState(shownKey), this@AnimatedVisibility)
```

For opens from a card, shorten the screen slide to `it / 6` with a fade, so the photo leads.

**3.4 Lists glide** when searching, filtering or sorting: `WorkerCard(..., modifier = Modifier.animateItem())`.

**3.5 Soft loading.** Replace the spinner in the workers list with 3 card-shaped placeholders that pulse gently (alpha only), and crossfade the avatar when its photo arrives.

**3.6 Light haptics** on tab taps, Call, WhatsApp and the availability switch: `view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)`.

## Ask the owner before doing these (they change behavior)

- Back on the Workers or Account tab closes the app. It could go to Home first.
- Every approved worker in the country is read from Firestore with no limit. That is fine for hundreds, but slow and costly for thousands. Plan loading by area, in pages, and check how search and Firestore rules would work.
- With themed icons on (Android 13+), the app icon will likely show as a plain block, because the monochrome layer is a JPG. It needs a transparent vector.

## Done means

- Release build and tests pass, and every feature works.
- Opening and closing screens quickly, or cancelling a back swipe, never leaves a blank or stuck screen.
- Before and after numbers from a release build on a real, preferably cheap, phone (goal: under 5% janky frames):

```bash
APP=com.aistudio.mistribhai.bdrxmp
adb shell am force-stop $APP
adb shell am start-activity -W -n $APP/com.example.MainActivity   # TotalTime
adb shell dumpsys gfxinfo $APP reset
# scroll, switch tabs, open and close profiles for 60 seconds
adb shell dumpsys gfxinfo $APP
```

- A short list of changed files, and anything skipped or not verified.
