# Changelog — Music Player

Формат: секция `## [X.Y.Z]` с подсекциями `### RU` и `### EN` (списки `- …`).
Перед релизом заполните секцию для новой версии, запустите `.\scripts\prepare-release.ps1 music X.Y.Z`, закоммитьте и создайте тег `v.m.X.Y.Z`.

## [1.3.0] - 2026-12-29
### RU
- Обновлён плеер: обложка перелетает между мини и полным плеером, свайп вниз закрывает плеер
- Цвета ползунка и кнопки play подстраиваются под обложку; свечение в ритме баса
- Обложка альбома перелетает в шапку альбома
- Плавнее анимации каталога, очереди и навигации
- Исправлен порядок «дальше / назад» после перестановки очереди

### EN
- Updated player: the cover flies between mini and full player, swipe down to close
- Seek bar and play button pick up the cover color; cover glow pulses with the bass
- Album cover flies into the album header
- Smoother catalog, queue, and navigation animations
- Fixed next/previous order after reordering the queue

## [1.2.0] - 2026-12-27
### RU
- Обновлён экран подписки: переключатель «Год / Месяц» и пробный период на карточке плана

### EN
- Updated subscription screen: Year / Month switcher and a free trial on each plan

## [1.1.1] - 2026-09-24
### RU
- Исправлен редкий краш при проверке покупок

### EN
- Fixed a rare crash when checking purchases

## [1.1.0] - 2026-09-24
### RU
- Мягкий запрос оценки в Google Play после знакомства с приложением

### EN
- Gentle Play Store rating prompt after you've spent some time with the app

## [1.0.0] - 2026-08-16
### RU
- Профили эквалайзера по устройству и типу контента с автосохранением
- До 3 пользовательских пресетов эквалайзера с переименованием
- Устойчивее работа покупок, если магазин недоступен
- Исправлены краши каталога при пустых именах исполнителей и отсутствующем томе MediaStore

### EN
- Equalizer profiles per device and content type with autosave
- Up to 3 custom equalizer presets with rename
- More reliable purchases when the store is unavailable
- Fixed catalog crashes with null artist names and missing MediaStore volumes

## [0.23.0] - 2026-08-07
### RU
- Опциональные подписки Plus/Pro: больше пользовательских плейлистов и эквалайзер (Plus), виджет (Pro); каталог, очередь и плеер остаются бесплатными
- Мягкий paywall, восстановление покупок и разовые «спасибо» в настройках
- Быстрее открывается список исполнителей в каталоге

### EN
- Optional Plus/Pro subscriptions: more user playlists and equalizer (Plus), home widget (Pro); catalog, queue, and player stay free
- Soft paywall, restore purchases, and tip jar in Settings
- Faster artist list loading in the catalog

## [0.22.1] - 2026-07-26
### RU
- Подготовка Play Billing (stub) для настройки подписок в Console

### EN
- Play Billing stub so subscriptions can be configured in Play Console

## [0.22.0] - 2026-07-19
### RU
- Аватарки исполнителей в каталоге и избранном (загрузка по имени с кэшем)

### EN
- Artist avatars in the catalog and favorites (name-based lookup with local cache)

## [0.21.1] - 2026-07-18
### RU
- Исправлен порядок треков в альбомах
- Улучшено отображение иконки приложения

### EN
- Fixed track order within albums
- Improved app icon display

## [0.21.0] - 2026-07-14
### RU
- Android Auto: поиск по библиотеке
- Android Auto: воспроизведение и добавление в очередь для исполнителей и альбомов
- Улучшено отображение обложек в плеере, каталоге и виджете

### EN
- Android Auto: library search
- Android Auto: play and add-to-queue for artists and albums
- Improved cover artwork in player, catalog, and home widget

## [0.20.1] - 2026-06-28
### RU
- Мини-плеер и нижняя панель корректно учитывают системную навигационную панель

### EN
- Mini player and bottom bar now respect the system navigation bar

## [0.20.0] - 2026-06-27
### RU
- Пользовательские плейлисты: создание, управление и добавление треков из каталога и очереди
- Вкладка «Избранное» — любимые треки, альбомы и исполнители
- Сердечко в списках и плеере для быстрого добавления в избранное
- Улучшения очереди: сохранение сессии и перестановка треков
- Улучшения режима перемешивания

### EN
- User playlists: create, manage, and add tracks from catalog and queue
- Favorites tab — liked tracks, albums, and artists
- Heart toggle in lists and player for quick favorites
- Queue improvements: session persistence and track reordering
- Shuffle mode improvements

## [0.19.0] - 2026-06-27
### RU
- Воспроизведение аудиофайлов, открытых из других приложений
- Режимы повтора и перемешивания очереди
- Обложки альбомов в списках библиотеки
- Экран настроек
- Виджет воспроизведения на главном экране
- Очередь прокручивается к текущему треку
- Улучшения возобновления и перехода между треками
- Тактильная отдача при перемотке и анимация кнопки play/pause
- Подсказки при назначении приложения плеером по умолчанию

### EN
- Play audio files opened from other apps
- Repeat and shuffle queue modes
- Album artwork in library lists
- Settings screen
- Home screen playback widget
- Queue scrolls to the currently playing track
- Smoother resume and track transitions
- Haptic feedback on seek and animated play/pause button
- Clearer prompts when setting the app as default player

## [0.18.7] - 2026-06-15
### RU
- Списки библиотеки и очереди прокручиваются под мини-плеером

### EN
- Library and queue lists scroll under the mini player

## [0.18.6] - 2026-06-14
### RU
- Правка багов и улучшения

### EN
- Bug fixes and improvements

## [0.18.5] - 2026-06-13
### RU
- Правка багов и улучшения

### EN
- Bug fixes and improvements

## [0.18.4] - 2026-06-13
### RU
- Правка багов и улучшения

### EN
- Bug fixes and improvements

## [0.18.3] - 2026-06-13
### RU
- Правка багов и улучшения

### EN
- Bug fixes and improvements

## [0.18.2] - 2026-06-12
### RU
- Правка багов и улучшения

### EN
- Bug fixes and improvements

## [0.18.0]

### RU
- Android Auto: просмотр библиотеки музыки в машине
- Обновления аналитики и стабильности

### EN
- Android Auto: browse your music library in the car
- Analytics and stability updates
