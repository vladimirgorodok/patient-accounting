# Учёт пациентов

APK (Kotlin) + веб (React) на Supabase: Auth (Email/Password), таблица `public.records` (`kind` + `data jsonb`), Storage (фото).
Схема данных и правила расчёта: [SPEC.md](SPEC.md).

## Структура

```
android/   нативное Android-приложение (Jetpack Compose)
web/       веб-клиент (Vite + React)
SPEC.md    схема базы, экраны, формулы отчислений
```

## Supabase — что уже должно быть сделано (консоль)

1. https://supabase.com → войти (GitHub или email). Проект создаётся бесплатно, без карты.
2. SQL-редактор: открыть `supabase/migrations/0001_schema.sql`, скопировать его содержимое (не путь!) и выполнить — создаст таблицу `records(id, kind, data jsonb)` и доступ. Затем там же выполнить `supabase/migrations/0002_storage.sql` (политики bucket `photos`; сначала создайте bucket).
3. Storage → создать bucket `photos`.
4. Authentication → Users → Add user (email + пароль) — им вы входите в приложение (Android APK и веб).
5. Ключи уже прописаны: Project URL `https://kfwgnxrgoutixyqkpjpm.supabase.co` и publishable key в `web/src/supabaseClient.js` и `android/.../data/SupabaseClient.kt`.

Безопасность: по умолчанию policy `allow_all_records` (открытый доступ) из миграции 0001. Для работы нескольких пользователей рекомендуется выполнить `supabase/migrations/0003_authenticated_only.sql` — тогда читать/писать данные смогут только вошедшие в аккаунт (см. раздел «Несколько пользователей»).

## Несколько пользователей

Приложение рассчитано на общую базу: все, кто вошёл в аккаунт, видят одни и те же пациентов, сеансы, справочники и отчёты, изменения синхронизируются между устройствами за 1–2 секунды.

**Как добавить второго пользователя (например, второго специалиста или второе устройство):**
1. Supabase Dashboard → **Authentication → Users → Add user → Create new user**.
2. Введите email и пароль. Включите **Auto Confirm User** (иначе Supabase попытается отправить письмо подтверждения, а бесплатная почта Supabase ограничена).
3. На другом устройстве откройте приложение (APK или веб-версию) и войдите под этим email и паролем.
4. На том же устройстве, чтобы сменить пользователя: на Android нажмите на аватар в правом верхнем углу → **Выйти**; в веб-версии — кнопка **Выйти**. Затем войдите под другим аккаунтом.

**Если нужны отдельные данные для каждого пользователя** (каждый видит только своих пациентов): после создания пользователей выполните `supabase/migrations/0004_per_user_data.sql`, подставив UID первого пользователя (Authentication → Users → UID). Код приложения менять не нужно.

Сброс/смена пароля: Authentication → Users → выбрать пользователя → **Reset password** (или отправить письмо восстановления, указав домен сайта в Authentication → URL Configuration).

## Android

Локальная подпись: `android/release.jks` (в git не входит; пароль/alias берутся из env `KS_PASS` / `KS_ALIAS`, alias по умолчанию `patients`).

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

Параметры клиента Supabase в `SupabaseClient.kt`: URL уже заполнен, заменить заглушку ключа `PASTE_ME_SUPABASE_ANON_KEY` на anon public key, иначе приложение не подключится к базе.

⚠️ **Репозиторий публичный**: keystore в него не входит (лежит только в секретах Actions). Ключи Supabase (URL, anon key) публичны по дизайну — базу защищает Auth. Пароль keystore нигде в репозитории не хранится.

## Веб

```bash
cd web
npm install
npm run build        # проверка, сборка в web/dist
npm run dev          # локально в браузере
```
1. `web/src/supabaseClient.js` и `SupabaseClient.kt` уже содержат URL и ключ проекта, закоммитить изменения.
2. Репозиторий → **Settings → Pages → Source: GitHub Actions** (один раз).
3. Запушить → workflow «Web (GitHub Pages)» соберёт и опубликует.
4. Сайт: `https://<ваш-логин>.github.io/<имя-репозитория>/`

Supabase Auth: вход по email/паролю работает с любого домена; для писем со сбросом пароля добавьте ваш `*.github.io` в Site URL в настройках Authentication.

## Экраны

Пациенты (поиск, добавление) → карточка: фото с полным экраном, данные, методы (мультивыбор), запросы (выпадающий список), история сеансов.
Календарь: месячная сетка, отметки сеансов/консультаций, список дня.
Справочники: запросы, методы + ставка отчисления (%).
Отчёт за месяц: оплаты, план отчислений, факт по дате выплаты, остаток, списки «не отчислено» и «отчислено».
