# Fehlerbericht — OrthoKey IME

Analyse-Datum: 2026-12-28 (schreibgeschützt; es wurde kein Code geändert)
Umfang: `app/src/main/java/com/orthokey/app/OrthoKeyService.kt`, `KeyboardView.kt`, Manifest-/Build-Konfiguration.

Verifikationsmethode: Codepfad-Analyse + UTF-16-Simulation der Löschlogik (widerspiegelt die
Surrogat-Semantik von Java/Kotlin) + Bytecode-Inspektion der kompilierten Klassen + Android-API-Doku.
Vorbehalt: Die Punkte in Abschnitt A setzen voraus, dass `deleteSurroundingText` in UTF-16-Codeeinheiten
zählt (Standard-Verhalten von `BaseInputConnection`; `deleteSurroundingTextInCodePoints` existiert seit
API 24, minSdk ist 26). Der Code ist intern konsistent mit Einheiten-Zählung — die Fehler sind der
asymmetrische Scan und das überzählige `afterLength`, nicht das Zählmodell.

---

## A. Text-Korruptions-Fehler (OrthoKeyService.kt)

### A1. `deleteWord`: Rechts-Scan spaltet Emojis — VERIFIZIERT (Simulation)
`deleteWord`, Zeilen 90–94.
Beim Scannen von `after` von links nach rechts prüft `isEmojiAt(after, j+1)` den Codepunkt, der *bei*
`j` endet — bei einem einzelnen High-Surrogate ist das der Surrogate selbst (0xD83D), was den Test
`>= 0x1F000` nicht besteht. Also wird der High-Surrogate als Zeichen eines Words gezählt; die
Schleife stoppt dann beim Low-Surrogate.
Ergebnis: `deleteSurroundingText(left, 1)` löscht den High-Surrogate und lässt einen verwaisten
Low-Surrogate zurück. Simuliert: Cursor mitten im Text, `"hello|😀world"` → `left=5, right=1` →
Korruption.
Der linke Scan ist sicher (beim Scan von rechts nach links wird zuerst der Low-Surrogate erreicht,
und die Schleife stoppt). Asymmetrisch.

### A2. Emoji-Zweig löscht Text *hinter* dem Cursor — VERIFIZIERT (Codepfad)
Zeilen 72 (`deleteWord`) und 127 (`deleteEmojiChar`).
`deleteSurroundingText(spaceOffset + (end - start), spaceOffset)` — das zweite Argument sollte 0 sein.
Ungeschädlich, wenn der Cursor am Textende steht; destruktiv mitten im Text (verschluckt ein Zeichen
hinter dem Cursor und fügt dann ein Leerzeichen ein).

### A3. `isEmojiAt` in beide Richtungen falsch — VERIFIZIERT (Simulation)
Zeile 56: `cp >= 0x1F000`.
- Verfehlt alle BMP-Emojis (⚡ U+26A1, ❤ U+2764, ✨ U+2728, ☀ U+2600, ⚽ U+26BD, …): simuliert
  `"hi ⚡"` → wird als Wortzeichen behandelt und mit dem Word gelöscht (widerspricht der
  Emoji-Schutz-Absicht).
- Matches zu viel: CJK Ext-B+ (U+20000+), die keine Emojis sind — die Word-Löschung stoppt bei ihnen.

### A4. Lösch-Fenster zu klein für ZWJ-Sequenzen — VERIFIZIERT (Arithmetik)
Zeile 104 (`deleteChar`, Fenster 8) und Zeile 117 (`deleteEmojiChar`, Fenster 12).
Familien-ZWJ-Sequenz 👨‍👩‍👧‍👦 = 11 UTF-16-Einheiten (7 Codepunkte). Das 8-Einheiten-Fenster kann
mitten im Cluster abschneiden → BreakIterator läuft auf einem abgeschnittenen String → partielles
Emoji-Löschen, verwaiste Surrogate/ZWJ.

### A5. `deleteEmojiChar` prüft nie auf ein Emoji — VERIFIZIERT (Codepfad)
Zeilen 115–130. Bei Text, der auf ein Leerzeichen ohne vorangehendes Emoji endet (z. B. `"hello "`),
wird die Grenze auf dem String ohne das nachgestellte Leerzeichen berechnet, `spaceOffset + clusterLen`
Einheiten gelöscht und das Leerzeichen wieder eingefügt → netto wird der Buchstabe *vor* dem Leerzeichen
gelöscht (`"hello "` → `"hell "`), obwohl der Kommentar behauptet, „das Emoji davor zu finden“.
Hat zusätzlich Fehler A2.

---

## B. Input-/State-Fehler (KeyboardView.kt)

### B1. Skin-Tone-Ersetzungslogik ist toter Code — VERIFIZIERT (Erreichbarkeit)
Zeilen 1294–1313 vs. 1389–1406.
Der Block `if (showingEmojiPopup)` behandelt `ACTION_UP` und macht `return true`, bevor der Block
`isDraggingEmojiPopup && showingEmojiPopup` bei 1389 je ausgeführt werden kann. Der aktive Pfad
(1300–1306) committet den gewählten Ton einfach an der Cursor-Position. Repro: Text `"👍 "` (vom
Tippen von 👍, das automatisch ein Leerzeichen anhängt) → 👍 im Raster lang drücken → Popup zu 🏽
ziehen → loslassen → committet `"👍🏽"` an der Cursor-Position → `"👍 👍🏽"` (doppeltes Emoji).
Der tote Block ist außerdem unvollständig: er löscht nur das nachgestellte Leerzeichen, nicht das
Basis-Emoji.

### B2. `ACTION_CANCEL` im Emoji-Modus löscht `showingEmojiPopup` nicht — VERIFIZIERT (Codepfad)
Zeilen 1440–1445. CANCEL setzt `isDraggingEmojiPopup = false`, lässt `showingEmojiPopup = true`
stehen. Folgende DOWN-Events betreten den Popup-Zweig (1294), der nur MOVE/UP/POINTER_UP behandelt,
dann `return true` (1312) → die Tastatur verschluckt Touches; das nächste UP committet eine veraltete
Skin-Tone-Auswahl bei einem veralteten Finger-X (`emojiCurrentFingerX`). Zustands-Korruption nach
jedem systemseitigen CANCEL (z. B. Gesture-Nav-Übernahme, Fensterfokuswechsel). Erholt sich erst
nach einem UP.

### B3. Anheben des zweiten Fingers tippt eine Taste ein / bricht das Halten ab — VERIFIZIERT (Codepfad)
Zeilen 1213–1261: `ACTION_POINTER_UP` teilt sich den Zweig mit `ACTION_UP` → die Tap-Erkennung läuft
auf der Position des gehobenen Pointers → `handleKeyPress`. Ein zweiter Finger wird angehoben,
während der erste gehalten wird, tippt die Taste unter ihm ein. Zusätzlich löscht Zeile 1215
`isHoldingDelete`, `isHoldingSpace`, `isHoldingEnter` unbedingt bei *jedem* Pointer-Up → bricht das
Long-Press-Repeat des ersten Fingers ab (Delete/Space-Swipe/Enter), wenn ein zweiter Finger
angehoben wird.

### B4. Kein Abbruch-Pfad für das Skin-Tone-Popup — VERIFIZIERT (Codepfad)
Zeilen 300–303: `bestEmojiPopupIdx` nutzt `minByOrNull` über eine nicht-leere Liste → gibt immer
≥ 0 zurück. Loslassen an beliebiger Stelle (auch weit weg vom Popup) committet den nächsten Ton.
Kein Abbrechen durch Wegwischen.

### B5. `defaultSkinTone` ändert sich nie — VERIFIZIERT (Codepfad)
Zeile 47: `var defaultSkinTone = 0`, wird nie neu zugewiesen. Ein per Popup gewählter Ton wird
nicht gespeichert; der nächste Tap sendet wieder den hellsten Ton. UX-Lücke, keine Korruption.

---

## C. Minor / Hygiene

### C1. `removeCallbacks`-No-ops auf Animation-Frame-Runnables
Zeilen 1320 (`scrollHandler.removeCallbacks(flingRunnable)`), 1421, 1431
(`catSlideHandler.removeCallbacks(catSlideRunnable)`). Die Runnables werden via
`View.postOnAnimation` gepostet, nicht über diese Handler → das Entfernen kann einen geplanten
Frame nie abbrechen. Ein neuer Swipe während einer laufenden Kategorie-Glide kann eine zweite
Animations-Instanz stapeln (Velocity wird doppelt pro Frame angewendet); die `!isCatSliding`-Guard
begrenzt den Schaden. Der Fling-Fall wird durch Nullsetzen von `emojiScrollVelocity` bei DOWN
abgemildert.

### C2. Toter / ungenutzter Code (grep-verifiziert)
- `swipeVel` (1409): berechnet, nie benutzt.
- `emojiPopupTapX` (285): bei 1331 geschrieben, nie gelesen.
- `paintDivider` (416), `paintPopupBg` (417), `paintPopupSel` (418): deklariert, nie benutzt.
- `flashingPopup` (484), `flashPopupKey`/`flashPopupRect`/`flashHandler`/`flashDismiss` (486–489):
  nie auf einen aktiven Wert gesetzt (flashDismiss nur in der CANCEL-Cleanup referenziert).
- `CAT_SLIDE_FRICTION_TAP` (322): Kommentar gibt zu, unbenutzt.
- `applyGestureExclusionRects` (586–590): leerer Body, nur ein Kommentar.
- Zweiter Emoji-Zweig in `deleteWord` (76–83): unerreichbar — vom `checkBefore`-Zweig überdeckt
  (identische Bedingung ohne nachgestelltes Leerzeichen; wenn eines vorhanden ist, endet `before`
  auf `' '`, also ist `isEmojiAt(before, len)` immer false).
- `threshold`-Bedingung `abs(catDragOffset/(width+1)) > 0.0f` (1410): immer true, wenn der Drag-
  Offset ungleich Null ist; effektiv: „letzte Bewegung < 200 ms her → 0.12·width, sonst 0.28·width“.

### C3. `onMeasure` ignoriert den height spec
Zeilen 565–568: erzwingt Höhe = `0.75 * width` unabhängig von `heightMeasureSpec`. Auf Displays,
die im Verhältnis kurz und breit sind, kann die Tastatur überlaufen oder abgeschnitten werden.

### C4. Emoji-Grid: Rect/Draw-Zeilenabstand-Mismatch
`buildEmojiRects` (633) ordnet Zeilen nach `emojiCellSize`; `drawEmojiMode` (991) und `emojiAtCoord`
(1484–1485) nutzen `emojiRowHeight = 1.05 * emojiCellSize`. Latent nur — das Emoji-Hit-Testing nutzt
`emojiAtCoord`, nicht `keyRects` — aber eine Falle, falls Hit-Testing jemals auf Rects umstellt.

### C5. Per-Frame-Allokationen in `onDraw`
`Paint`/`RectF`-Objekte werden in Draw-Schleifen konstruiert (z. B. 749–775, 818–839, 958–971) und
`Color.parseColor("#0D1520")` jeden Frame (718). GC-Churn / Jank-Risiko auf einer 60+-fps-Oberfläche.

### C6. Diverse State-Quirks
- `isShifted` überlebt Mode-Wechsel: Shift in SYMBOLS umschalten (keine sichtbare Wirkung) und dann
  zu MAIN wechseln → unerwartete Großbuchstaben.
- Space-Swipe-Cursor-Mathematik (1185–1192): `extracted.startOffset + extracted.selectionStart` —
  wenn ein Host `selectionStart == -1` meldet, wird `curPos = startOffset - 1` → der Cursor springt
  ein Zeichen nach links.
- Delete-Auto-Repeat feuert einmal mehr beim Loslassen (Repeat alle 60 ms während des Haltens +
  `handleKeyPress` bei UP) — leichtes Über-Löschen, Standard-Muster.
- Swipe-Delete setzt `isShifted` zurück (1204) — nicht nachvollziehbare Sonderregel.
- `deleteWord` löscht auf beiden Seiten, wenn der Cursor zwischen Words steht (`leftCount > 0 &&
  rightCount > 0` → `deleteSurroundingText(left, right)` verschmilzt die Wörter) — „Word löschen“
  löscht konventionell nur links. Design-Unklarheit.
- `findKey` 60-px-Edge-Toleranz (1564–1569) snappt zum am weitesten links/rechts liegenden Key der
  Zeile — kann nahe den Kanten den falschen Key tippen; Heuristik, so beabsichtigt.

### C7. Build-/Manifest-Konfiguration
- `app/build.gradle.kts`: doppelte appcompat-Abhängigkeit — `implementation(libs.androidx.appcompat)`
  (1.6.1 aus dem Katalog) *und* `implementation("androidx.appcompat:appcompat:1.6.1")`. Redundant;
  gleiche Version, also kein Konflikt, aber eine sollte entfernt werden.
- `AndroidManifest.xml`: `android:label="OrthoKey"` hartcodiert, obwohl `strings.xml` `app_name`
  definiert; `android:theme="@style/Theme.AppCompat"` während `themes.xml` ein unbenutztes
  `Theme.OrthoKey` definiert (sowohl Tag- als auch Nacht-Variante).
- `method.xml`: passt so wie es ist (einzelner `de_DE`-Tastatur-Subtype).

---

## Gelöster Nicht-Fehler

`window?.window?.setWindowAnimations(0)` (OrthoKeyService.kt:37) sah verdächtig aus, aber die
Bytecode-Inspektion der kompilierten Klasse plus die Android-API-Referenz bestätigen:
`InputMethodService.getWindow()` gibt `android.app.Dialog` zurück, `Dialog.getWindow()` gibt
`android.view.Window` zurück, und `Window.setWindowAnimations(int)` existiert. Gültig; tut, was es
sagt (deaktiviert die IME-Fenster-Animation).

---

## Vorgeschlagene Fix-Priorität

1. A1/A2 (Emoji-Korruption in den Lösch-Pfaden) — Datenverlust für den Nutzer.
2. B1/B2 (Skin-Tone-Popup toter Code + CANCEL-Zustands-Leck) — sichtbares Fehlverhalten, einfach zu reproduzieren.
3. B3 (Multi-Touch: Anheben tippt Keys ein / bricht Halten ab).
4. A3/A4/A5 (Emoji-Heuristik-Lücken, Fenstergrößen, fehlender Emoji-Check in `deleteEmojiChar`).
5. C-Serie (Hygiene, Performance, Konfig).