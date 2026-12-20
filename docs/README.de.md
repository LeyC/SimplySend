<p align="center"><a href="../README.md">简体中文</a> &nbsp;·&nbsp; <a href="README.zh-Hant.md">繁體中文</a> &nbsp;·&nbsp; <a href="README.en.md">English</a> &nbsp;·&nbsp; <a href="README.fr.md">Français</a> &nbsp;·&nbsp; <strong>Deutsch</strong> &nbsp;·&nbsp; <a href="README.es.md">Español</a> &nbsp;·&nbsp; <a href="README.ja.md">日本語</a> &nbsp;·&nbsp; <a href="README.ko.md">한국어</a></p>

<div align="center">
  <img src="../brand/celadon.png" width="88" alt="SimplySend">
  <h1>SimplySend</h1>
  <p><b>Öffne einen Ordner deines Smartphones im PC-Browser und ziehe Dateien hinein.</b></p>
  <p>
    <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><img alt="v4.0.0" src="https://img.shields.io/badge/Release-v4.0.0-265ae5?style=flat-square"></a>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-32805b?style=flat-square&amp;logo=android&amp;logoColor=white">
    <a href="../LICENSE"><img alt="MIT" src="https://img.shields.io/badge/License-MIT-56647a?style=flat-square"></a>
  </p>
  <p><a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0.apk"><b>APK herunterladen</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-preview.html"><b>Interaktive Demo</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-device-center.html"><b>Geräteübersicht</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><b>Version und Prüfsummen</b></a></p>
</div>

## ✨ Funktionen

| Funktion | Verwendung |
| :--- | :--- |
| **Ordnerfreigabe** | Wähle einen Ordner aus. Mit Lesezugriff sind nur Anzeigen und Herunterladen möglich. |
| **Übertragungsverlauf** | Tippe auf dem Smartphone auf einen Eintrag mit Pfeil, um die Datei zu öffnen. |
| **Hintergrundhinweise** | Prüfe anhand der Hinweise die Hintergrundeinstellungen, um Abbrüche bei gesperrtem Display zu vermeiden. |

## 📸 Einblicke

<p align="center">
  <a href="../docs/images/overview.png"><img width="31%" src="../docs/images/overview.png" alt="Ordnerfreigabe"></a>
  <a href="../docs/images/detail.png"><img width="31%" src="../docs/images/detail.png" alt="Übertragungsverlauf"></a>
  <a href="../docs/images/tools.png"><img width="31%" src="../docs/images/tools.png" alt="Hintergrundhinweise"></a>
</p>
<p align="center"><sub>Ordnerfreigabe · Übertragungsverlauf · Hintergrundhinweise &nbsp; / &nbsp; Beispieldaten · v4.0.0</sub></p>

## 🚀 Erste Schritte

1. Verbinde beide Geräte mit demselben vertrauenswürdigen lokalen Netzwerk. Gib einen leeren Ordner frei.
2. Gib die angezeigte Adresse und den Kopplungscode im PC-Browser ein. Ziehe Dateien zum Hochladen auf die Seite.
3. Beende danach die Freigabe. HTTP überträgt Daten im Klartext. Aktiviere zur Verschlüsselung HTTPS und prüfe den Zertifikatsfingerabdruck.

> Keine Installation am PC nötig. Die Demo simuliert die Freigabe.

📖 [Anleitung · 中文](../简传-4.0.0-使用说明.md)

## 🛠️ Aus dem Quellcode bauen

<details>
<summary>Windows · PowerShell 7 · JDK 17 · Android SDK 35</summary>

- Android SDK Platform 35 · Build Tools 35.0.0
- <code>JAVA_HOME</code> → JDK 17 · <code>ANDROID_HOME</code> → Android SDK
- <code>lan.nearbox</code> · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

Beim ersten Build werden lokale Signaturschlüssel erzeugt. Veröffentliche weder Schlüssel noch Passwörter. Eine andere Signatur verhindert meist das Überschreiben der offiziellen Version.

**Geräteübersicht · Node.js**

```sh
node device-center.cjs SimplySend.html
```

</details>

## 📚 Verlauf

[Verlauf](../HISTORY.md) · [Entwicklerhinweise](../DEVELOPMENT.md) · [Archivliste](../archives.json)

Frühere Tags stammen aus archivierten Quellständen. Die Commit-Daten zeigen den Importzeitpunkt.

---

Projektcode © LeyC · [MIT](../LICENSE)

Drittlizenzen · [NOTICE](../app/src/main/assets/NOTICE.txt) · [libs](../libs/)
