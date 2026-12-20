<p align="center"><a href="../README.md">简体中文</a> &nbsp;·&nbsp; <a href="README.zh-Hant.md">繁體中文</a> &nbsp;·&nbsp; <a href="README.en.md">English</a> &nbsp;·&nbsp; <a href="README.fr.md">Français</a> &nbsp;·&nbsp; <a href="README.de.md">Deutsch</a> &nbsp;·&nbsp; <a href="README.es.md">Español</a> &nbsp;·&nbsp; <a href="README.ja.md">日本語</a> &nbsp;·&nbsp; <strong>한국어</strong></p>

<div align="center">
  <img src="../brand/celadon.png" width="88" alt="SimplySend">
  <h1>SimplySend</h1>
  <p><b>컴퓨터 브라우저에서 휴대폰 폴더를 열고 파일을 끌어다 놓으세요.</b></p>
  <p>
    <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><img alt="v4.0.0" src="https://img.shields.io/badge/Release-v4.0.0-265ae5?style=flat-square"></a>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-32805b?style=flat-square&amp;logo=android&amp;logoColor=white">
    <a href="../LICENSE"><img alt="MIT" src="https://img.shields.io/badge/License-MIT-56647a?style=flat-square"></a>
  </p>
  <p><a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0.apk"><b>APK 다운로드</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-preview.html"><b>체험판</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.0/SimplySend-4.0.0-device-center.html"><b>기기 센터</b></a> &nbsp; · &nbsp; <a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.0"><b>버전 및 체크섬</b></a></p>
</div>

## ✨ 주요 기능

| 기능 | 사용 방법 |
| :--- | :--- |
| **폴더 공유** | 공유할 폴더를 선택하세요. 읽기 전용 모드에서는 열람과 다운로드만 가능합니다. |
| **전송 기록** | 휴대폰에서 화살표가 있는 기록을 누르면 파일이 열립니다. |
| **백그라운드 알림** | 화면이 잠길 때 전송이 끊기지 않도록 안내에 따라 백그라운드 설정을 확인하세요. |

## 📸 화면 미리 보기

<p align="center">
  <a href="../docs/images/overview.png"><img width="31%" src="../docs/images/overview.png" alt="폴더 공유"></a>
  <a href="../docs/images/detail.png"><img width="31%" src="../docs/images/detail.png" alt="전송 기록"></a>
  <a href="../docs/images/tools.png"><img width="31%" src="../docs/images/tools.png" alt="백그라운드 알림"></a>
</p>
<p align="center"><sub>폴더 공유 · 전송 기록 · 백그라운드 알림 &nbsp; / &nbsp; 예시 데이터 · v4.0.0</sub></p>

## 🚀 시작하기

1. 두 기기를 신뢰할 수 있는 동일한 로컬 네트워크에 연결하고 빈 폴더를 공유하세요.
2. 컴퓨터 브라우저에 휴대폰에 표시된 주소와 페어링 코드를 입력한 뒤 파일을 끌어다 놓으세요.
3. 전송 후 공유를 중지하세요. HTTP는 평문으로 전송합니다. 암호화하려면 HTTPS를 켜고 인증서 지문을 확인하세요.

> 컴퓨터에 별도 설치가 필요 없습니다. 체험판에서는 실제 공유가 시작되지 않습니다.

📖 [사용 안내 · 中文](../简传-4.0.0-使用说明.md)

## 🛠️ 소스에서 빌드하기

<details>
<summary>Windows · PowerShell 7 · JDK 17 · Android SDK 35</summary>

- Android SDK Platform 35 · Build Tools 35.0.0
- <code>JAVA_HOME</code> → JDK 17 · <code>ANDROID_HOME</code> → Android SDK
- <code>lan.nearbox</code> · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

처음 빌드할 때 로컬 서명 키가 생성됩니다. 키와 비밀번호를 커밋하지 마세요. 서명이 다르면 일반적으로 공식 버전을 덮어쓸 수 없습니다.

**기기 센터 · Node.js**

```sh
node device-center.cjs SimplySend.html
```

</details>

## 📚 버전 기록

[버전 기록](../HISTORY.md) · [개발 문서](../DEVELOPMENT.md) · [보관 목록](../archives.json)

과거 태그는 보관된 소스에서 복원했습니다. 커밋 날짜는 가져온 날짜입니다.

---

자체 코드 © LeyC · [MIT](../LICENSE)

타사 라이선스 · [NOTICE](../app/src/main/assets/NOTICE.txt) · [libs](../libs/)
