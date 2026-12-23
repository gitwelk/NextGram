<a name="english"></a>

# NextGram

**Telegram at the next level.**

**English** · [Русский](#russian)

NextGram is an unofficial, open-source Telegram client for Android. It takes the official codebase further: an interface you can shape to your taste, privacy and security as the default, and speed that stays out of your way.

![License: GPL-2.0](https://img.shields.io/badge/license-GPL--2.0-blue)
![Platform: Android](https://img.shields.io/badge/platform-Android-3ddc84)

> **NextGram is not Telegram.** This is an independent community project. It is not affiliated with, endorsed by, or connected to Telegram Messenger LLP, Telegram FZ-LLC, or the official Telegram for Android developers. Telegram is a trademark of its respective owners. Please don't report NextGram issues to Telegram support.

## Why NextGram

NextGram starts from the client you already know and pushes it further:

- **Next-level UI customization.** Themes, layout and small details should follow your taste, not a default someone else picked.
- **Privacy and security first.** No added trackers, no analytics, no ads, and a codebase anyone can read.
- **Speed.** No extra layers. The app should feel fast on real phones, not just flagships.
- **Open source.** GPLv2, built in public, open to contributions.

## Status

NextGram is still young. The current build is Telegram for Android 13.4.4 with NextGram branding and its own package name. The customization work and the rest of the roadmap are in progress. This README will grow with the app.

The plugin platform is implemented and release-hardened: signed `.ngp` packages for Java, TypeScript and hybrid plugins; the QuickJS runtime, TypeScript SDK and CLI; atomic install and update; permissions; declarative settings with icons and nested screens; message and chat toolbar actions plus a host-rendered message menu; and the plugin manager and install consent UI. Plugin Manager, Community and Message Info are built-in plugins, so the settings entries come from the plugin runtime rather than hardcoded rows. The signed GitHub plugin repository, install flow, update checks, bulk download,
permission modes and revocations are implemented; the catalog is published at
`gitwelk/nextgram-plugins`. Code plugins apply color themes without a preview: semantic
tokens, raw upstream keys, custom colors, avatar shapes, profile phone masking with
replace, blur, hide and spoiler modes, and privacy controls for presence, typing, read
receipts and send delay. Screen replacement and slots are supported on the stock screens, and resources cover fonts, sounds, wallpapers, icons and allowlisted strings. Automation rules exist but run only when invoked explicitly; automatic triggers, custom repositories, the test SDK module, the Gradle plugin and the broad instrumentation suite are not shipped. Debug and R8 release builds pass. Details: [docs/plugins/README.md](docs/plugins/README.md).

Browse [available plugins](https://github.com/gitwelk/NextGram-Plugins) in the app under **NextGram Settings → Plugins → Repository**.

## Features

| Area | Today | Next |
| --- | --- | --- |
| Interface | NextGram name, icon and package; upstream 13.4.4 UI | Deeper theme control, layout options, custom accents |
| Privacy | No analytics, trackers or ads added | Privacy hardening and stricter defaults |
| Speed | Upstream performance, unchanged | Startup and memory tuning, leaner builds |

## Community

- News and releases: [@enextgram](https://t.me/enextgram)
- Ideas, bug reports and general chat: [@TheForumNext](https://t.me/TheForumNext)

If something is broken, open an issue here or describe it in the forum. Please don't send NextGram bugs to Telegram support — they can't help with them.

## Download

APKs are published in [Releases](https://github.com/gitwelk/NextGram/releases). NextGram uses the `app.nextgram.dev` package and its own signing key, so it can be installed next to the official Telegram app. It is not on Google Play.

## Build from source

You need Android Studio 2025.1.4, Android NDK 27.2.12479018 and Android SDK 36.

```bash
git clone --recursive https://github.com/gitwelk/NextGram.git
```

Then, as with upstream Telegram:

1. Put your `release.keystore` into `TMessagesProj/config`.
2. Set `RELEASE_KEY_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_STORE_PASSWORD` in `gradle.properties`.
3. Create two Firebase Android apps and put `google-services.json` next to `TMessagesProj`.
4. Fill in `TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java`.
5. Open the project in Android Studio (open it, don't import it) and build.

Details and troubleshooting: [upstream compilation guide](https://github.com/DrKLO/Telegram#compilation-guide).

If you redistribute your own build, get your own `api_id` and don't use the Telegram name or logo.

## Privacy

NextGram adds no analytics, no telemetry and no ads. The source is open, so you don't have to take our word for it.

One honest note: messages still travel through Telegram's servers, so Telegram's privacy policy applies to them. NextGram changes the client, not the network.

## Contributing

Pull requests are welcome. For anything bigger than a fix, start a thread in the [forum](https://t.me/TheForumNext) so we can agree on the direction first. Keep changes focused and the code clean.

## Based on

NextGram is built on the open-source [Telegram for Android](https://github.com/DrKLO/Telegram) client by DrKLO and contributors, used under the terms of the GNU GPLv2. See [LICENSE](LICENSE).

The NextGram Plugin SDK follows the same license with a plugin-linking exception: a plugin that uses only the public plugin API may be distributed under any license, including a proprietary one. See [LICENSE-EXCEPTION](LICENSE-EXCEPTION). Plugins that copy app code or use internals outside the public API remain subject to the GPL.

---

<a name="russian"></a>

# NextGram

**Telegram. Следующий уровень.**

[English](#english) · **Русский**

NextGram — неофициальный Telegram-клиент для Android с открытым исходным кодом. Он берёт официальную кодовую базу и идёт дальше: интерфейс, который можно подстроить под себя, приватность и безопасность по умолчанию и скорость, которая не мешает.

> **NextGram — это не Telegram.** Это независимый проект сообщества. Он не связан с Telegram Messenger LLP, Telegram FZ-LLC или официальными разработчиками Telegram для Android, не одобрен ими и не поддерживается ими. Telegram — торговая марка соответствующих владельцев. Пожалуйста, не отправляйте проблемы NextGram в поддержку Telegram.

## Зачем NextGram

NextGram начинается с клиента, который вы уже знаете, и идёт дальше:

- **Интерфейс на следующем уровне кастомизации.** Темы, раскладка и мелкие детали должны подчиняться вашему вкусу, а не выбору по умолчанию.
- **Приватность и безопасность прежде всего.** Никаких добавленных трекеров, аналитики и рекламы, а код может прочитать любой.
- **Скорость.** Никаких лишних слоёв. Приложение должно работать быстро на реальных телефонах, а не только на флагманах.
- **Открытый код.** GPLv2, разработка на виду, вклад приветствуется.

## Статус

NextGram ещё молод. Текущая сборка — это Telegram для Android 13.4.4 с брендингом NextGram и собственным именем пакета. Работа над кастомизацией и остальным роадмапом в процессе. Этот README будет расти вместе с приложением.

Платформа плагинов реализована: подписанные пакеты `.ngp` для Java-, TypeScript- и hybrid-плагинов; рантайм QuickJS, TypeScript SDK и CLI; атомарная установка и обновление; права; декларативные настройки с иконками и вложенными экранами; действия в меню сообщений и чатов, а также интерфейс управления плагинами. Plugin Manager, Community и Message Info — встроенные плагины, поэтому пункты настроек берутся из рантайма плагинов, а не из жёстко заданных строк. Подписанный GitHub-каталог, установка, проверка обновлений, массовая загрузка, режимы
прав и отзывы версий реализованы. Плагины кода применяют цветовые темы без
предпросмотра: семантические токены, raw-ключи, свои цвета, формы аватаров, маскировку
телефона в профиле с режимами замены, блюра, скрытия и спойлера, а также управление
приватностью — статусом, набором текста, прочтениями и задержкой отправки. Поддерживаются замена экранов и слоты, а также ресурсы: шрифты, звуки, обои, иконки и разрешённые строки. Правила автоматизации существуют, но запускаются только вручную; автоматические триггеры, пользовательские репозитории, тестовый SDK-модуль, Gradle-плагин и широкий instrumentation-набор пока не выпущены. Debug- и R8 release-сборки проходят. Подробности: [docs/plugins/README.md](docs/plugins/README.md).

Чтобы посмотреть [доступные плагины](https://github.com/gitwelk/NextGram-Plugins), откройте **Настройки NextGram → Плагины → Репозиторий**.

## Возможности

| Область | Сейчас | Дальше |
| --- | --- | --- |
| Интерфейс | Имя, иконка и пакет NextGram; интерфейс апстрима 13.4.4 | Более глубокая настройка тем, варианты раскладки, свои акценты |
| Приватность | Не добавлены аналитика, трекеры и реклама | Усиление приватности и более строгие настройки по умолчанию |
| Скорость | Производительность апстрима без изменений | Оптимизация запуска и памяти, более лёгкие сборки |

## Сообщество

- Новости и релизы: [@enextgram](https://t.me/enextgram)
- Идеи, сообщения об ошибках и общение: [@TheForumNext](https://t.me/TheForumNext)

Если что-то сломалось, откройте issue здесь или опишите проблему на форуме. Пожалуйста, не отправляйте баги NextGram в поддержку Telegram — там не смогут помочь.

## Загрузка

APK публикуются в [Releases](https://github.com/gitwelk/NextGram/releases). NextGram использует пакет `app.nextgram.dev` и собственный ключ подписи, поэтому его можно установить рядом с официальным Telegram. В Google Play его нет.

## Сборка из исходников

Понадобятся Android Studio 2025.1.4, Android NDK 27.2.12479018 и Android SDK 36.

```bash
git clone --recursive https://github.com/gitwelk/NextGram.git
```

Далее — как в апстриме Telegram:

1. Положите `release.keystore` в `TMessagesProj/config`.
2. Укажите `RELEASE_KEY_PASSWORD`, `RELEASE_KEY_ALIAS` и `RELEASE_STORE_PASSWORD` в `gradle.properties`.
3. Создайте два Android-приложения в Firebase и положите `google-services.json` рядом с `TMessagesProj`.
4. Заполните `TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java`.
5. Откройте проект в Android Studio (именно откройте, не импортируйте) и соберите.

Подробности и решение проблем: [инструкция апстрима](https://github.com/DrKLO/Telegram#compilation-guide).

Если вы распространяете свою сборку, получите собственный `api_id` и не используйте имя и логотип Telegram.

## Приватность

NextGram не добавляет аналитику, телеметрию и рекламу. Код открыт, так что верить нам на слово не нужно.

Честное уточнение: сообщения всё равно проходят через серверы Telegram, поэтому к ним применяется политика конфиденциальности Telegram. NextGram меняет клиент, а не сеть.

## Участие в разработке

Pull request'ы приветствуются. Для всего, что крупнее исправления, начните обсуждение на [форуме](https://t.me/TheForumNext), чтобы сначала договориться о направлении. Держите изменения сфокусированными, а код — чистым.

## Основа и лицензия

NextGram основан на клиенте [Telegram для Android](https://github.com/DrKLO/Telegram) с открытым исходным кодом от DrKLO и контрибьюторов и используется на условиях GNU GPLv2. См. [LICENSE](LICENSE).

SDK плагинов использует ту же лицензию с исключением для плагинов: плагин, который использует только публичный API, может распространяться под любой лицензией, включая проприетарную. См. [LICENSE-EXCEPTION](LICENSE-EXCEPTION). Плагины, которые копируют код приложения или используют внутренности вне публичного API, остаются под GPL.
