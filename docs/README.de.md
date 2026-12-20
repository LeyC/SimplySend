<p align="center"><a href="../README.md">简体中文</a> &ensp; <a href="README.zh-Hant.md">繁體中文</a> &ensp; <a href="README.en.md">English</a> &ensp; <a href="README.fr.md">Français</a> &ensp; <strong>Deutsch</strong> &ensp; <a href="README.es.md">Español</a> &ensp; <a href="README.ja.md">日本語</a> &ensp; <a href="README.ko.md">한국어</a></p>

<p align="center">
  <picture>
    <source media="(max-width: 620px)" srcset="readme/de/compact.webp">
    <img src="readme/de/cover.webp" width="100%" alt="SimplySend · Android">
  </picture>
</p>

<p align="center"><strong>Übertrage Dateien zwischen Android und dem PC-Browser im selben lokalen Netzwerk. Ohne Konto oder PC-Installation.</strong></p>

<p align="center">
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1.apk"><img src="readme/de/download.png" width="145" alt="APK herunterladen · SimplySend 4.0.1"></a>
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-preview.html"><img src="readme/de/demo.png" width="145" alt="Interaktive Demo · HTML"></a>
</p>

<p align="center"><a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.1">v4.0.1</a> &ensp;·&ensp; Android 8.0+ &ensp;·&ensp; 1.98 MB &ensp;·&ensp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SHA256SUMS.txt">SHA-256</a></p>

## Nur einen Ordner freigeben

1. Verbinde beide Geräte mit demselben vertrauenswürdigen Netzwerk. Wähle auf dem Smartphone einen eigenen Ordner und starte die Freigabe.
2. Gib die vollständige Adresse und anschließend den angezeigten Kopplungscode im Browser ein.
3. Ziehe Dateien zum Hochladen in das Fenster oder markiere sie zum Herunterladen. Beende danach die Freigabe auf dem Smartphone.

<p align="center"><img width="100%" src="readme/de/feature.webp" alt="Smartphone und PC · Nur einen Ordner freigeben"></p>

## Eine Nachricht zu den Fotos

Finde ein Foto im Verlauf, übertrage den Begleittext über die Textfreigabe und prüfe den heutigen Datenverbrauch.

<p align="center"><img width="100%" src="readme/de/screens.webp" alt="Beispielansichten · Eine Nachricht zu den Fotos"></p>

**Mehrere Geräte?** [Geräteübersicht ↗](https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-device-center.html)

Speichere die Geräteübersicht als HTML-Datei und füge die Adressen deiner Geräte hinzu. Öffne die Datei erneut, um die Verbindungen zu prüfen.

## Anleitung

Lade die HTML-Datei herunter und öffne die Beispieldaten im PC-Browser. [Anleitung · 中文](../简传-4.0.1-使用说明.md)

<details>
<summary><b>Sprache ändern</b></summary>

Mit traditionellem Chinesisch stehen acht Sprachen zur Verfügung. Smartphone, Browser und Geräteübersicht haben jeweils oben rechts ein Sprachmenü. Beende vor dem Wechsel laufende Übertragungen.

</details>

<details>
<summary><b>Nur Downloads erlauben?</b></summary>

Aktiviere den Lesezugriff. Die Freigabe schließt Unterordner ein. HTTP überträgt im Klartext. Aktiviere für die Verschlüsselung HTTPS und prüfe den Zertifikatsfingerabdruck.

</details>

<details>
<summary><b>Die Kurzadresse funktioniert nicht?</b></summary>

Probiere die numerische Adresse und die Verbindungsdiagnose auf dem Smartphone. Die Trennung im Browser beendet nur die Sitzung. Beende die Freigabe auf Android.

</details>

## Build und Quellcode

<details>
<summary><b>Aus dem Quellcode bauen</b></summary>

Windows · PowerShell 7 · JDK 17 · Android SDK Platform 35 · Build Tools 35.0.0

- `JAVA_HOME` → JDK 17
- `ANDROID_HOME` → Android SDK
- `lan.nearbox` · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

Beim ersten Build werden lokale Signaturschlüssel erzeugt. Veröffentliche weder Schlüssel noch Passwörter. Eine andere Signatur verhindert meist das Überschreiben der offiziellen Version.

**Geräteübersicht · Node.js**

```sh
node device-center.cjs SimplySend-4.0.1-device-center.html
```

Frühere Tags stammen aus archivierten Quellständen. Die Commit-Daten zeigen den Importzeitpunkt.

</details>

[Version und Prüfsummen](https://github.com/LeyC/SimplySend/releases/tag/v4.0.1) · [Verlauf](../HISTORY.md) · [Entwicklung und Tests](../DEVELOPMENT.md) · [Archivliste](../archives.json)

---

Projektcode © [LeyC](https://github.com/LeyC) · [MIT](../LICENSE) · [Drittlizenzen](../app/src/main/assets/NOTICE.txt) · [libs](../libs/)
