# PrimeX 1.0.0

**PrimeX (PX)** — универсальный utility-плагин PrimeDev для Minecraft-серверов на Paper и Folia.

## Требования
- Minecraft 1.20.6+
- Java 21+
- Paper или Folia
- Maven 3.9+

## Команды
| Команда | Описание |
|---|---|
| /px help | Список команд |
| /px version | Версия плагина |
| /godmode [player] | Переключить неуязвимость себе или игроку |
| /heal [player] | Восстановить здоровье и сытость |
| /kill <player> | Убить игрока |
| /revive <player> | Вернуть умершего игрока к жизни |
| /die | Убить себя |
| /maim <player> | Избить игрока до заданного уровня здоровья |
| /jesus | Ходить по воде с постепенным ускорением |

## Permissions
Все права имеют префикс `primex.`. Основные команды по умолчанию доступны операторам, а `primex.die` — всем. Для применения команд к другим игрокам предусмотрены отдельные права `primex.godmode.others` и `primex.heal.others`.

## Сборка
```bash
mvn clean package
```
Готовый JAR: `target/PrimeX-1.0.0.jar`.

## Установка
1. Соберите проект.
2. Скопируйте JAR в папку `plugins/`.
3. Перезапустите сервер.
4. Настройте `plugins/PrimeX/config.yml`.

## PrimeDev
PrimeX разработан **PrimeDev**.
