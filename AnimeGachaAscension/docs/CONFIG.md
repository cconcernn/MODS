# Конфигурация

## Серверный конфиг

Файл `world/serverconfig/animegacha-server.toml` (у каждого мира свой). На выделенном сервере его можно один раз положить в `defaultconfigs/`, чтобы новые миры получали те же значения. Forge отслеживает изменения файла и перечитывает его во время игры; мод читает значения при каждом использовании, поэтому большинство параметров действует сразу. Надёжнее всего перезапустить мир.

Описания взяты из комментариев в коде; часть параметров без комментария понятна по имени. Таблицы генерируются из настоящего файла конфига: `python3 tools/docgen/config_md.py <animegacha-server.toml>`.

**Обновление с 1.0.0.** После первого запуска сервера 1.1.0 мод один раз обновляет значения, которые изменились в 1.1.0 (шансы, гарант 6★, цены печатей, доход кристаллов, лимит активных компаньонов), — но только если в них ещё стоит старое значение по умолчанию 1.0.0. Ваши собственные значения не меняются. Файл перезаписывается атомарно, после старта сервера; в логе появляется строка «server config updated for 1.1.0».

## [general] — Общие

| Параметр | По умолчанию | Диапазон | Описание |
|---|---|---|---|
| `playerStatsEnabled` | `true` | true/false | Enable the player RPG progression (levels, stats, classes, attribute bonuses). Disabling keeps gacha and companions. |
| `allowPvp` | `false` | true/false | Allow abilities and companions to damage other players. Disabled by default. |
| `blockDestruction` | `false` | true/false | Allow explosive abilities to break blocks. Disabled by default to protect bases, Create machines and storage. |
| `particleMultiplier` | `1.0` | 0.0 … 4.0 | Multiplier for server-spawned ability particles (0 disables). |
| `companionChat` | `true` | true/false | Companions send short personality lines to their owner's chat. |

## [player_level] — Уровень и опыт игрока

| Параметр | По умолчанию | Диапазон | Описание |
|---|---|---|---|
| `maxLevel` | `100` | 1 … 1000 |  |
| `expMultiplier` | `1.0` | 0.0 … 100.0 |  |
| `curveBase` | `30.0` | 1.0 … 10000.0 | Exp to next level = curveBase * level^curveExponent + 70 |
| `curveExponent` | `1.45` | 0.5 … 4.0 |  |
| `statPointsPerLevel` | `5` | 0 … 100 |  |
| `skillPointsPerLevel` | `1` | 0 … 100 |  |
| `skillPointsPerRank` | `3` | 0 … 100 |  |
| `classUnlockLevel` | `10` | 1 … 1000 |  |
| `startingStatValue` | `5` | 0 … 1000 |  |
| `maxStatValue` | `999` | 1 … 100000 |  |
| `entityExpOverrides` | `["minecraft:warden=6", "minecraft:elder_guardian=5"]` | список | Per-entity experience multipliers for creatures from any mod, format 'modid:entity=multiplier'. Example: 'minecraft:warden=8' |

## [anti_farm] — Защита от ферм

| Параметр | По умолчанию | Диапазон | Описание |
|---|---|---|---|
| `enabled` | `true` | true/false |  |
| `windowTicks` | `6000` | 200 … 72000 |  |
| `killsBeforePenalty` | `40` | 1 … 10000 | Kills in the same area inside the window before rewards start to decrease |
| `minMultiplier` | `0.05` | 0.0 … 1.0 |  |
| `spawnerMultiplier` | `0.25` | 0.0 … 1.0 | Reward multiplier for mobs created by spawners |

## [gacha] — Гача

| Параметр | По умолчанию | Диапазон | Описание |
|---|---|---|---|
| `configVersion` | `2` | 0 … 1000 | Internal: used to update old default values when the mod is updated. Do not change. |
| `singlePullCost` | `160` | 0 … 1000000 |  |
| `tenPullCost` | `1600` | 0 … 10000000 |  |
| `rate2Star` | `50.0` | 0.0 … 100.0 | Percent chance per pull (all five are normalised to 100%) |
| `rate3Star` | `32.0` | 0.0 … 100.0 |  |
| `rate4Star` | `15.0` | 0.0 … 100.0 |  |
| `rate5Star` | `2.7` | 0.0 … 100.0 |  |
| `rate6Star` | `0.3` | 0.0 … 100.0 |  |
| `pity4Star` | `10` | 1 … 10000 | At the latest on this pull without a 4-star or better result, a 4-star or better is guaranteed |
| `pity5Star` | `80` | 1 … 10000 | Same for 5-star or better |
| `pity6Star` | `200` | 1 … 10000 | Same for 6-star. The three counters are independent; a higher result also resets the lower counters |
| `sealsPerPull` | `1` | 0 … 1000 | Astral Seals earned per pull; seals buy a chosen target character without randomness |
| `targetSealCost` | `[10, 25, 50, 120, 250]` | список | Seal cost to obtain a chosen character of rarity 2..6 (1 seal per pull = a guaranteed specific character after this many pulls) |
| `duplicateShards` | `[5, 8, 10, 15, 20]` | список | Soul Shards for a duplicate of rarity 2..6 |
| `historySize` | `60` | 0 … 1000 |  |
| `tierRewards` | `["2=animegacha:character_exp_book*2", "3=animegacha:character_exp_book*4", "3=animegacha:ascension_stone*1", "4=animegacha:greater_character_exp_book*1", "4=animegacha:ascension_stone*3", "5=animegacha:greater_character_exp_book*3", "5=animegacha:ascension_stone*8", "6=animegacha:greater_character_exp_book*6", "6=animegacha:ascension_stone*16"]` | список | Rewards for a rolled rarity when no character of that rarity exists in the banner or the standard pool. Format 'rarity=item*count'; several entries per rarity are all given |

## [attributes] — Бонусы к атрибутам

| Параметр | По умолчанию | Диапазон | Описание |
|---|---|---|---|
| `enableHealthBonus` | `true` | true/false |  |
| `enableDamageBonus` | `true` | true/false |  |
| `enableAttackSpeedBonus` | `true` | true/false |  |
| `enableMoveSpeedBonus` | `true` | true/false |  |
| `enableArmorBonus` | `true` | true/false |  |
| `enableKnockbackResistanceBonus` | `true` | true/false |  |
| `maxHealthBonus` | `40.0` | 0.0 … 1024.0 |  |
| `maxDamageBonus` | `12.0` | 0.0 … 1024.0 |  |
| `maxAttackSpeedBonus` | `0.8` | 0.0 … 10.0 |  |
| `maxMoveSpeedBonus` | `0.12` | 0.0 … 1.0 | Multiplicative, 0.1 = +10% |
| `maxArmorBonus` | `10.0` | 0.0 … 30.0 |  |
| `maxKnockbackResistanceBonus` | `0.4` | 0.0 … 1.0 |  |
| `healthPerVit` | `0.5` | 0.0 … 100.0 | Initial gain per point, bonuses use diminishing returns toward the max |
| `damagePerStr` | `0.12` | 0.0 … 100.0 |  |
| `attackSpeedPerAgi` | `0.01` | 0.0 … 10.0 |  |
| `moveSpeedPerAgi` | `0.0015` | 0.0 … 1.0 |  |
| `armorPerVit` | `0.1` | 0.0 … 10.0 |  |
| `knockbackPerVit` | `0.004` | 0.0 … 1.0 |  |
| `critChancePerPer` | `0.004` | 0.0 … 1.0 |  |
| `maxCritChance` | `0.4` | 0.0 … 1.0 |  |
| `dodgePerAgi` | `0.002` | 0.0 … 1.0 |  |
| `maxDodgeChance` | `0.2` | 0.0 … 0.9 |  |
| `magicDamagePerInt` | `0.015` | 0.0 … 10.0 |  |
| `maxMagicDamageBonus` | `2.0` | 0.0 … 100.0 |  |
| `physicalAbilityDamagePerStr` | `0.012` | 0.0 … 10.0 |  |
| `luckBonusPerLuk` | `0.006` | 0.0 … 1.0 |  |
| `maxLuckBonus` | `0.5` | 0.0 … 10.0 |  |

## [resources] — Мана и выносливость

| Параметр | По умолчанию | Диапазон | Описание |
|---|---|---|---|
| `baseMana` | `50.0` | 0.0 … 100000.0 |  |
| `manaPerInt` | `3.0` | 0.0 … 1000.0 |  |
| `manaRegen` | `1.5` | 0.0 … 1000.0 | Mana per second |
| `baseStamina` | `100.0` | 0.0 … 100000.0 |  |
| `staminaPerVit` | `2.0` | 0.0 … 1000.0 |  |
| `staminaRegen` | `6.0` | 0.0 … 1000.0 | Stamina per second |
| `baseAbilitySlots` | `4` | 1 … 6 |  |
| `maxAbilitySlots` | `6` | 1 … 6 |  |

## [crystals] — Доход кристаллов

| Параметр | По умолчанию | Диапазон | Описание |
|---|---|---|---|
| `multiplier` | `1.0` | 0.0 … 100.0 |  |
| `killChance` | `1.0` | 0.0 … 1.0 | Chance that a normal hostile kill gives crystals |
| `normalMob` | `[1, 3]` | список | [min, max] crystals for a normal hostile mob |
| `eliteMob` | `[5, 15]` | список | [min, max] for an elite enemy (max health >= eliteHealth or tag animegacha:elites) |
| `miniBoss` | `[30, 80]` | список | [min, max] for a mini-boss (max health >= miniBossHealth or tag animegacha:mini_bosses) |
| `boss` | `[100, 300]` | список | [min, max] for a boss (forge:bosses / animegacha:bosses tag, Wither, Ender Dragon) |
| `eliteHealth` | `40.0` | 1.0 … 100000.0 |  |
| `miniBossHealth` | `150.0` | 1.0 … 100000.0 |  |
| `dailyKillCap` | `300` | 0 … 1000000 | Max crystals per player per in-game day from normal and elite kills (0 = no cap). Protects against AFK farms |
| `bossRewardCooldown` | `24000` | 0 … 10000000 | Ticks before the same boss type gives crystals again to the same player (stops wither/dragon farms) |
| `spawnerMobsGiveCrystals` | `false` | true/false | Whether mobs from spawners give crystals at all |
| `perBoss` | `320` | 0 … 100000 | Unused since 1.1.0 (see 'boss'); kept so old config files stay valid |
| `perNewStructure` | `30` | 0 … 100000 | First discovery of a structure type; repeated discoveries of known types give a quarter |
| `perNewDimension` | `200` | 0 … 100000 | First visit of each dimension (one time) |
| `perAdvancement` | `10` | 0 … 100000 |  |
| `perPlayerLevel` | `25` | 0 … 100000 |  |
| `perRankUp` | `300` | 0 … 100000 |  |
| `structureCheckInterval` | `100` | 20 … 2400 | Ticks between structure discovery checks per player |

## [companions] — Компаньоны

| Параметр | По умолчанию | Диапазон | Описание |
|---|---|---|---|
| `maxPartySize` | `4` | 1 … 12 |  |
| `maxActiveCompanions` | `3` | 0 … 8 | Hard limit of physically summoned companions per player (performance). Team capacity below applies too |
| `maxCharacterLevel` | `100` | 1 … 1000 |  |
| `recoveryTicks` | `6000` | 0 … 1000000 | Time a defeated companion needs to recover |
| `aiAbilityInterval` | `30` | 5 … 1200 | Minimum ticks between companion ability attempts |
| `maxClonesPerOwner` | `2` | 0 … 8 |  |
| `teleportDistance` | `16.0` | 6.0 … 128.0 |  |
| `damageMultiplier` | `1.0` | 0.0 … 100.0 |  |
| `healthMultiplier` | `1.0` | 0.01 … 100.0 |  |

## [progression] — Ранги, стадии, вместимость отряда (1.1.0)

| Параметр | По умолчанию | Диапазон | Описание |
|---|---|---|---|
| `rankLockMode` | `LOCK` | LOCK, SEAL, OFF | LOCK: characters above the owner's rank stay in the collection but cannot be summoned. SEAL: they can be summoned but fight with the stats of the highest rarity the rank allows and without forms/ultimate. OFF: no rank requirements. |
| `rankForRarity` | `["E", "D", "C", "B", "A"]` | список | Owner rank needed to use characters of rarity 2..6 |
| `transformationRank` | `S` |  | Owner rank needed for transformations (advanced forms) |
| `supremeAbilityRank` | `SS` |  | Owner rank needed for the ultimate abilities of 6-star characters (highest abilities) |
| `finalFormRank` | `SSS` |  | Owner rank needed for forms marked as final ("final": true) |
| `teamCostEnabled` | `true` | true/false | Team capacity: each summoned character costs points by rarity, capacity grows with rank |
| `teamCost` | `[1, 2, 3, 4, 6]` | список | Team cost of rarity 2..6 |
| `teamCapacity` | `[3, 4, 5, 8, 10, 12, 14, 16]` | список | Team capacity for ranks E, D, C, B, A, S, SS, SSS |
| `stagesEnabled` | `true` | true/false | Character stages: level caps 20/40/60/80/100; breaking a cap needs Ascension Stones, owner rank and a trial |
| `stageRank` | `["D", "C", "B", "A"]` | список | Owner rank needed to enter stage 2..5 (levels 21-40, 41-60, 61-80, 81-100) |
| `stageTrialKills` | `[10, 25, 45, 70]` | список | Trial: enemies the character must defeat while at its level cap, for stage 2..5 |
| `stageStones` | `[1, 2, 3, 4, 6]` | список | Ascension Stones per stage step for rarity 2..6 (multiplied by the stage number 1..4) |
| `rarityStatScale` | `[1.0, 1.0, 1.0, 1.0, 1.0]` | список | Extra multiplier on companion health and damage for rarity 2..6 (tuning; 1.0 = the values from the character files) |
| `rarityExpFactor` | `[0.6, 0.8, 1.0, 1.25, 1.5]` | список | Character exp needed per level for rarity 2..6 (low rarities level up cheaper) |
| `abilityLevelUnlocks` | `true` | true/false | Abilities unlock with character level (10: 1st active, 20: passive, 40: 2nd active, 60: ultimate, 80: form, ...) |

## [bond] — Связь

| Параметр | По умолчанию | Диапазон | Описание |
|---|---|---|---|
| `enabled` | `true` | true/false |  |
| `multiplier` | `1.0` | 0.0 … 100.0 |  |
| `talkCooldownTicks` | `2400` | 0 … 1000000 |  |
| `giftsPerDay` | `3` | 0 … 100 |  |

## [abilities] — Способности

| Параметр | По умолчанию | Диапазон | Описание |
|---|---|---|---|
| `damageMultiplier` | `1.0` | 0.0 … 100.0 |  |
| `cooldownMultiplier` | `1.0` | 0.05 … 100.0 |  |
| `genjutsuMaxPlayerTicks` | `40` | 0 … 200 | Maximum genjutsu duration on players (only light slowness/nausea, never a full lock) |
| `skillResetCrystalCost` | `480` | 0 … 1000000 | Crystal cost of a skill tree reset when no Reset Scroll is in inventory |

## [companion_work] — Работы компаньонов (1.3.0)

Работы, которые компаньон выполняет по просьбе в чате (см. [AI_CHAT.md](AI_CHAT.md)).

| Параметр | По умолчанию | Описание |
|---|---|---|
| `enabled` | `true` | Работы по просьбе в чате (шахта, урожай, еда, дерево) |
| `breakBlocks` | `true` | Разрешить ломать блоки: открытую руду, спелые культуры, стволы природных деревьев. Каждый блок проходит `BlockEvent.BreakEvent` от фейкового игрока, моды приватов могут запретить |
| `hunting` | `true` | Разрешить охоту ради еды (взрослые обычные животные, минимум два остаются) |
| `radius` | `16` (4–48) | Радиус поиска вокруг компаньона; по высоте — половина |
| `maxActionsPerJob` | `32` (1–512) | Блоков, животных или предметов за одну работу |
| `maxSecondsPerJob` | `300` (10–3600) | Предельная длительность работы |

## Конфиг ИИ-мозга (1.3.0)

Файл `config/animegacha-ai.toml` (тип COMMON): лежит в папке игры или сервера, **не передаётся клиентам**, поэтому ключ API остаётся на сервере. Применяется после перезапуска или командой `/animegacha brain_reload`. Все параметры описаны в [AI_CHAT.md](AI_CHAT.md#настройки).

Минимальная настройка — одна строка: `anthropicApiKey = "sk-ant-..."` в `[anthropic]` или `openaiUrl = "http://localhost:11434/v1/chat/completions"` в `[openai_compatible]`. Без неё работает офлайн-мозг.

Язык ответов: `replyLanguage` в `[brain]` — `auto` (по умолчанию, язык сообщения игрока), `client`, `ru_ru` или `en_us`.

## Клиентский конфиг

Файл `config/animegacha-client.toml`, у каждого игрока свой; на сервер не влияет.

| Параметр | По умолчанию | Описание |
|---|---|---|
| `hud.enabled` | `true` | Показывать HUD способностей |
| `hud.anchor` | `BOTTOM_LEFT` | Угол экрана: `TOP_LEFT`, `TOP_RIGHT`, `BOTTOM_LEFT`, `BOTTOM_RIGHT` |
| `hud.offsetX` / `hud.offsetY` | `6` / `6` | Отступ от угла |
| `hud.scale` | `1.0` | Масштаб HUD (0.25–4) |
| `hud.opacity` | `0.85` | Прозрачность |
| `hud.showResourceBars` | `true` | Полосы маны и выносливости |
| `visuals.skipSummonAnimation` | `false` | Сразу показывать итог призыва |
| `visuals.particles` | `1.0` | Множитель клиентских частиц мода (0–2) |
| `visuals.headYawLimit` | `70` | Предел поворота головы компаньона по горизонтали относительно тела, градусы (0–90) |
| `visuals.headPitchLimit` | `40` | Предел наклона головы вверх/вниз, градусы (0–60) |
| `visuals.headTurnRate` | `0.35` | Скорость сглаживания поворота головы (0.02–5; меньше — плавнее) |

## Рекомендации для больших сборок

- **Другой RPG-мод уже меняет здоровье или урон**: отключите соответствующие `enable*Bonus` в `[attributes]` либо всю прогрессию (`playerStatsEnabled = false`).
- **Сборка с Create**: оставьте `blockDestruction = false` (по умолчанию).
- **Слабый сервер**: уменьшите `particleMultiplier`, `maxActiveCompanions` и `maxClonesPerOwner`, увеличьте `aiAbilityInterval` и `structureCheckInterval`.
- **Хардкор-сборка с сильными мобами**: поднимите `[companions] healthMultiplier` / `damageMultiplier` и добавьте сильных мобов в `entityExpOverrides`.
