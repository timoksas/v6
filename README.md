# Dialogue Menu — меню диалогов для Minecraft 1.20.4 (Fabric)

Настраиваемое меню диалога для любого персонажа или NPC: неоновые рамки, портрет, кнопки ответов,
печать текста, страницы, команды. Всё описывается обычными JSON-файлами, мод пересобирать не нужно.

Нужно: Minecraft 1.20.4, Fabric Loader 0.15+, Fabric API (для 1.20.4).

## Как получить .jar

**Вариант 1 — без установки программ (подойдёт с телефона):**
1. Создай репозиторий на github.com и загрузи в него всё содержимое этого архива
   (вместе с папкой `.github`).
2. Открой вкладку **Actions**, дождись зелёной галочки у запуска `build`.
3. Открой запуск, внизу в **Artifacts** скачай `Artifacts`. Внутри лежит `dialoguemenu-1.0.0.jar`.

**Вариант 2 — на компьютере:** установи JDK 17 или новее и выполни `./gradlew build`
(на Windows `gradlew.bat build`). Готовый файл будет в `build/libs/`.

Положи `dialoguemenu-1.0.0.jar` и Fabric API в папку `mods`.

## Первый запуск

В папке `.minecraft/config/dialoguemenu/` появятся примеры: `formik.json`, `guide.json`,
`bindings.json` и портрет `portraits/formik.png`. Открыть диалог для проверки: в игре напиши

    /dlg open formik

После правки файлов не нужно перезапускать игру: `/dlg reload` перечитает их
(и покажет ошибки в JSON, если они есть). `/dlg list` показывает все загруженные диалоги.

## Как вызывать диалог

| Способ | Как |
|---|---|
| ПКМ по существу | Задай имя через name tag (например «Формик») и запиши его в `bindings.json`. Shift+ПКМ работает как обычно. |
| Командный блок, функция, оператор | `/dialogue open @p formik` (нужны права 2+; мод должен стоять и на сервере) |
| Сам игрок, для теста | `/dlg open formik` (клиентская команда, работает без мода на сервере) |
| Из другого диалога | в варианте ответа поле `"open": "другой_диалог"` |

`bindings.json`:

    [
      { "dialogue": "formik", "name": "Формик" },
      { "dialogue": "guide", "entityType": "minecraft:villager", "name": "Гид" }
    ]

Можно указать только `name` (любое существо с таким именем), только `entityType` (все существа типа)
или оба сразу.

## Формат диалога

    {
      "speaker": "Формик",                 // имя в плашке; можно переопределить в узле
      "preset": "neon",                    // neon | classic | parchment
      "theme": { "border": "#D23CFF" },    // любой цвет пресета можно заменить
      "portrait": { "file": "formik.png" },// PNG из config/dialoguemenu/portraits/
      "layout": {
        "choices": "top_left",             // top_left | top_right | center
        "portrait": "right",               // right | left | none
        "choiceWidth": 34,                 // ширина кнопок, % экрана
        "choiceHeight": 26,
        "boxHeight": 0,                    // 0 = автоматически
        "textSpeed": 40                    // символов в секунду
      },
      "typeSound": "minecraft:block.note_block.hat",
      "pause": false,
      "start": "start",
      "nodes": {
        "start": {
          "text": "Привет, {player}!",
          "speaker": "Другое имя",         // необязательно
          "portrait": { "file": "angry.png" }, // необязательно, свой портрет для узла
          "sound": "minecraft:entity.villager.yes",
          "commands": ["me кивает"],       // выполняются при входе в узел
          "choices": [
            { "text": "Дальше", "goto": "second" },
            { "text": "Другой диалог", "open": "guide" },
            { "text": "Закрыть", "commands": ["me уходит"] }
          ]
        },
        "second": { "text": "Нет ответов: клик закроет диалог или пойдёт в next.", "next": "start" }
      }
    }

Правила:
- `{player}` в тексте и командах заменяется на ник игрока.
- Если у ответа нет `goto` и `open`, диалог закрывается.
- Если текст не помещается в рамку, он делится на страницы, клик или Enter листает дальше.
- Ответы выбираются кликом, клавишами 1–9, стрелками вверх/вниз и Enter.
- Цвета: `#RRGGBB` или `#AARRGGBB`. Ключи: border, borderHot, inner, corner, bgTop, bgBottom,
  text, textHover, name, nameLine, portraitBorder, portraitLine, portraitBgTop, portraitBgBottom,
  scanlines (`true`/`false`).
- Файлы JSON — в кодировке UTF-8. Комментарии `//` внутри JSON допустимы, как в примере выше.

## Команды в ответах

`commands` выполняются от имени игрока, поэтому у них те же права, что у него. Для серьёзных действий
(телепорт на этап, выдача предметов) используй `/trigger` или функцию датапака:

    "commands": ["trigger stage2"]

и в датапаке реагируй на `scoreboard players get @a stage2`.

## Портреты и ресурспак

- Самый простой способ — PNG в `config/dialoguemenu/portraits/`, имя файла указываешь в `"file"`.
  Размер любой, рекомендуется квадрат 128x128 или больше. Портрет масштабируется без размытия.
- Для сервера удобнее ресурспак: диалоги кладутся в `assets/<namespace>/dialogues/<имя>.json`,
  вызываются как `namespace:имя`, а портрет описывается так: `"portrait": { "texture": "namespace:textures/gui/npc.png" }`.

## Если не собралось или не работает

Мод написан без возможности проверить его сборку, поэтому при ошибке пришли текст из лога сборки
(в Actions: открой упавший шаг и скопируй красные строки) или `latest.log` из игры.
