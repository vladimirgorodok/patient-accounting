# Учёт пациентов

APK (Kotlin) + веб (React) на Firebase: Auth (Email/Password), Firestore (офлайн-кэш), Storage (фото).
Схема данных и правила расчёта: [SPEC.md](SPEC.md).

## Структура

```
android/   нативное Android-приложение (Jetpack Compose)
web/       веб-клиент (Vite + React)
SPEC.md    схема базы, экраны, формулы отчислений
```

## Firebase — что уже должно быть сделано (консоль)

1. Проект `patients`, Authentication → Email/Password включён.
2. Firestore в production-режиме, регион Европа. Rules (вкладка Rules):
```
rules_version '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /{document=**} {
      allow read, write: if request.auth != null;
    }
  }
}
```
3. Storage, те же правила:
```
service firebase.storage {
  match /b/{bucket}/o {
    match /{allPaths=**} {
      allow read, write: if request.auth != null;
    }
  }
}
```
4. Первый аккаунт: Authentication → Users → Add user (email + пароль) — им вы входите в приложение.
5. Android-приложение с package `com.mypractice.patients` → скачать `google-services.json`.
6. Web-приложение → скопировать `firebaseConfig`.

## Android

1. Положить реальный `google-services.json` в `android/app/` (сейчас лежит заглушка — заменить).
2. Открыть папку `android/` в Android Studio → дать Gradle синхронизироваться.
3. Run на телефоне/эмуляторе.
4. Release-APK: `./gradlew assembleRelease` (первый раз нужен keystore — см. ниже).

### Подпись release

```
keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias patients
```
В `android/app/build.gradle.kts` добавить:
```kotlin
signingConfigs {
    create("release") {
        storeFile = file("../../release.jks")
        storePassword = System.getenv("KS_PASS") ?: ""
        keyAlias = "patients"
        keyPassword = System.getenv("KS_PASS") ?: ""
    }
}
buildTypes {
    release {
        signingConfig = signingConfigs.getByName("release")
        // ...
    }
}
```
`./gradlew assembleRelease` → `android/app/build/outputs/apk/release/app-release.apk`.

## Веб

```bash
cd web
npm install
npm run build        # проверка, сборка в web/dist
```
1. Вставить реальный `firebaseConfig` в `web/src/firebase.js` (сейчас заглушки).
2. Дев-сервер: `npm run dev`.
3. Публикация: `npm run build` → залить `web/dist` на Firebase Hosting:
```bash
npm i -g firebase-tools
firebase login
firebase init hosting   # public dir: dist, SPA: yes
firebase deploy
```

## Экраны

Пациенты (поиск, добавление) → карточка: фото с полным экраном, данные, методы (мультивыбор), запросы (выпадающий список), история сеансов.
Календарь: месячная сетка, отметки сеансов/консультаций, список дня.
Справочники: запросы, методы + ставка отчисления (%).
Отчёт за месяц: оплаты, план отчислений, факт по дате выплаты, остаток, списки «не отчислено» и «отчислено».
