<p align="center"><a href="../README.md">简体中文</a> &nbsp;·&nbsp; <a href="README.zh-Hant.md">繁體中文</a> &nbsp;·&nbsp; <a href="README.en.md">English</a> &nbsp;·&nbsp; <a href="README.fr.md">Français</a> &nbsp;·&nbsp; <a href="README.de.md">Deutsch</a> &nbsp;·&nbsp; <strong>Español</strong> &nbsp;·&nbsp; <a href="README.ja.md">日本語</a> &nbsp;·&nbsp; <a href="README.ko.md">한국어</a></p>

<div align="center">
  <img src="../brand/celadon.png" width="88" alt="SimplySend">
  <h1>SimplySend</h1>
  <p><b>Abre una carpeta del móvil en el navegador del ordenador y arrastra archivos para transferirlos.</b></p>
  <p>
    <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><img alt="v4.0.0" src="https://img.shields.io/badge/Release-v4.0.0-265ae5?style=flat-square"></a>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-32805b?style=flat-square&amp;logo=android&amp;logoColor=white">
    <a href="../LICENSE"><img alt="MIT" src="https://img.shields.io/badge/License-MIT-56647a?style=flat-square"></a>
  </p>
  <p><a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0.apk"><b>Descargar APK</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-preview.html"><b>Demo interactiva</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-device-center.html"><b>Centro de dispositivos</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><b>Versión y sumas de verificación</b></a></p>
</div>

## ✨ Funciones

| Función | Uso |
| :--- | :--- |
| **Compartir carpetas** | Elige qué compartir. El modo de solo lectura permite únicamente consultar y descargar archivos. |
| **Historial de transferencias** | En el móvil, toca una entrada con flecha para abrir el archivo. |
| **Avisos en segundo plano** | Sigue las indicaciones para reducir las interrupciones cuando se bloquea la pantalla. |

## 📸 Capturas

<p align="center">
  <a href="../docs/images/overview.png"><img width="31%" src="../docs/images/overview.png" alt="Compartir carpetas"></a>
  <a href="../docs/images/detail.png"><img width="31%" src="../docs/images/detail.png" alt="Historial de transferencias"></a>
  <a href="../docs/images/tools.png"><img width="31%" src="../docs/images/tools.png" alt="Avisos en segundo plano"></a>
</p>
<p align="center"><sub>Compartir carpetas · Historial de transferencias · Avisos en segundo plano &nbsp; / &nbsp; Datos de ejemplo · v4.0.0</sub></p>

## 🚀 Primeros pasos

1. Conecta ambos dispositivos a la misma red local de confianza y comparte una carpeta vacía.
2. Introduce en el navegador la dirección y el código que aparecen en el móvil. Arrastra los archivos para subirlos.
3. Deja de compartir al terminar. HTTP transmite en texto claro. Para cifrar los datos, activa HTTPS y comprueba la huella del certificado.

> No necesitas instalar nada en el ordenador. La demo simula el uso compartido sin activarlo.

📖 [Guía · 中文](../简传-4.0.0-使用说明.md)

## 🛠️ Compilar desde el código fuente

<details>
<summary>Windows · PowerShell 7 · JDK 17 · Android SDK 35</summary>

- Android SDK Platform 35 · Build Tools 35.0.0
- <code>JAVA_HOME</code> → JDK 17 · <code>ANDROID_HOME</code> → Android SDK
- <code>lan.nearbox</code> · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

La primera compilación genera claves de firma locales. No publiques claves ni contraseñas. Una firma distinta suele impedir que se reemplace la versión oficial.

**Centro de dispositivos · Node.js**

```sh
node device-center.cjs SimplySend.html
```

</details>

## 📚 Historial

[Historial](../HISTORY.md) · [Notas de desarrollo](../DEVELOPMENT.md) · [Archivos](../archives.json)

Las etiquetas históricas se reconstruyeron a partir del código archivado. Las fechas de los commits reflejan la importación.

---

Código propio © LeyC · [MIT](../LICENSE)

Licencias de terceros · [NOTICE](../app/src/main/assets/NOTICE.txt) · [libs](../libs/)
