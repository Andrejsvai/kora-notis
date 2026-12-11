# Kora Notis

Android lietotne kora nošu glabāšanai, skenēšanai, organizēšanai un gludai lasīšanai.

UI ir **latviešu** valodā. Kods un commit ziņojumi — angļu.

## Funkcijas (MVP)

1. **Importēt** PDF un attēlus (JPG/PNG) — saglabā lokāli `files/scores/`
2. **Foto rediģēšana** — rotācija, apgriešana, spilgtums/kontrasts, **OpenCV adaptive** dokumenta M/B
3. **Skenēšana**
   - **CameraX + OpenCV**: reāllaika malu overlay, manuāla stūru vilkšana, perspektīvas warp, adaptive B&W
   - **ML Kit Document Scanner**: ātrais GMS ceļš (multi-page)
4. **Kategorijas** — dziesmu grupēšana
5. **Koncertu programmas** — sakārtots dziesmu saraksts ar ātru atvēršanu skatītājā
6. **Horizontāls nošu skatītājs** — `HorizontalPager` + prefetch ±1 + `BitmapRegionDecoder` / subsampled decode lielām lapām

## Tehnoloģijas

- Kotlin, Jetpack Compose, Material 3
- Navigation Compose
- Room (lokāla DB) + DataStore-ready deps
- CameraX + **OpenCV 4.10** (`org.opencv:opencv`)
- ML Kit Document Scanner (GMS)
- Android `PdfRenderer` PDF → PNG lapām
- Coil

### Skenēšanas izvēle: ML Kit vs OpenCV

| | ML Kit Document Scanner | OpenCV + CameraX (custom) |
|---|---|---|
| Edge detect + perspective | Iebūvēts (`SCANNER_MODE_FULL`) | Canny + contour + `warpPerspective` |
| Live overlay | ML Kit UI | CameraX `ImageAnalysis` + Compose canvas |
| Manual corners | ML Kit UI | Draggable TL/TR/BR/BL after capture |
| Dokumentu uzlabošana | Google pipeline | Adaptive Gaussian threshold |
| Offline / bez Play Services | Nē | Jā |

**Abi ceļi ir pieejami** skenēšanas hub ekrānā. Custom OpenCV ceļš aizver galvenās CamScanner paritātes atšķirības; ML Kit paliek ērtai multi-page GMS skenēšanai.

## Prasības

- Android Studio Ladybug+ / AGP 8.7
- JDK 17
- `minSdk 26` (CameraX + modern storage)
- Fiziska ierīce kamerai; Play Services emulatoram ML Kit ceļam

## Palaišana

```bash
./gradlew :app:assembleDebug
```

Atver projektu Android Studio un palaid `app` uz ierīces.

## Projekta struktūra

```
app/src/main/java/lv/koranotis/app/
  data/local/          Room entities + DAOs
  data/repository/     LibraryRepository
  ui/library/          Bibliotēka + kategorijas
  ui/viewer/           Horizontālais skatītājs
  ui/edit/             Foto rediģēšana (OpenCV adaptive B&W)
  ui/scan/             ML Kit + CameraX overlay + corner edit
  ui/concerts/         Koncertprogrammas
  util/                OpenCvDocumentPipeline, ScoreStorage, TiledBitmapLoader, …
```

## CamScanner paritātes atšķirības (atlikuši)

- Nav batch multi-page custom UI (vairākas lapas pēc kārtas custom ceļā)
- Nav OCR / mākoņa sync / PDF eksporta no rediģētām lapām
- Live edge detect ir downsampled (≈320px) stabilitātei — ļoti sarežģīti fona gadījumi var palaist garām
