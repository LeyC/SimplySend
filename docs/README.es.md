<p align="center"><a href="../README.md">简体中文</a> &ensp; <a href="README.zh-Hant.md">繁體中文</a> &ensp; <a href="README.en.md">English</a> &ensp; <a href="README.fr.md">Français</a> &ensp; <a href="README.de.md">Deutsch</a> &ensp; <strong>Español</strong> &ensp; <a href="README.ja.md">日本語</a> &ensp; <a href="README.ko.md">한국어</a></p>

<p align="center">
  <picture>
    <source media="(max-width: 620px)" srcset="readme/es/compact.webp">
    <img src="readme/es/cover.webp" width="100%" alt="SimplySend · Android">
  </picture>
</p>

<p align="center"><strong>Transfiere archivos entre Android y el navegador del ordenador por la red local. Sin cuenta ni instalación en el ordenador.</strong></p>

<p align="center">
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1.apk"><img src="readme/es/download.png" width="145" alt="Descargar APK · SimplySend 4.0.1"></a>
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-preview.html"><img src="readme/es/demo.png" width="145" alt="Demo interactiva · HTML"></a>
</p>

<p align="center"><a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.1">v4.0.1</a> &ensp;·&ensp; Android 8.0+ &ensp;·&ensp; 1.98 MB &ensp;·&ensp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SHA256SUMS.txt">SHA-256</a></p>

## Comparte una sola carpeta

1. Conecta ambos dispositivos a la misma red local de confianza. Elige una carpeta dedicada en el móvil y activa el uso compartido.
2. En el navegador, introduce la dirección completa y el código que aparecen en el móvil.
3. Arrastra archivos para subirlos o selecciónalos para descargarlos. Al terminar, deja de compartir desde el móvil.

<p align="center"><img width="100%" src="readme/es/feature.webp" alt="Móvil y ordenador · Comparte una sola carpeta"></p>

## Envía un mensaje junto con las fotos

Encuentra una foto en el historial, envía su descripción con la función de texto compartido y consulta el tráfico del día.

<p align="center"><img width="100%" src="readme/es/screens.webp" alt="Pantallas de ejemplo · Envía un mensaje junto con las fotos"></p>

**¿Varios dispositivos?** [Centro de dispositivos ↗](https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-device-center.html)

Guarda el centro de dispositivos como archivo HTML y añade las direcciones de tus móviles. Vuelve a abrir el archivo para comprobar las conexiones.

## Guía práctica

Descarga el HTML y ábrelo en el navegador del ordenador para explorar los datos de ejemplo. [Guía · 中文](../简传-4.0.1-使用说明.md)

<details>
<summary><b>Cambiar de idioma</b></summary>

Con el chino tradicional ya hay ocho idiomas disponibles. El teléfono, el navegador y el centro de dispositivos tienen su propio menú arriba a la derecha. Termina las transferencias antes de cambiar.

</details>

<details>
<summary><b>¿Puedo permitir solo descargas?</b></summary>

Activa el modo de solo lectura. Se incluyen las subcarpetas. HTTP transmite en texto claro. Para cifrar los datos, activa HTTPS y verifica la huella del certificado.

</details>

<details>
<summary><b>¿No funciona la dirección corta?</b></summary>

Prueba la dirección numérica y el diagnóstico del móvil. Desconectar el navegador solo cierra esa sesión. Detén el uso compartido en Android.

</details>

## Compilación y código

<details>
<summary><b>Compilar desde el código fuente</b></summary>

Windows · PowerShell 7 · JDK 17 · Android SDK Platform 35 · Build Tools 35.0.0

- `JAVA_HOME` → JDK 17
- `ANDROID_HOME` → Android SDK
- `lan.nearbox` · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

La primera compilación genera claves de firma locales. No publiques claves ni contraseñas. Una firma distinta suele impedir que se reemplace la versión oficial.

**Centro de dispositivos · Node.js**

```sh
node device-center.cjs SimplySend-4.0.1-device-center.html
```

Las etiquetas históricas se reconstruyeron a partir del código archivado. Las fechas de los commits reflejan la importación.

</details>

[Versión y sumas de verificación](https://github.com/LeyC/SimplySend/releases/tag/v4.0.1) · [Historial](../HISTORY.md) · [Desarrollo y pruebas](../DEVELOPMENT.md) · [Archivos](../archives.json)

---

Código propio © [LeyC](https://github.com/LeyC) · [MIT](../LICENSE) · [Licencias de terceros](../app/src/main/assets/NOTICE.txt) · [libs](../libs/)
