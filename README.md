# ShimoRadar (SmartRoad): citizen road-damage reporting
 
> Replace everything in **[square brackets]** before you submit.
 
| Group member | Admission number |
|---|---|
| [Name 1] | [Admission no.] |
| [Name 2] | [Admission no.] |
| [Name 3] | [Admission no.] |
 
- **Course:** Mobile Application Development
- **Mockups (as presented in class):** [paste the link here]
- **Demo video (7 min):** `video/` folder in this submission
- **APK:** `apk/` folder in this submission
---
 
## 1. Background, problem and solution
 
**Background.** Damaged roads (potholes, cracks, flooding) cause accidents and vehicle damage. The road authority usually finds out late and without a precise location.
 
**Problem.** Reporting is slow and vague. Citizens do not know where or how to report, and the authority has no clear picture of which damage is most urgent.
 
**Solution.** ShimoRadar lets a citizen report a road problem in seconds: take a photo, the phone adds the GPS location, and an on-device AI model suggests the type of damage. The authority (KURA) sees every report on a dashboard and a map, and updates its repair status. The citizen is notified of the change.
 
## 2. Features
 
**Citizen app**
- Live camera with real-time AI detection boxes, or pick a photo from the gallery
- Report form: photo, damage type (pre-filled by the AI), severity, location, notes
- My reports with All / Active / Fixed tabs, and a report detail screen with a progress tracker
- Map of all reports, coloured by status
- Updates screen (bell icon) when the authority changes a status
- Real distances from the phone's GPS position, nearest reports first
- Profile with editable name and an update-alerts switch
**KURA admin app** (entered from Profile with a demo PIN)
- Dashboard: totals, damage-type chart, "needs attention" list
- All reports with status tabs; change a report's status (Reported, Under repair, Repaired)
- Same map and report detail screens
**AI**
- YOLOv8-nano road-damage detector running fully on the phone (TensorFlow Lite, offline)
## 3. Screens and navigation
 
See **`ShimoRadar_Navigation_Map.png`** (and `.pdf`) for how every screen connects.
 
| Course concept | Where it is used |
|---|---|
| Navigation component | `SmartRoadApp.kt`: `NavHost`, routes, a route argument (`report/{id}`), back stack, role switch |
| Bottom navigation | Citizen bar (Home, Reports, Scan, Map, Profile) and admin bar (Dashboard, Reports, Map, Account) |
| Tabs | Segmented tab bar on the Reports screens |
| Menus | Three-dot menu on Report Detail (Share, Open in Maps) [and the Sort menu on Reports, if you add it] |
| Dialogs | About, Edit name, Admin PIN |
| Lists | `LazyColumn` of report cards |
| State | `remember`, `rememberSaveable`, `mutableStateOf`, snapshot state lists |
| Permissions | Runtime camera and location permissions |
| Intents | System share sheet, geo intent for Maps, photo picker |
| Persistence | SQLite (`ReportDatabase.kt`) and SharedPreferences (`AppSettings.kt`) |
| View interop | `AndroidView` for the CameraX preview and the osmdroid map |
 
## 4. Technology
 
| Area | Technology |
|---|---|
| Language / UI | Kotlin, Jetpack Compose, Material 3 |
| Navigation | Navigation Compose |
| Camera | CameraX (preview, capture, frame analysis) |
| Location | Google Play Services Fused Location, Geocoder |
| Map | osmdroid with OpenStreetMap tiles (internet needed for map tiles) |
| AI inference | TensorFlow Lite (`best.tflite`) |
| Storage | SQLite (reports, updates), SharedPreferences (settings) |
| Min SDK | 26 |
 
## 5. The AI model
 
- **Task:** detect 9 road-damage classes (D00, D01, D10, D11, D20, D40, D43, D44, D50) in an image.
- **Dataset:** RDD2022, a public multi-country road-damage image dataset. About 26,000 images; 5,228 held out for validation in the main run.
- **Model:** YOLOv8-nano (Ultralytics), pre-trained weights fine-tuned at 640 x 640, 50 epochs, exported to TensorFlow Lite (about 12 MB).
- **On the phone:** the image is resized to 640 x 640 and scaled to 0 to 1; the model outputs 8,400 candidate boxes, each with 4 box values and 9 class scores; the best class per box above a confidence threshold is kept; duplicates are removed with non-maximum suppression (IoU 0.45). Live camera frames are analysed about three times a second.
- **In the app:** Pothole maps to "Pothole", all crack classes to "Crack", the rest to "Other". The result is only a suggestion; the citizen can always change it.
### Model comparison (same data, same settings)
 
Class-balanced training subset (1,375 images), evaluated on the same 1,000 held-out validation images, 20 epochs each, batch 16, image size 640, Tesla T4.
 
| Model | Precision | Recall | mAP50 | mAP50-95 | Pothole mAP50 | Inference (ms/img) | Weights |
|---|---|---|---|---|---|---|---|
| YOLOv8n | 0.525 | 0.422 | 0.446 | 0.225 | 0.308 | 2.3 | 6.5 MB |
| YOLOv5nu | 0.407 | 0.478 | 0.415 | 0.217 | 0.239 | 2.4 | 5.5 MB |
| Faster R-CNN | not trained (time) | | | | | | |
 
- YOLOv8n was more accurate overall and clearly better on potholes, at the same speed. This was a single run on a small subset, so the gap is small. Classes D01 (9 boxes) and D11 (2 boxes) have too few validation examples to read anything into.
- The model used in the app was trained on the full dataset for 50 epochs: [add its precision / recall / mAP50 from your results.csv].
- Faster R-CNN was not trained in the time available. It is a two-stage detector and is typically heavier and slower; we did not measure it and make no claim about its numbers.
### Known limitations
- Trained on windscreen-view photos; extreme close-ups can be missed or mislabelled.
- No flooding class, so flooding is always chosen manually.
- Confidence is shown so the citizen can judge the suggestion.
## 6. Database
 
SQLite database `shimoradar.db` with two tables, `reports` and `events` (see **`database_schema.sql`**). The three sample reports are inserted once when the database is first created. Settings (name, update alerts) are in SharedPreferences.
 
## 7. How to build and run
 
1. Install Android Studio and the Android SDK (the project's compile SDK is shown in `app/build.gradle.kts`).
2. Open the project folder `ShimoRadar` and let Gradle sync (internet needed the first time).
3. Make sure `app/src/main/assets/best.tflite` exists (it is included).
4. Run on a phone with USB debugging, or use the APK in the `apk/` folder.
5. Allow Camera and Location when asked. Map tiles need internet; the AI works offline.
6. Admin access: Profile, then "KURA admin access", demo PIN **1234**.
## 8. Project structure
 
```
app/src/main/java/com/example/shimoradar/
  MainActivity.kt          starts the app and loads the database and AI model
  SmartRoadApp.kt          navigation graph, bottom bars, role switching
  data/                    ReportDatabase, MockData (repository), AppSettings, UserLocation,
                           ReportDraft, LocationHelper, DamageDetector, YoloDetector
  ui/components/           ReportCard, SegmentedTabs, ChoiceRow, FloatingNavBar, AdminNavBar,
                           DetectionOverlay, DetectingCameraPreview
  ui/screens/              Home, Reports, ReportDetail, ReportForm, Scan, Map, Profile, Updates,
                           AdminDashboard, AdminReports, AdminAccount
  ui/theme/                colours and theme
  ui/util/                 PhotoUtils
app/src/main/assets/best.tflite   the trained YOLOv8n model
```
 
## 9. Credits and licences
 
- **RDD2022** road-damage dataset (Arya et al., 2022). [verify and paste the full reference]
- **Ultralytics YOLOv8 and YOLOv5**: model architecture and training tools (AGPL-3.0).
- **TensorFlow Lite**, **Jetpack Compose**, **CameraX**, **Navigation Compose**: Google / AndroidX (Apache 2.0).
- **osmdroid** (Apache 2.0) and map data and tiles by **OpenStreetMap contributors** (ODbL).
- Icons are custom vector drawables made for this project.
- [If your course requires it, add a short note on any AI coding assistant used and how.]
## 10. Future work
- Shared backend (for example Firebase) so citizens and the authority use different phones, with real login in place of the demo PIN
- Retrain the model with local road photos, including close-ups and wet potholes, and add a flooding class
- Push notifications for status changes
 
