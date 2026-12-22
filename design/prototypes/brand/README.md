# Brand assets (prototype)

One proposed identity for nomorecallcenter (NMCC). The sheet is [brand.html](brand.html);
this file lists the assets and how to export them to `android/`. Nothing here changes
product code: the Android steps below are notes for the implementation issue.

## Concept

- **Mark**: a lowercase "n" with a dot at its top right, on a pine tile. It reads as the
  initial of the name, as the French "n°" of a phone number, and as an arch with a caller
  kept outside.
- **Wordmark**: `nomorecallcenter`, one lowercase word, hand-built from round-capped
  strokes. "nomore" is heavy, "callcenter" is light.
- **Accent**: tilleul (`#daec7a`). It is the dot: the protection light, lit or hollow.

## Files

| File | Use |
| ---- | --- |
| `logo.svg`, `logo-dark.svg` | Full logo on a light / dark background |
| `logo-mono.svg` | Full logo, one colour (`currentColor`: inline it, or it renders black) |
| `mark.svg` | Mark on its tile, 32 px and up |
| `mark-small.svg` | Mark on its tile for 24 px and below (favicon): larger glyph, heavier stroke |
| `mark-mono.svg` | Mark without tile, one colour (`currentColor`) |
| `wordmark.svg` | Wordmark alone, one colour (`currentColor`) |
| `android/ic_launcher_background.svg` | Adaptive icon background layer, 108 dp, flat `#1A6352` |
| `android/ic_launcher_foreground.svg` | Adaptive icon foreground layer, 108 dp, mark inside the 66 dp safe zone |
| `android/ic_launcher_monochrome.svg` | Themed-icon layer (Android 13+), same mark, alpha only |
| `android/ic_stat_nmcc.svg` | Notification small icon, 24 dp silhouette |
| `icons.svg` | Sprite: logo symbols, 23 icons, 4 illustrations. Source of the symbols in the pages |
| `sync-symbols.mjs` | Copies the sprite's symbols into `index.html`, `android/`, `admin/`, `brand/` |
| `capture.mjs` | Captures at 375 / 412 / 1440, light and dark, into `design/shots/prototypes/brand/` |

Fixed colours: pine `#1A6352` (the seed), tilleul `#DAEC7A`, paper `#FFFFFF`. The accent
roles (`--um3-accent*`) and these three (`--brand-*`) are written by
`design/tokens/generate.mjs` (`pnpm tokens:generate`).

## Using the symbols in a prototype page

Add an empty symbol to the page's `<svg hidden>` block, then run the sync:

```html
<symbol id="brand-mark"></symbol>
<symbol id="ill-repos"></symbol>
```

```bash
node design/prototypes/brand/sync-symbols.mjs
```

Markup for the lockup, an illustration and the protection light is documented in
`design/prototypes/assets/kit.css`, section "Brand".

## Export to `android/`

Today the app has one plain vector (`res/drawable/ic_launcher.xml`, referenced as
`android:icon="@drawable/ic_launcher"`) and the notification uses
`android.R.drawable.ic_dialog_alert`. `minSdk` is 29, so the adaptive icon needs no PNG
fallback.

The layers are plain strokes and circles, so they can be written as VectorDrawables by
hand (below) or imported with Android Studio: *New > Vector Asset > Local file* on each
SVG of `android/`.

1. `res/values/ic_launcher_background.xml`

   ```xml
   <resources>
       <color name="ic_launcher_background">#1A6352</color>
   </resources>
   ```

2. `res/drawable/ic_launcher_foreground.xml`

   ```xml
   <vector xmlns:android="http://schemas.android.com/apk/res/android"
       android:width="108dp"
       android:height="108dp"
       android:viewportWidth="108"
       android:viewportHeight="108">
       <path
           android:pathData="M36.67,70.85V42.5M36.67,58.7a13.77,13.77 0,0 1,27.54 0V70.85"
           android:strokeColor="#FFFFFF"
           android:strokeLineCap="round"
           android:strokeLineJoin="round"
           android:strokeWidth="10.53" />
       <path
           android:fillColor="#DAEC7A"
           android:pathData="M65.18,37.31a5.83,5.83 0,1 0,11.66 0a5.83,5.83 0,1 0,-11.66 0z" />
   </vector>
   ```

3. `res/drawable/ic_launcher_monochrome.xml`: the same file with `#000000` for both the
   stroke and the fill. Android only reads its alpha.

4. `res/mipmap-anydpi-v26/ic_launcher.xml`

   ```xml
   <adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
       <background android:drawable="@color/ic_launcher_background" />
       <foreground android:drawable="@drawable/ic_launcher_foreground" />
       <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
   </adaptive-icon>
   ```

5. `AndroidManifest.xml`: `android:icon="@mipmap/ic_launcher"`, then delete
   `res/drawable/ic_launcher.xml`.

6. `res/drawable/ic_stat_nmcc.xml` (notification small icon: white, transparent
   background, Android tints it)

   ```xml
   <vector xmlns:android="http://schemas.android.com/apk/res/android"
       android:width="24dp"
       android:height="24dp"
       android:viewportWidth="24"
       android:viewportHeight="24">
       <path
           android:pathData="M4.72,19.07V7.17M4.72,13.97a5.78,5.78 0,0 1,11.56 0V19.07"
           android:strokeColor="#FFFFFF"
           android:strokeLineCap="round"
           android:strokeLineJoin="round"
           android:strokeWidth="5.03" />
       <path
           android:fillColor="#FFFFFF"
           android:pathData="M16.42,5a2.72,2.72 0,1 0,5.44 0a2.72,2.72 0,1 0,-5.44 0z" />
   </vector>
   ```

   In `BlockedCallNotifier.kt`: `.setSmallIcon(R.drawable.ic_stat_nmcc)` and
   `.setColor(0xFF1A6352.toInt())`.

Check on a device: circle, squircle and rounded-square masks, a themed icon on Android 13+,
and the launcher label. `app_name` is "No More Call Center" today; the prototypes use
"nomorecallcenter", which a launcher cell truncates (see `android/09-system.html`).

In-app icons: each symbol of `icons.svg` is a 24 x 24 stroke drawing (2 px, round caps and
joins), so it converts to a VectorDrawable the same way, or to an `ImageVector` in Compose.
