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

Исходники уже подписаны: `android/release.jks` (пароль `patients123`, alias `patients`).

**Сборка через GitHub Actions (основной путь):**
1. Репозиторий публичный, запушить = CI запустился сам.
2. Вкладка **Actions** → workflow «Android APK» → вверху **Artifacts** → `patients-apk` → скачиваете `.apk`.
3. Подпись release-секретами репозитория: `KS_JKS` (keystore, base64), `KS_PASS`, `KS_ALIAS` (Settings → Secrets and variables → Actions). Без секретов CI отдаёт debug-APK — устанавливается, но не обновляется поверх release.
4. Версия для Releases: тег — APK прикрепится к Release:
```bash
git tag v1.0 && git push origin v1.0
```

**Локальная сборка (если есть Android Studio / JDK + SDK):**
```bash
cd android && ./gradlew assembleRelease   # подписанный, если задан KS_PASS
cd android && ./gradlew assembleDebug     # для отладки
```
`google-services.json` сейчас заглушка — заменить на реальный из консоли Firebase, иначе приложение не подключится к базе.

⚠️ **Репозиторий публичный**: keystore в него не входит (лежит только в секретах Actions). `google-services.json` и `firebaseConfig` публичны по дизайну Firebase — базу защищают правила Auth, не ключи. Пароль keystore нигде в репозитории не хранится.

## Веб

```bash
cd web
npm install
npm run build        # проверка, сборка в web/dist
npm run dev          # локально в браузере
```
1. Вставить реальный `firebaseConfig` в `web/src/firebase.js` (сейчас заглушки `PASTE_ME`), закоммитить.
2. Репозиторий → **Settings → Pages → Source: GitHub Actions** (один раз).
3. Запушить → workflow «Web (GitHub Pages)» соберёт и опубликует.
4. Сайт: `https://<ваш-логин>.github.io/<имя-репозитория>/`

Firebase Auth: домен сайта указывать не обязательно (вход по email/паролю работает с любого), но в Authentication → Settings → Authorized domains добавьте ваш `*.github.io` — пригодится для писем со сбросом пароля.

## Экраны

Пациенты (поиск, добавление) → карточка: фото с полным экраном, данные, методы (мультивыбор), запросы (выпадающий список), история сеансов.
Календарь: месячная сетка, отметки сеансов/консультаций, список дня.
Справочники: запросы, методы + ставка отчисления (%).
Отчёт за месяц: оплаты, план отчислений, факт по дате выплаты, остаток, списки «не отчислено» и «отчислено».
