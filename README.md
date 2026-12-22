# 🍉 Obstladen 3D

Ein interaktiver Low-Poly 3D-Obstladen (Three.js + `cannon-es` Physik-Engine + GPU Path Tracing), direkt gekoppelt an das Java-Backend (`Geschaeft`, `Bestellung`, `List`, `Queue`, `Stack`).

## 🚀 Starten

Im Terminal im Projektordner (`Obstladen`) ausführen:

```powershell
javac -d "$env:TEMP\obstladen-out" *.java
java -cp "$env:TEMP\obstladen-out" ObstladenServer
```

Danach im Browser öffnen:
👉 **http://localhost:8080**

*(Beenden im Terminal mit `Strg + C`. Durch `$env:TEMP\obstladen-out` bleiben keine `.class`-Dateien oder `out/`-Ordner im Projektverzeichnis liegen.)*

### Alternativ mit anderem Port
```powershell
java -cp "$env:TEMP\obstladen-out" ObstladenServer 8081
```

## 🎮 Steuerung & Features

- **Kamera:** Linksklick (auf leeren Bereich) zum Drehen · Rechtsklick zum Verschieben · Mausrad zum Zoomen
- **Obst & Kisten werfen:**
  - **Linksklick gedrückt halten** auf Obst oder Versandkisten → greifen & mit der Maus werfen
  - **Mausrad beim Greifen** → Greif-Weite stufenlos einstellen
  - **Rechtsklick / Leertaste beim Greifen** → 🚀 **Power-Wurf** geradeaus
- **Knöpfe unten links:**
  - `💥 Hochwerfen!` – schleudert alle Früchte und Kisten durch den Laden
  - `🧹 Aufräumen` – legt Obst & Versandkisten wieder ordentlich zurück
  - `🐢 Zeitlupe` – 25% Slow-Motion für Physik-Würfe
  - `✨ Path Tracing` – echtes progressives GPU Path Tracing mit Global Illumination (pausiert die Physik für fotorealistisches Rendern)
  - `🧼 Denoise` – **GPU À-Trous Bilateral Denoiser + Firefly-Filter** für das Path Tracing (kantenerhaltend & adaptiv nach Sample-Anzahl)
  - `⚡ FSR` – **AMD FidelityFX Super Resolution 1.0** (EASU Edge-Adaptive Spatial Upsampling + RCAS Robust Contrast-Adaptive Sharpening) mit den Presets **Ultra (77%)**, **Quality (67%)**, **Balanced (59%)**, **Perf (50%)** und Live-FPS/Auflösungs-Anzeige
  - `🔍 Collider` – zeigt die echten 3D-Modell-Collision-Shapes (`CANNON.ConvexPolyhedron`)
  - `🌇 Abendlicht` – wechselt zwischen Tages- und Abendbeleuchtung
  - `🚶 First-Person` – mit `WASD` (+ `Shift` Sprint) & Maus durch den Obstladen laufen und per Fadenkreuz greifen/werfen
  - `☀️ Wetter` – wechselt zwischen **Sonnig**, **Regen** und **Schnee** inkl. passender Beleuchtung
  - `🎄 Weihnachten` – schaltet das Weihnachtstheme ein/aus (Schneefall, verschneites Dach & Boden, Weihnachtsbaum mit Geschenken, Schneemann, funkelnde Lichterkette, Kranz & festliches Schild – standardmäßig aktiv)
  - `🧬 Datenstrukturen` – Live-Visualisierung von `List<Obst>`, `Queue<Bestellung>` (FIFO) und `Stack<Bestellung>` (LIFO)
  - `🎮 Kassier-Modus` – 60-Sekunden-Mini-Game mit Combo-Bonus, Nachschub-Kauf und Highscore
  - `👁️ Menü` – blendet die rechte Seitenleiste ein/aus
- **Seitenleiste rechts (Java-Datenstrukturen live):**
  - **Ins Lager legen (`List<Obst>`):** Rote Äpfel, grüne Äpfel, Orangen, Melonen (`assets/melone.glb`) + Mix auffüllen
  - **Bestellungen (`Queue<Bestellung>`):** Eigene oder zufällige Bestellungen aufgeben & per `Nächste Bestellung bearbeiten` abfertigen
  - **Abgefertigt (`Stack<Bestellung>`):** Alle fertig gepackten Bestellungen in LIFO-Reihenfolge ansehen

## 📁 Projektstruktur

- `Geschaeft.java`, `Bestellung.java`, `Obst.java`, `Apfel.java`, `Orange.java`, `Melone.java` – Java-Fachlogik
- `List.java`, `Queue.java`, `Stack.java` – NRW-Abitur Datenstrukturen
- `ObstladenServer.java` – eingebauter Java-HTTP-Server & JSON-API
- `web/index.html` – 3D-Engine (Three.js, `cannon-es`, `three-gpu-pathtracer`)
- `assets/melone.glb` – 3D-Melonenmodell mit gebackener Textur
