# Конфигурация

## Серверный конфиг

Файл `world/serverconfig/animegacha-server.toml` (у каждого мира свой). На выделенном сервере его можно один раз положить в `defaultconfigs/`, чтобы новые миры получали те же значения. Forge отслеживает изменения файла и перечитывает его во время игры; мод читает значения при каждом использовании, поэтому большинство параметров действует сразу. Надёжнее всего перезапустить мир.

Описания взяты из комментариев в коде; часть параметров без комментария понятна по имени.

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

## [gacha] — Гача

| Параметр | По умолчанию | Диапазон | Описание |
|---|---|---|---|
| `singlePullCost` | `160` | 0 … 1000000 |  |
| `tenPullCost` | `1600` | 0 … 10000000 |  |
| `rate2Star` | `40.0` | 0.0 … 100.0 |  |
| `rate3Star` | `35.0` | 0.0 … 100.0 |  |
| `rate4Star` | `19.0` | 0.0 … 100.0 |  |
| `rate5Star` | `5.0` | 0.0 … 100.0 |  |
| `rate6Star` | `1.0` | 0.0 … 100.0 |  |
| `pity4Star` | `10` | 1 … 10000 | Guarantee at least 4 stars on this pull number |
| `pity5Star` | `80` | 1 … 10000 |  |
| `pity6Star` | `160` | 1 … 10000 |  |
| `sealsPerPull` | `1` | 0 … 1000 | Astral Seals earned per pull; seals buy a chosen target character without randomness |
| `targetSealCost` | `[20, 35, 60, 110, 180]` | список | Seal cost for rarity 2..6 |
| `duplicateShards` | `[5, 8, 10, 15, 20]` | список | Soul Shards for a duplicate of rarity 2..6 |
| `historySize` | `60` | 0 … 1000 |  |

## [crystals] — Доход кристаллов

| Параметр | По умолчанию | Диапазон | Описание |
|---|---|---|---|
| `multiplier` | `1.0` | 0.0 … 100.0 |  |
| `killChance` | `0.35` | 0.0 … 1.0 | Chance that a hostile kill gives crystals |
| `perBoss` | `320` | 0 … 100000 |  |
| `perNewStructure` | `40` | 0 … 100000 |  |
| `perNewDimension` | `320` | 0 … 100000 |  |
| `perAdvancement` | `15` | 0 … 100000 |  |
| `perPlayerLevel` | `40` | 0 … 100000 |  |
| `perRankUp` | `800` | 0 … 100000 |  |
| `structureCheckInterval` | `100` | 20 … 2400 | Ticks between structure discovery checks per player |

## [companions] — Компаньоны

| Параметр | По умолчанию | Диапазон | Описание |
|---|---|---|---|
| `maxPartySize` | `4` | 1 … 12 |  |
| `maxActiveCompanions` | `2` | 0 … 8 |  |
| `maxCharacterLevel` | `100` | 1 … 1000 |  |
| `recoveryTicks` | `6000` | 0 … 1000000 | Time a defeated companion needs to recover |
| `aiAbilityInterval` | `30` | 5 … 1200 | Minimum ticks between companion ability attempts |
| `maxClonesPerOwner` | `2` | 0 … 8 |  |
| `teleportDistance` | `16.0` | 6.0 … 128.0 |  |
| `damageMultiplier` | `1.0` | 0.0 … 100.0 |  |
| `healthMultiplier` | `1.0` | 0.01 … 100.0 |  |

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

## Рекомендации для больших сборок

- **Другой RPG-мод уже меняет здоровье или урон**: отключите соответствующие `enable*Bonus` в `[attributes]` либо всю прогрессию (`playerStatsEnabled = false`).
- **Сборка с Create**: оставьте `blockDestruction = false` (по умолчанию).
- **Слабый сервер**: уменьшите `particleMultiplier`, `maxActiveCompanions` и `maxClonesPerOwner`, увеличьте `aiAbilityInterval` и `structureCheckInterval`.
- **Хардкор-сборка с сильными мобами**: поднимите `[companions] healthMultiplier` / `damageMultiplier` и добавьте сильных мобов в `entityExpOverrides`.
