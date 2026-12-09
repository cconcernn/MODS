# Добавление контента

Весь игровой контент задаётся **данными**: JSON-файлами датапака, языковыми файлами и ресурсами (модели, текстуры, анимации). Java-код нужен только для нового *типа* поведения способности. Набор из 19 типов покрывает удары, рывки, снаряды, области, баффы, щиты, стойки, клоны, призывы, трансформации, комбо и пассивки.

Новый контент можно добавить:
- **датапаком** (`world/datapacks/<пак>/data/<namespace>/...`) плюс ресурспаком для моделей и текстов;
- **отдельным модом-аддоном** с теми же папками;
- **прямо в мод** (`src/main/resources`). Встроенный контент генерируется скриптами `tools/datagen/*.py`, их удобно использовать как образец.

Пространство имён (namespace) может быть любым: персонаж `mypack:naruto` из папки `data/mypack/gacha_characters/naruto.json` работает так же, как встроенные. После `/reload` новые определения синхронизируются со всеми клиентами. Модели и текстуры (ресурспак) загружаются клиентом.

## Структура папок

```
data/<ns>/gacha_characters/<id>.json      персонажи
data/<ns>/gacha_abilities/<id>.json       способности (персонажей и классов)
data/<ns>/gacha_banners/<id>.json         баннеры
data/<ns>/gacha_classes/<id>.json         классы и деревья навыков
data/<ns>/gacha_quests/<id>.json          задания
assets/<ns>/geo/character/<id>.geo.json            модель GeckoLib (Bedrock geometry)
assets/<ns>/textures/entity/character/<id>.png     текстура
assets/<ns>/animations/character/<id>.animation.json  анимации
assets/<ns>/lang/en_us.json, ru_ru.json            тексты
```

Ошибки в JSON не роняют игру: файл пропускается, а в лог пишется `Skipping invalid <папка> entry <id>: <причина>`. `/animegacha debug` показывает, сколько определений загружено.

---

## 1. Персонаж

`data/mypack/gacha_characters/rem.json`. Минимальный рабочий вариант:

```json
{
  "anime": "re_zero",
  "rarity": 5,
  "gender": "female",
  "combat_class": "warrior",
  "color": "#7FB2FF",
  "base_stats": { "health": 32, "attack": 6, "defense": 2, "speed": 0.32, "magic": 3 },
  "growth":     { "health": 1.8, "attack": 0.28, "defense": 0.1, "speed": 0, "magic": 0.1 },
  "abilities": ["rem_flail", "rem_charge"],
  "passives": [],
  "obtain": { "gacha": true }
}
```

### Все поля

| Поле | Тип | Описание |
|---|---|---|
| `name` | строка | Запасное имя, если нет ключа перевода |
| `anime` | строка | Ключ аниме (фильтры, баннеры): текст `anime.animegacha.<anime>` |
| `rarity` | 2–6 | Редкость |
| `gender` | `male`/`female`/… | Фильтры, баннеры |
| `combat_class` | строка | Отображаемый класс бойца: текст `class.animegacha.<combat_class>` (`warrior`, `mage`, `swordsman`, `assassin`, `berserker`, `guardian`, `summoner`, `healer`, `support`, `marksman`) |
| `element`, `personality`, `role` | строки | Метаданные для фильтров и диалогов |
| `tags` | список | Произвольные теги: баннеры могут собирать пул по тегам |
| `color` | `"#RRGGBB"` | Цвет имени, рамок, частиц |
| `scale` | число | Масштаб модели (1.0) |
| `base_stats` | объект | `health`, `attack`, `defense`, `speed` (≈0.3), `magic`, `knockback_resistance` на 1 уровне |
| `growth` | объект | Прибавка за уровень (те же ключи) |
| `abilities` | список id | Активные способности (из `gacha_abilities`; namespace по умолчанию — персонажа) |
| `passives` | список id | Пассивные способности |
| `ultimate` | id | Ультимейт |
| `forms` | список | Формы. Первая — `{"id": "base"}`. Поля: `model`, `texture`, `duration`, `cooldown` (тики), `final` (true — финальная форма: L100 и ранг SSS; иначе L80 и ранг S), `stat_multipliers` {attack, health, defense, speed, magic}, `abilities` (набор в форме), `particle`, `aura_color`, `animation_suffix` |
| `costumes` | список | Первый — `{"id": "default"}`. Поля: `model`, `texture`, `shard_cost`, `required_bond`, `required_awakening` |
| `inheritance` | список | Что игрок может изучить: `ability`, `bond`, `character_level`, `player_level`, `rank`, `awakening`, `quest` |
| `gifts` | объект | `liked` и `loved`: списки id предметов |
| `dialogue` | объект | Событие → число реплик (см. ниже) |
| `stories` | число | Сколько историй связи (до 4: открываются на связи 2/5/8/10) |
| `obtain` | объект | `{"gacha": true}` — участвует в гаче; `false` — только заданиями/командами |
| `hidden` | bool | Не показывается в коллекции и баннерах (служебные персонажи, например астральный дух для призывов) |
| `model`, `texture`, `animation` | id ресурса | Переопределение путей. По умолчанию `<ns>:geo/character/<id>.geo.json`, `<ns>:textures/entity/character/<id>.png`, `<ns>:animations/character/<id>.animation.json` |

Если модели или анимации нет, используется встроенная запасная модель (`fallback`), поэтому персонаж никогда не невидим.

### Баланс и открытие способностей (1.1.0)

**Характеристики по редкости.** Сервер не пересчитывает `base_stats` из JSON, но встроенные персонажи генерируются по общей таблице (`tools/datagen/characters.py`, функция `balance`). Ваши персонажи будут вписываться в иерархию, если взять за основу те же значения на 1-м уровне:

| Редкость | Здоровье | Урон | Защита |
|---|---|---|---|
| 2★ | 20 | 3 | 1 |
| 3★ | 30 | 5 | 2 |
| 4★ | 45 | 7 | 3 |
| 5★ | 65 | 10 | 4 |
| 6★ | 90 | 14 | 5 |

Дальше значения умножаются на поправку класса (`CLASS_MULT`): например, у стража больше здоровья и защиты, у лекаря меньше урона. Рост — 4,5 % базы за уровень, чтобы 6★ на 100-м уровне не упирался в лимит здоровья Minecraft (1024). Урон способностей компаньона дополнительно масштабируется по редкости (`DAMAGE_BASE / 10`), поэтому `damage` в способностях задаётся «как для 4–5★».

**Открытие способностей** определяется позицией в списке, отдельных полей не нужно:
- `abilities[0]` — L10, `abilities[1]` — L40, следующие — L50/L70/L85/L95;
- `passives[0]` — L20, следующие — L50/L80;
- `ultimate` — L60 (у 6★ дополнительно ранг владельца SS);
- формы — L80 и ранг S, формы с `"final": true` — L100 и ранг SSS;
- способность, переключающая форму (`params.form`), открывается вместе с формой.

Требуемый ранг владельца и стоимость в отряде берутся из редкости (настраиваются в `[progression]`, см. [CONFIG.md](CONFIG.md)). Открытие по уровням можно выключить (`progression.abilityLevelUnlocks=false`).

**Модель.** Голову компаньона поворачивает код через кость `neck`; у своей модели сделайте `neck` дочерней к `body` с пивотом в основании шеи, а `head` — дочерней к `neck` ([BLOCKBENCH.md](BLOCKBENCH.md)). Если `neck` нет, угол записывается в `head` (тоже абсолютным значением), но тогда анимации, двигающие `head`, будут перезаписаны взглядом.

**Пример из мода.** Персонажи 1.1.0 описаны в `tools/datagen/characters_110.py`: способности на существующих типах, 17 событий реплик, 2 истории. Модели — в `tools/modelgen/chars.py` (новые добавляйте в конец `CHARACTERS`, чтобы не сдвинуть текстуры старых).

### Тексты (`assets/mypack/lang/ru_ru.json` и `en_us.json`)

```json
{
  "character.mypack.rem.name": "Рем",
  "character.mypack.rem.bio": "Короткое описание, написанное своими словами.",
  "character.mypack.rem.costume.default": "Форма горничной",
  "character.mypack.rem.form.base": "Обычная",
  "character.mypack.rem.story.1": "Текст первой истории…",
  "anime.animegacha.re_zero": "Re:Zero",
  "dialogue.mypack.rem.greeting.0": "Я рядом. Можешь на меня рассчитывать.",
  "dialogue.mypack.rem.greeting.1": "…"
}
```

Реплики: `"dialogue": {"greeting": 2, "victory": 1}` означает ключи `dialogue.<ns>.<id>.greeting.0`, `.1` и `victory.0`.

События: `greeting`, `battle_start`, `victory`, `hurt`, `night`, `idle`, `owner_low_health`, `new_dimension`, `gift`, `gift_loved`, `recall`, `bond_up`, `talk_low`, `talk_mid`, `talk_high`, `transform`, `ultimate`, `combo`, `defeat`.

**Пишите реплики сами**, в характере персонажа, а не длинными цитатами из аниме.

---

## 2. Способность

`data/mypack/gacha_abilities/rem_flail.json`:

```json
{
  "type": "animegacha:spin",
  "category": "physical",
  "stamina": 20,
  "cooldown": 160,
  "damage": 5,
  "radius": 3.5,
  "count": 4,
  "particle": "minecraft:sweep_attack",
  "color": "#7FB2FF",
  "icon": "Fl",
  "animation": "attack",
  "sound": "minecraft:entity.player.attack.sweep",
  "params": { "interval": 6, "knockback": 0.8 }
}
```

Одна и та же способность работает у компаньона (ИИ решает, когда применять) и у игрока (если изучена через класс или наследование).

### Общие поля

| Поле | По умолчанию | Описание |
|---|---|---|
| `type` | — | Тип поведения (таблица ниже) |
| `category` | `physical` | `physical` / `magic` / `ranged` / `support`: какие характеристики и бонусы усиливают |
| `mana`, `stamina` | 0 | Стоимость (для игрока) |
| `cooldown` | 100 | Перезарядка в тиках (20 = 1 с) |
| `required_level` | 1 | Минимальный уровень |
| `damage` | 0 | Базовый урон (масштабируется характеристиками) |
| `range` | 4 | Дальность |
| `radius` | 2 | Радиус области |
| `duration` | 0 | Длительность эффектов/форм, тики |
| `amplifier` | 0 | Сила эффекта |
| `count` | 1 | Удары, снаряды, клоны, волны |
| `speed` | 1.2 | Скорость снаряда или рывка |
| `particle`, `color`, `sound` | | Визуал и звук |
| `animation` | `ability` | Триггер анимации модели: `attack`, `ability`, `ultimate`, `transform` |
| `affects_allies` | false | Действует и на союзников (щиты, баффы) |
| `ultimate`, `passive` | false | Флаги |
| `icon`, `icon_color` | | 1–2 символа для HUD и меню |
| `bonuses` | {} | Для пассивок: постоянные бонусы (ключи ниже) |
| `params` | {} | Параметры типа |

### Типы (`animegacha:<type>`)

| Тип | Действие | Параметры `params` |
|---|---|---|
| `melee_burst` | Серия ударов перед собой | `interval`, `knockback` |
| `spin` | Вихрь вокруг себя | `interval`, `knockback` |
| `dash_strike` | Рывок с уроном по пути | `knockback`, `jump` |
| `blink` | Телепорт (за спину цели), только в безопасное место | — |
| `projectile` | Снаряды | `spread`, `pierce`, `lifetime`, `ignite` |
| `area_burst` | Удар по области в точке прицела | `self_centered`, `interval`, `pull`, `launch`, `delay`, `explosion_visual`, `block_power` (ломает блоки только при `blockDestruction=true`) |
| `self_buff` | Ванильные эффекты на себя | `effects`, `heal`, `stance` |
| `heal` | Лечение на величину `damage` (масштабируется); с `affects_allies` — и союзников в `radius` | — |
| `apply_effect` | Эффект на цель | `effects`, `aoe` |
| `transform` | Компаньон: смена формы; игрок: частичный бафф | `form`, `stance`, `effects` |
| `clone` | Теневые клоны заклинателя (лимит на владельца) | — |
| `summon` | Призыв вспомогательного персонажа | `character` (id скрытого персонажа) |
| `counter` | Стойка контратаки | — |
| `reflect` | Отражение снарядов (тег `#animegacha:reflectable_projectiles`) | — |
| `shield` | Поглощение урона | `stance` |
| `taunt` | Переключить агрессию мобов на себя | — |
| `rally` | Бафф всей команде рядом | `effects` |
| `combo` | Совместная техника, нужен персонаж-партнёр рядом | `partner`, `bond` |
| `passive` | Ничего не делает при активации, даёт `bonuses` | — |

Общие для ударов параметры:
- `knockback`;
- `ignite` (поджог, секунды);
- `antimagic` (true: снимает стойки и положительные эффекты с мобов, бонус урона по тегу `#animegacha:magical`) и `magic_bonus`.

`effects` — список: `[{"effect": "minecraft:speed", "amplifier": 1, "duration": 200}]`. Можно использовать эффекты мода `animegacha:genjutsu` и `animegacha:amaterasu`. Вредные эффекты на игроках ограничены 2 с (`genjutsuMaxPlayerTicks`), поэтому полностью обездвижить игрока нельзя.

### Ключи `bonuses` (пассивки, узлы навыков, бонусы классов)

- **Плоские**: `max_health`, `armor`, `attack_damage`, `attack_speed`.
- **Доли** (0.05 = +5 %):
  - `move_speed`, `knockback_resistance`, `physical_damage`, `magic_damage`, `ranged_damage`;
  - `crit_chance`, `crit_damage`, `dodge`, `lifesteal`, `low_health_damage`;
  - `cooldown_reduction`, `exp_bonus`, `luck`;
  - `mana_max`, `stamina_max` (множители: 0.2 = +20 %).
- **В секунду**: `regen`, `mana_regen`, `stamina_regen`.
- **Прочее**: `ignite_seconds` — поджог при ударе.

### Новый тип поведения (Java, для аддона)

```java
AbilityTypes.register(new ResourceLocation("mypack", "chain_lightning"), new AbilityType() {
    @Override public boolean execute(AbilityContext ctx) { /* серверная логика */ return true; }
});
```

Регистрировать в `FMLCommonSetupEvent`. После этого `"type": "mypack:chain_lightning"` доступен в JSON.

### Тексты способности

```
ability.mypack.rem_flail       — название
ability.mypack.rem_flail.desc  — описание
```

---

## 3. Баннер

`data/mypack/gacha_banners/re_zero.json`:

```json
{
  "featured": "mypack:rem",
  "featured_share": 0.5,
  "pool": { "anime": ["re_zero"] },
  "color": "#7FB2FF",
  "order": 40,
  "category": "anime"
}
```

| Поле | Описание |
|---|---|
| `featured`, `featured_share` | Избранный персонаж и его доля среди выпадений его редкости |
| `pool.all` | true — все персонажи с `obtain.gacha` |
| `pool.anime`, `pool.tags`, `pool.classes`, `pool.characters` | Списки для включения |
| `pool.gender`, `pool.min_rarity`, `pool.max_rarity` | Фильтры |
| `pool.exclude` | Исключить персонажей |
| `single_cost`, `ten_cost` | Своя цена (по умолчанию из конфига) |
| `enabled` | false — скрыть |
| `order`, `color`, `category`, `title` | Порядок в списке, цвет, категория, запасной заголовок |

Название баннера: `banner.<ns>.<id>`. Баннер с пустым пулом не показывается. Шансы автоматически пересчитываются под редкости, присутствующие в пуле.

---

## 4. Класс и дерево навыков

`data/mypack/gacha_classes/spearman.json`:

```json
{
  "available": true,
  "color": "#B0E070",
  "icon": "Sp",
  "class_bonuses": { "physical_damage": 0.05 },
  "nodes": [
    { "id": "lunge", "type": "active", "x": 0, "y": 0, "cost": 1, "level": 10, "rank": "E", "requires": [], "ability": "mypack:lunge" },
    { "id": "reach", "type": "stat",   "x": 1, "y": 0, "cost": 1, "level": 10, "rank": "E", "requires": ["lunge"], "bonuses": { "attack_damage": 1.0 } },
    { "id": "lunge_up", "type": "upgrade", "x": 0, "y": 1, "cost": 1, "level": 20, "rank": "D", "requires": ["lunge"],
      "upgrade_target": "mypack:lunge", "upgrade": { "damage": 1.3, "cooldown": 0.85 } },
    { "id": "storm", "type": "ultimate", "x": 1, "y": 2, "cost": 3, "level": 50, "rank": "A", "requires": ["reach"], "ability": "mypack:spear_storm" }
  ]
}
```

- Типы узлов:
  - `active` — даёт способность `ability`;
  - `passive`, `stat` — постоянные `bonuses`;
  - `upgrade` — умножает параметры способности `upgrade_target`: `damage`, `cooldown`, `cost`, `duration`;
  - `specialization` — сильные бонусы с порогом характеристик;
  - `ultimate` — ультимейт.
- Дополнительные требования узла:
  - `stats` — минимальные характеристики, например `{"AGI": 15}` (ключи `STR`, `AGI`, `VIT`, `INT`, `PER`, `LUK`);
  - `companion` — нужно владеть персонажем;
  - `quest` — нужно выполненное задание.
- `x`, `y` задают позицию в окне дерева.

Тексты:
- `class.<ns>.<id>`, `class.<ns>.<id>.desc`;
- узлы: `skill.<ns>.<класс>.<узел>`.

---

## 5. Задание

`data/mypack/gacha_quests/hunt_ravagers.json`:

```json
{
  "category": "bounty",
  "order": 50,
  "requirements": { "level": 15, "rank": "D" },
  "repeatable": true,
  "cooldown": 24000,
  "objectives": [
    { "type": "kill", "target": "minecraft:ravager", "count": 3 },
    { "type": "collect", "target": "minecraft:emerald", "count": 10, "consume": true }
  ],
  "rewards": { "crystals": 320, "exp": 500, "items": [{ "item": "animegacha:revival_charm", "count": 1 }] }
}
```

- **Категории** (вкладки): `story`, `exploration`, `bounty`, `rank_trial`, `class`, `inheritance`, `character`.
- **Требования**: `level`, `rank`, `quest` (предыдущее задание), `character` (+`bond`), `class`.
- **Цели** (`type`, `target`, `count`, `min_health`, `consume`):

  | type | target |
  |---|---|
  | `kill` | id сущности любого мода, `#тег`, `any_hostile`, `elite`, `boss`, `any` (`min_health` — минимум здоровья цели) |
  | `companion_kill` | убийства компаньонами: id персонажа или `any` |
  | `kill_streak` | — (count = серия убийств враждебных мобов, каждое не позже 10 с после предыдущего) |
  | `use_ability` | id способности или `any` |
  | `summon` | — (count = число круток) |
  | `visit_dimension` | id измерения или `any` |
  | `discover_structure` | id структуры, `@namespace` (любая структура мода) или `any` |
  | `reach_level`, `own_characters`, `stat_total`, `visited_dimensions`, `discovered_structures` | — (count = порог) |
  | `bond`, `character_level` | id персонажа или `any` |
  | `collect` | id предмета или `#тег` |

- **Награды**:
  - валюта и опыт: `exp`, `crystals`, `seals`;
  - очки: `skill_points`, `stat_points`;
  - персонажи: `character_exp`, `shards` {персонаж: кол-во}, `active_shards`, `bond`;
  - `items`, `rank` (для испытаний ранга).

Тексты: `quest.<ns>.<id>`, `quest.<ns>.<id>.desc`.

---

## 6. Чек-лист нового персонажа

1. `gacha_characters/<id>.json`.
2. Способности `gacha_abilities/*.json`, включая ультимейт и пассивку.
3. Модель, текстура, анимации ([BLOCKBENCH.md](BLOCKBENCH.md)). Формы и костюмы со своими файлами.
4. Тексты en_us и ru_ru: имя, био, костюмы, формы, истории, реплики, способности, аниме.
5. При желании: баннер, задания `inherit_<id>` и `story_<id>`.
6. `/reload` (данные) и F3+T (ресурсы), затем `/animegacha give_character @s <ns>:<id>`.
