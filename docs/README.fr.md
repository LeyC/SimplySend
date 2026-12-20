<p align="center"><a href="../README.md">简体中文</a> &ensp; <a href="README.zh-Hant.md">繁體中文</a> &ensp; <a href="README.en.md">English</a> &ensp; <strong>Français</strong> &ensp; <a href="README.de.md">Deutsch</a> &ensp; <a href="README.es.md">Español</a> &ensp; <a href="README.ja.md">日本語</a> &ensp; <a href="README.ko.md">한국어</a></p>

<p align="center">
  <picture>
    <source media="(max-width: 620px)" srcset="readme/fr/compact.webp">
    <img src="readme/fr/cover.webp" width="100%" alt="SimplySend · Android">
  </picture>
</p>

<p align="center"><strong>Transférez des fichiers entre Android et un navigateur sur le même réseau local. Aucun compte ni logiciel à installer sur l’ordinateur.</strong></p>

<p align="center">
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1.apk"><img src="readme/fr/download.png" width="145" alt="Télécharger l’APK · SimplySend 4.0.1"></a>
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-preview.html"><img src="readme/fr/demo.png" width="145" alt="Démo interactive · HTML"></a>
</p>

<p align="center"><a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.1">v4.0.1</a> &ensp;·&ensp; Android 8.0+ &ensp;·&ensp; 1.98 MB &ensp;·&ensp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SHA256SUMS.txt">SHA-256</a></p>

## Partager un seul dossier

1. Connectez les deux appareils au même réseau local de confiance. Choisissez un dossier dédié sur le téléphone et activez le partage.
2. Dans le navigateur de l’ordinateur, saisissez l’adresse complète puis le code affichés sur le téléphone.
3. Déposez les fichiers pour les envoyer ou sélectionnez-les pour les télécharger. Une fois le transfert terminé, désactivez le partage sur Android.

<p align="center"><img width="100%" src="readme/fr/feature.webp" alt="Téléphone et ordinateur · Partager un seul dossier"></p>

## Un mot pour accompagner les photos

Retrouvez une photo dans l’historique, envoyez sa légende via le texte partagé et consultez le volume transféré aujourd’hui.

<p align="center"><img width="100%" src="readme/fr/screens.webp" alt="Aperçu · Un mot pour accompagner les photos"></p>

**Plusieurs appareils ?** [Centre des appareils ↗](https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-device-center.html)

Enregistrez le centre des appareils au format HTML et ajoutez les adresses des téléphones. Rouvrez le fichier pour vérifier les connexions.

## Guide pratique

Téléchargez le fichier HTML et ouvrez-le sur un ordinateur pour explorer les données fictives. [Guide · 中文](../简传-4.0.1-使用说明.md)

<details>
<summary><b>Choisir la langue</b></summary>

Le chinois traditionnel porte à huit le nombre de langues disponibles. Le téléphone, le navigateur et le centre des appareils ont chacun un menu en haut à droite. Terminez les transferts avant tout changement.

</details>

<details>
<summary><b>Peut-on limiter l’accès au téléchargement ?</b></summary>

Activez la lecture seule. Le partage inclut les sous-dossiers. HTTP transmet en clair. Pour chiffrer les données, activez HTTPS et vérifiez l’empreinte du certificat.

</details>

<details>
<summary><b>L’adresse courte ne fonctionne pas ?</b></summary>

Essayez l’adresse numérique et lancez le diagnostic sur le téléphone. Déconnecter le navigateur ferme seulement la session. Arrêtez le partage sur Android.

</details>

## Compilation et sources

<details>
<summary><b>Compiler les sources</b></summary>

Windows · PowerShell 7 · JDK 17 · Android SDK Platform 35 · Build Tools 35.0.0

- `JAVA_HOME` → JDK 17
- `ANDROID_HOME` → Android SDK
- `lan.nearbox` · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

La première compilation crée les clés de signature locales. Ne publiez ni clés ni mots de passe. Une signature différente empêche généralement de remplacer la version officielle.

**Centre des appareils · Node.js**

```sh
node device-center.cjs SimplySend-4.0.1-device-center.html
```

Les anciens tags proviennent des sources archivées. Les dates des commits indiquent la date d’importation.

</details>

[Version et sommes de contrôle](https://github.com/LeyC/SimplySend/releases/tag/v4.0.1) · [Historique](../HISTORY.md) · [Développement et tests](../DEVELOPMENT.md) · [Archives](../archives.json)

---

Code du projet © [LeyC](https://github.com/LeyC) · [MIT](../LICENSE) · [Licences tierces](../app/src/main/assets/NOTICE.txt) · [libs](../libs/)
