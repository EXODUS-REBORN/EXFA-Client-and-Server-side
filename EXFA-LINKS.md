# EXFA — связи

Рабочая карта. Перед правкой смотреть сюда. После правки дописывать в «Журнал».

Версии: клиент `1.2.27`, сервер `1.1.25`. Команды только `/exfa:`. Несколько ников: `Nick1,Nick2`.

## Потоки

- Панель `ExfaScreen` шлёт `/exfa:` через `ExfaClient.command`.
- Сервер `ExfaCommands` делает действие локально или `Link.exec` / `sendWarp` на другой сервер.
- Список игроков и варпов: `PlayerListChannel` (`exfa:players`) → `PlayerListPayload` → `ListedPlayers` + `ListedWarps`.
- Осмотр/эффекты/логи: `InspectChannel` (`exfa:inspect`) → `InspectPayload` → `Inspection` / `StaffFeed` / `ListFeed`.
- Сайт: `SiteChannel` (`exfa:site`) → `SitePayload` → `ModConfig`.
- NoClip: `ExfaPlugin.sendNoclip` (`exfa:noclip`) → `NoclipState`.
- Карта панели: `TerrainView` запрашивает `exfa:terrain` → `TerrainChannel` (только прогруженные чанки). Клик по земле открывает `MapTpScreen` → `/exfa:tppos`. Клик по игроку: ещё раз — `/exfa:tp`, ПКМ — вкладка игрока.
- Между серверами: `Link` (канал `bungeecord:main`) + `DirectLink` (TCP) + `EXFA-Proxy`.

## Клиент

| Файл | Зачем |
| --- | --- |
| `ExfaClient` | Старт мода, тик клавиш и логина |
| `ExfaScreen` | Админ-панель: игрок, наказания, мир, логи, админ-чат, core, настройки |
| `ExfaNames` | Префикс команд `/exfa:` |
| `NoclipState` | Клиентский noclip. Сейчас сам включает `mayfly`/`flying` и выключает себя, если `mayfly == false` |
| `TerrainView` / `TerrainPayload` | Вкладка «Карта»: масштаб, сдвиг, чанки, игроки, варпы |
| `MapTpScreen` | Окно «кого тп» с карты. Пусто = свой ник. Команда `tppos` |
| `AskTpPayload` | Канал `exfa:asktp`, открывает `MapTpScreen` |
| `ListedPlayers` | Ники, онлайн, сервер, x/y/z |
| `ListedWarps` | `имя\|сервер\|мир\|x\|y\|z`. `local(here)` — свой сервер |
| `PlayerListPayload` | Разбор `exfa:players` |
| `Inspection` / `InspectPayload` | Инвентарь, эффекты, атрибуты, осмотр |
| `StaffFeed` | Логи, чат игрока, админ-чат, CoreProtect |
| `ListFeed` | Списки эффектов, атрибутов, варпов в окне |
| `browser/*` | Браузер Vedamirs, радиал Right Shift, логин-карточка |
| `render/*` `ui/*` | Текст, блюр, градиент, кнопки, палитра |

## Сервер

| Файл | Зачем |
| --- | --- |
| `ExfaPlugin` | Состояние: fly не хранится отдельно; `noclip`, vanish, stun, mute, spy, warps, defer. `setNoclip` включает `allowFlight`+`flying`. `tickNoclip` снимает noclip, если нет `allowFlight` |
| `ExfaCommands` | Все `/exfa:`. `fly` при выключении зовёт `clearNoclip`. `noclip`, `tppos`, `asktp`, `warp` |
| `ProtectionListener` | Урон в noclip (удушье/падение/стена). Выключение полёта (`PlayerToggleFlightEvent`) снимает noclip |
| `PlayerListChannel` | Снимок игроков с координатами и варпов |
| `Link` | Forward на другой сервер: players, describe, exec, arrive, mirror, warp |
| `DirectLink` | Прямой TCP, если proxy-канал пустой |
| `Records` | Аудит, админ-чат, история чата. Админ-чат отдаётся старые→новые на странице |
| `Vitals` | Здоровье, еда, броня |
| `CoreBridge` | CoreProtect lookup/rollback |
| `OfflineItems` | Оффлайн инвентарь и позиция |
| `InvseeListener` | Перенос предметов из invsee |
| `SiteChannel` | URL сайта на клиент |
| `TerrainChannel` | `exfa:terrain`: цвет и высота прогруженных чанков вокруг центра карты |
| `Durations` | Сроки бана/мута |

## Прокси

`EXFA_Proxy` `ExfaProxy`: каналы списка, переноса, зеркала. Очередь, если на целевом сервере никого нет.

## NoClip

Кнопка не включает полёт. Флаг остаётся, пока его не выключат. На земле `noPhysics` выключен. В полёте клиент ставит `noPhysics` в `Entity.move`, а сервер в `PlayerFailMoveEvent` пропускает `CLIPPED_INTO_BLOCK`, `MOVED_WRONGLY` и `MOVED_TOO_QUICKLY`. Без этого Paper возвращает игрока из блока, даже если клиент уже прошёл.

## Карта

Вкладка «Карта» в панели. Xaero и JourneyMap не используются. `TerrainChannel` отдаёт сетку 80×80 только по уже прогруженным чанкам. Колёсико меняет масштаб, перетаскивание двигает центр. Свои варпы зелёные и открывают телепорт, чужие серые и только подписываются. ЛКМ по игроку выбирает его, повторный ЛКМ телепортирует к нему, ПКМ открывает вкладку игрока. ЛКМ по земле открывает `MapTpScreen`.

Панель «Мир»: поле `x y z` и кнопка «На координаты» телепортируют выбранного слева игрока (`tppos`, на чужой сервер через `at`). `Link.tpposOf` выполняет это на том сервере.

## Журнал

- 2026-12-09: файл создан.
- 2026-12-09: noclip только в состоянии полёта; карта Xaero + World Map + JourneyMap; игроки всех серверов; серые варпы без телепорта; тп по координатам выбранного игрока. Клиент 1.2.21, сервер 1.1.21.
- 2026-12-09: noclip — постоянный тумблер. На земле не действует, после взлёта снова сквозь блоки, пока не выключат. Сервер 1.1.22.
- 2026-12-10: noclip через mixin на `Entity.move`, потому что тик игрока сбрасывал `noPhysics`. Xaero 26.6.2: текущий набор, цвет `xaero.hud`, команда `{x} {y} {z}`. Клиент 1.2.22, сервер 1.1.23.
