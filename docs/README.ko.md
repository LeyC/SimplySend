<p align="center"><a href="../README.md">简体中文</a> &ensp; <a href="README.zh-Hant.md">繁體中文</a> &ensp; <a href="README.en.md">English</a> &ensp; <a href="README.fr.md">Français</a> &ensp; <a href="README.de.md">Deutsch</a> &ensp; <a href="README.es.md">Español</a> &ensp; <a href="README.ja.md">日本語</a> &ensp; <strong>한국어</strong></p>

<p align="center">
  <picture>
    <source media="(max-width: 620px)" srcset="readme/ko/compact.webp">
    <img src="readme/ko/cover.webp" width="100%" alt="SimplySend · Android">
  </picture>
</p>

<p align="center"><strong>같은 로컬 네트워크에서 Android와 PC 브라우저 사이에 파일을 주고받으세요. 계정이나 PC 프로그램 설치가 필요 없습니다.</strong></p>

<p align="center">
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1.apk"><img src="readme/ko/download.png" width="145" alt="APK 다운로드 · SimplySend 4.0.1"></a>
  <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-preview.html"><img src="readme/ko/demo.png" width="145" alt="체험판 · HTML"></a>
</p>

<p align="center"><a href="https://github.com/LeyC/SimplySend/releases/tag/v4.0.1">v4.0.1</a> &ensp;·&ensp; Android 8.0+ &ensp;·&ensp; 1.98 MB &ensp;·&ensp; <a href="https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SHA256SUMS.txt">SHA-256</a></p>

## 필요한 폴더만 공유하기

1. 두 기기를 신뢰하는 동일한 네트워크에 연결하세요. 휴대폰에서 전용 폴더를 선택하고 공유를 시작하세요.
2. 휴대폰에 표시된 전체 주소와 페어링 코드를 PC 브라우저에 입력하세요.
3. 파일을 끌어다 놓아 업로드하거나 선택해서 다운로드하세요. 전송을 마치면 휴대폰에서 공유를 중지하세요.

<p align="center"><img width="100%" src="readme/ko/feature.webp" alt="휴대폰과 PC · 필요한 폴더만 공유하기"></p>

## 사진에 짧은 글도 곁들여 보세요

전송 기록에서 사진을 찾고 텍스트 공유로 설명을 보내세요. 오늘 사용한 데이터도 확인할 수 있어요.

<p align="center"><img width="100%" src="readme/ko/screens.webp" alt="예시 화면 · 사진에 짧은 글도 곁들여 보세요"></p>

**기기가 여러 대인가요?** [기기 센터 ↗](https://github.com/LeyC/SimplySend/releases/download/v4.0.1/SimplySend-4.0.1-device-center.html)

기기 센터를 HTML 파일로 저장하고 휴대폰 주소를 추가하세요. 다음에 파일을 열어 연결을 확인할 수 있습니다.

## 사용 안내

HTML 파일을 내려받아 PC 브라우저에서 예시 데이터를 살펴보세요. [사용 안내 · 中文](../简传-4.0.1-使用说明.md)

<details>
<summary><b>언어 변경</b></summary>

중국어 번체가 추가되어 8개 언어를 지원합니다. 휴대폰, 브라우저, 기기 센터의 오른쪽 위에서 각각 선택할 수 있습니다. 전송을 마친 후 변경하세요.

</details>

<details>
<summary><b>다운로드만 허용하려면 어떻게 하나요?</b></summary>

읽기 전용 모드를 켜세요. 하위 폴더도 공유됩니다. HTTP는 평문으로 전송하므로 암호화하려면 HTTPS를 켜고 인증서 지문을 확인하세요.

</details>

<details>
<summary><b>짧은 주소가 열리지 않나요?</b></summary>

휴대폰의 숫자 주소와 연결 진단을 사용하세요. 브라우저에서 연결을 끊으면 해당 세션만 끝납니다. Android에서 공유를 중지하세요.

</details>

## 빌드와 소스

<details>
<summary><b>소스에서 빌드하기</b></summary>

Windows · PowerShell 7 · JDK 17 · Android SDK Platform 35 · Build Tools 35.0.0

- `JAVA_HOME` → JDK 17
- `ANDROID_HOME` → Android SDK
- `lan.nearbox` · Android 8.0+

```powershell
./build.ps1
```

APK → `build/NearBox.apk`

처음 빌드할 때 로컬 서명 키가 생성됩니다. 키와 비밀번호를 커밋하지 마세요. 서명이 다르면 일반적으로 공식 버전을 덮어쓸 수 없습니다.

**기기 센터 · Node.js**

```sh
node device-center.cjs SimplySend-4.0.1-device-center.html
```

과거 태그는 보관된 소스에서 복원했습니다. 커밋 날짜는 가져온 날짜입니다.

</details>

[버전 및 체크섬](https://github.com/LeyC/SimplySend/releases/tag/v4.0.1) · [버전 기록](../HISTORY.md) · [개발 및 테스트](../DEVELOPMENT.md) · [보관 목록](../archives.json)

---

자체 코드 © [LeyC](https://github.com/LeyC) · [MIT](../LICENSE) · [타사 라이선스](../app/src/main/assets/NOTICE.txt) · [libs](../libs/)
