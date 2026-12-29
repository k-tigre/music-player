# Changelog — AudioBook

Формат: секция `## [X.Y.Z]` с подсекциями `### RU` и `### EN` (списки `- …`).
Перед релизом заполните секцию для новой версии, запустите `.\scripts\prepare-release.ps1 book X.Y.Z`, закоммитьте и создайте тег `v.b.X.Y.Z`.

## [1.3.0] - 2026-12-29
### RU
- Обновлён плеер: обложка перелетает между мини и полным плеером, свайп вниз закрывает плеер
- Цвета ползунка и кнопки play подстраиваются под обложку книги
- Плавнее анимации библиотеки, глав и навигации
- Верхняя панель плеера лучше читается на размытой обложке

### EN
- Updated player: the cover flies between mini and full player, swipe down to close
- Seek bar and play button pick up the book cover color
- Smoother library, chapter, and navigation animations
- Player top bar is easier to read on the blurred cover

## [1.2.0] - 2026-12-27
### RU
- Обновлён экран подписки: переключатель «Год / Месяц» и пробный период на карточке плана

### EN
- Updated subscription screen: Year / Month switcher and a free trial on each plan

## [1.1.1] - 2026-10-08
### RU
- Исправлена чужая обложка при переключении книг
- Исправлен редкий краш при проверке покупок

### EN
- Fixed the wrong cover when switching between books
- Fixed a rare crash when checking purchases

## [1.1.0] - 2026-09-24
### RU
- Мягкий запрос оценки в Google Play после знакомства с приложением
- Надёжнее продление ночного таймера встряхиванием при выключенном экране

### EN
- Gentle Play Store rating prompt after you've spent some time with the app
- More reliable sleep-timer extension by shake when the screen is off

## [1.0.0] - 2026-08-16
### RU
- Библиотечные пространства (Pro): отдельные подборки книг, переключение без остановки воспроизведения
- Профили эквалайзера по устройству и типу контента с автосохранением
- До 3 пользовательских пресетов эквалайзера с переименованием
- Устойчивее работа покупок, если магазин недоступен
- Надёжнее отображение обложек без изображения

### EN
- Library Spaces (Pro): separate book collections, switch without stopping playback
- Equalizer profiles per device and content type with autosave
- Up to 3 custom equalizer presets with rename
- More reliable purchases when the store is unavailable
- More reliable cover display when artwork is missing

## [0.9.0] - 2026-08-07
### RU
- Опциональные подписки Plus/Pro: расширенный ночной таймер и эквалайзер (Plus), виджет (Pro); библиотека и воспроизведение остаются бесплатными
- Мягкий paywall, восстановление покупок и разовые «спасибо» в настройках

### EN
- Optional Plus/Pro subscriptions: advanced sleep timer and equalizer (Plus), home widget (Pro); library and playback stay free
- Soft paywall, restore purchases, and tip jar in Settings

## [0.8.2] - 2026-07-26
### RU
- Подготовка Play Billing (stub) для настройки подписок в Console

### EN
- Play Billing stub so subscriptions can be configured in Play Console

## [0.8.1] - 2026-07-20
### RU
- Исправлен краш при запуске ночного таймера

### EN
- Fixed a crash when starting the sleep timer

## [0.8.0] - 2026-07-18
### RU
- Настройки из библиотеки: тема, папки и «О приложении»
- Сканирование папок в фоне с баннером прогресса и отменой
- Исправлена ошибка при открытии настроек из библиотеки
- Улучшено отображение иконки приложения

### EN
- Library settings: theme, folders, and About
- Background folder scanning with progress banner and cancel
- Fixed a crash when opening settings from the library
- Improved app icon display

## [0.7.0] - 2026-07-14
### RU
- Настройка скорости воспроизведения
- Android Auto: поиск книг и запуск прямо из списка
- Улучшено отображение обложек в библиотеке, плеере и виджете

### EN
- Playback speed settings
- Android Auto: search books and play directly from the list
- Improved cover artwork in library, player, and home widget

## [0.6.1] - 2026-06-28
### RU
- Ночной таймер: продление встряхиванием (переворот тоже работает)
- Экран «С чего начать» при первом запуске
- Мини-плеер с кнопками перемотки ±15 сек и ±1 мин
- Мини-плеер и нижняя панель корректно учитывают системную навигационную панель

### EN
- Sleep timer: extend by shaking (flipping still works too)
- Getting started screen on first launch
- Mini player with ±15 sec and ±1 min seek buttons
- Mini player and bottom bar now respect the system navigation bar

## [0.6.0] - 2026-06-27
### RU
- Исправлено отображение процента прогресса в библиотеке
- Небольшие улучшения интерфейса

### EN
- Fixed percentage display in library progress
- Minor UI improvements

## [0.5.0] - 2026-06-27
### RU
- Виджет воспроизведения на главном экране
- Экран настроек
- Очередь прокручивается к текущей главе
- Тактильная отдача при перемотке и анимация кнопки play/pause
- Улучшения стабильности воспроизведения

### EN
- Home screen playback widget
- Settings screen
- Queue scrolls to the currently playing chapter
- Haptic feedback on seek and animated play/pause button
- Playback stability improvements

## [0.4.0] - 2026-06-17
### RU
- Раздел «Продолжить слушать» в библиотеке — недавние книги с прогрессом
- Можно свернуть раздел и убрать книгу из списка

### EN
- "Continue listening" section in the library — recent books with progress
- Collapse the section or remove a book from the list

## [0.3.8] - 2026-06-17
### RU
- Правка багов и улучшения

### EN
- Bug fixes and improvements

## [0.3.7] - 2026-06-17
### RU
- Ночной таймер: на иллюстрации переворота — подпись «Экран» и стрелки направления вращения

### EN
- Night timer: flip illustration shows screen label and rotation arrows

## [0.3.6] - 2026-06-16
### RU
- Ночной таймер: надёжнее продление переворотом телефона
- Уточнены подсказка и иллюстрация в настройках ночного таймера

### EN
- Night timer: more reliable flip-to-extend
- Clearer help text and illustration in night timer settings

## [0.3.5] - 2026-06-15
### RU
- Списки библиотеки и очереди прокручиваются под мини-плеером
- Заголовки папок в библиотеке: понятнее свернуть и развернуть

### EN
- Library and queue lists scroll under the mini player
- Folder headers in the library are easier to expand and collapse

## [0.3.4] - 2026-06-14
### RU
- Правка багов и улучшения

### EN
- Bug fixes and improvements

## [0.3.3] - 2026-06-13
### RU
- Правка багов и улучшения

### EN
- Bug fixes and improvements

## [0.3.2] - 2026-06-12
### RU
- Ночной таймер: переворот телефона снова продлевает сон
- Подсказка в настройках ночного таймера

### EN
- Night timer: flipping the phone extends sleep again
- Help text in night timer settings

## [0.3.1]

### RU
- Локализация прогресса и результатов сканирования библиотеки

### EN
- Localized library scan progress and result messages
