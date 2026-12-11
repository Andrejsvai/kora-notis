# Kora Notis

Android lietotne kora nošu glabāšanai, skenēšanai, organizēšanai un gludai lasīšanai.

UI ir **latviešu** valodā. Kods un commit ziņojumi — angļu.

## Funkcijas (MVP)

1. **Importēt** PDF un attēlus (JPG/PNG) — saglabā lokāli `files/scores/`
2. **Foto rediģēšana** — rotācija, apgriešana, spilgtums/kontrasts, dokumenta melnbaltā režīms
3. **Skenēšana** — ML Kit Document Scanner (malu noteikšana, perspektīva, dokumentu uzlabošana)
4. **Kategorijas** — dziesmu grupēšana
5. **Koncertu programmas** — sakārtots dziesmu saraksts ar ātru atvēršanu skatītājā
6. **Horizontāls nošu skatītājs** — `HorizontalPager` + prefetch ±1 + `BitmapRegionDecoder` / subsampled decode lielām lapām

## Tehnoloģijas

- Kotlin, Jetpack Compose, Material 3
- Navigation Compose
- Room (lokāla DB) + DataStore-ready deps
- CameraX (gatavs custom capture / OpenCV fallback)
- Android `PdfRenderer` PDF → PNG lapām
- Coil (attēlu ielādei, kur vajag)

### Skenēšanas izvēle: ML Kit vs OpenCV

| | ML Kit Document Scanner | OpenCV (`opencv-android`) |
|---|---|---|
| Edge detect + perspective | Iebūvēts (`SCANNER_MODE_FULL`) | Pašam jāraksta contour + warp |
| Dokumentu uzlabošana | Google pipeline (kontrasts, fona tīrīšana) | Custom adaptive threshold / sharpen |
| Offline / bez Play Services | Nē (vajag GMS) | Jā |
| Integrācijas izmaksas | Zema (IntentSender UI) | Augstāka (native `.so`, UI, pipeline) |

**MVP izvēle:** [ML Kit Document Scanner](https://developers.google.com/ml-kit/vision/doc-scanner) kā primārais CamScanner-līdzīgais ceļš — ātrākais ceļš līdz labu skenējumu kvalitātei ar malu noteikšanu un perspektīvas korekciju.

**Nākamais solis CamScanner paritātei:** pievienot OpenCV fallback ierīcēm bez GMS un smalkākai nošu specifiskai filtrācijai (asināšana, notu līniju saglabāšana, batch multi-page custom UI). CameraX jau ir dependencies.

## Prasības

- Android Studio Ladybug+ / AGP 8.7
- JDK 17
- `minSdk 26` (CameraX + modern storage)
- Fiziska ierīce vai emulator ar Google Play (ML Kit skenerim)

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
  ui/edit/             Foto rediģēšana
  ui/scan/             ML Kit skenēšana
  ui/concerts/         Koncertprogrammas
  util/                ScoreStorage, TiledBitmapLoader, ImageEditPipeline
```

## CamScanner paritātes atšķirības (zināmas)

- Nav real-time malu overlay pirms kadrēšanas ārpus ML Kit UI
- Nav manuālas stūru vilkšanas pēc skena (ML Kit UI to daļēji sedz)
- Dokumentu filtrs foto redaktorā ir ColorMatrix + threshold, nevis OpenCV adaptive
- Nav mākoņa sync / OCR / PDF eksportu no rediģētām lapām vēl
