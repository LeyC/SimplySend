<p align="center"><a href="../README.md">简体中文</a> &nbsp;·&nbsp; <a href="README.zh-Hant.md">繁體中文</a> &nbsp;·&nbsp; <a href="README.en.md">English</a> &nbsp;·&nbsp; <strong>Français</strong> &nbsp;·&nbsp; <a href="README.de.md">Deutsch</a> &nbsp;·&nbsp; <a href="README.es.md">Español</a> &nbsp;·&nbsp; <a href="README.ja.md">日本語</a> &nbsp;·&nbsp; <a href="README.ko.md">한국어</a></p>

<div align="center">
  <img src="../brand/celadon.png" width="88" alt="SimplySend">
  <h1>SimplySend</h1>
  <p><b>Ouvrez un dossier du téléphone dans le navigateur de votre ordinateur et déposez-y vos fichiers.</b></p>
  <p>
    <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><img alt="v4.0.0" src="https://img.shields.io/badge/Release-v4.0.0-265ae5?style=flat-square"></a>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-32805b?style=flat-square&amp;logo=android&amp;logoColor=white">
    <a href="../LICENSE"><img alt="MIT" src="https://img.shields.io/badge/License-MIT-56647a?style=flat-square"></a>
  </p>
  <p><a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0.apk"><b>Télécharger l’APK</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-preview.html"><b>Démo interactive</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-device-center.html"><b>Centre des appareils</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><b>Version et sommes de contrôle</b></a></p>
</div>

## ✨ Fonctionnalités

| Fonction | Utilisation |
| :--- | :--- |
| **Partage de dossier** | Choisissez le dossier. La lecture seule permet uniquement de consulter et de télécharger les fichiers. |
| **Historique des transferts** | Sur le téléphone, touchez une entrée récente avec une flèche pour ouvrir le fichier. |
| **Alertes en arrière-plan** | Suivez les indications pour limiter les interruptions lorsque l’écran se verrouille. |

## 📸 Aperçu

<p align="center">
  <a href="../docs/images/overview.png"><img width="31%" src="../docs/images/overview.png" alt="Partage de dossier"></a>
  <a href="../docs/images/detail.png"><img width="31%" src="../docs/images/detail.png" alt="Historique des transferts"></a>
  <a href="../docs/images/tools.png"><img width="31%" src="../docs/images/tools.png" alt="Alertes en arrière-plan"></a>
</p>
<p align="center"><sub>Partage de dossier · Historique des transferts · Alertes en arrière-plan &nbsp; / &nbsp; Données fictives · v4.0.0</sub></p>

## 🚀 Premiers pas

1. Connectez les deux appareils au même réseau local de confiance. Partagez un dossier vide.
2. Saisissez dans le navigateur l’adresse et le code affichés sur le téléphone. Glissez les fichiers dans la page.
3. Arrêtez le partage après le transfert. HTTP transmet les données en clair. Pour les chiffrer, activez HTTPS et vérifiez l’empreinte du certificat.

> Aucune installation sur l’ordinateur. La démo simule le partage sans l’activer.

📖 [Guide · 中文](../简传-4.0.0-使用说明.md)

## 🛠️ Compiler les sources

<details>
<summary>Windows · PowerShell 7 · JDK 17 · Android SDK 35</summary>

- Android SDK Platform 35 · Build Tools 35.0.0
- <code>JAVA_HOME</code> → JDK 17 · <code>ANDROID_HOME</code> → Android SDK
- <code>lan.nearbox</code> · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

La première compilation crée les clés de signature locales. Ne publiez ni clés ni mots de passe. Une signature différente empêche généralement de remplacer la version officielle.

**Centre des appareils · Node.js**

```sh
node device-center.cjs SimplySend.html
```

</details>

## 📚 Historique

[Historique](../HISTORY.md) · [Notes de développement](../DEVELOPMENT.md) · [Archives](../archives.json)

Les anciens tags proviennent des sources archivées. Les dates des commits indiquent la date d’importation.

---

Code du projet © LeyC · [MIT](../LICENSE)

Licences tierces · [NOTICE](../app/src/main/assets/NOTICE.txt) · [libs](../libs/)
