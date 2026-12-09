"""Player classes and skill trees. Node types: active, passive, stat, upgrade, specialization, ultimate."""
import os
from common import write, lang, ability, DATA, NS

T = lambda t: 'animegacha:' + t

TYPE_LANG = {
    'active': ('Active skill', 'Активный навык'), 'passive': ('Passive', 'Пассивный'), 'stat': ('Stat bonus', 'Бонус характеристик'),
    'upgrade': ('Skill upgrade', 'Улучшение навыка'), 'specialization': ('Specialization', 'Специализация'), 'ultimate': ('Ultimate', 'Ультимейт'),
}


def node(nid, typ, x, y, en, ru, cost=1, requires=(), level=10, rank='E', ability=None, bonuses=None, upgrade_target=None, upgrade=None, stats=None, icon=''):
    n = dict(id=nid, type=typ, x=x, y=y, cost=cost, requires=list(requires), level=level, rank=rank)
    if ability: n['ability'] = ability
    if bonuses: n['bonuses'] = bonuses
    if upgrade_target: n['upgrade_target'] = upgrade_target
    if upgrade: n['upgrade'] = upgrade
    if stats: n['stats'] = stats
    if icon: n['icon'] = icon
    return n, en, ru


def klass(cid, color, icon, bonuses, nodes, en, ru, en_desc, ru_desc):
    out = []
    for n, ne, nr in nodes:
        out.append(n)
        lang(f'skill.{NS}.{cid}.{n["id"]}', ne, nr)
    write(os.path.join(DATA, 'gacha_classes', cid + '.json'), dict(available=True, color=color, icon=icon, class_bonuses=bonuses, nodes=out))
    lang(f'class.{NS}.{cid}', en, ru)
    lang(f'class.{NS}.{cid}.desc', en_desc, ru_desc)


def gen():
    for k, (e, r) in TYPE_LANG.items():
        lang(f'{NS}.skill.type.{k}', e, r)

    # ------------------------------------------------------------- abilities used by class trees
    ability('blade_rush', dict(type=T('dash_strike'), stamina=16, cooldown=120, damage=7, range=7, particle='minecraft:sweep_attack', color=0xC0C8E0, icon='BR', params=dict(knockback=0.4)),
            'Blade Rush', 'Клинковый рывок', 'Dash forward and slash the first enemy.', 'Рывок вперёд с ударом по первому врагу.')
    ability('whirlwind_slash', dict(type=T('spin'), stamina=24, cooldown=180, damage=6, radius=3.5, count=2, particle='minecraft:sweep_attack', color=0xC0C8E0, icon='Ww'),
            'Whirlwind Slash', 'Вихрь клинка', 'Spin and hit all enemies around you.', 'Вращение с ударом по всем врагам рядом.')
    ability('sword_wave', dict(type=T('projectile'), stamina=20, cooldown=160, damage=7, range=18, speed=1.6, radius=1.2, particle='minecraft:sweep_attack', color=0xE0E8FF, icon='Sw', params=dict(pierce=1)),
            'Sword Wave', 'Волна меча', 'Release a cutting wave of energy.', 'Выпускает режущую волну энергии.')
    ability('thousand_cuts', dict(type=T('melee_burst'), stamina=45, cooldown=1600, damage=5, range=4, count=8, ultimate=True, animation='ultimate', particle='minecraft:sweep_attack', color=0xFFE080, icon='TC', params=dict(interval=3)),
            'Thousand Cuts', 'Тысяча порезов', 'Ultimate: a storm of rapid slashes.', 'Ультимейт: буря стремительных ударов.')

    ability('shadow_step', dict(type=T('blink'), mana=10, stamina=6, cooldown=100, range=9, particle='minecraft:smoke', color=0x6040A0, icon='SS'),
            'Shadow Step', 'Шаг тени', 'Short safe teleport.', 'Короткий безопасный телепорт.')
    ability('venom_strike', dict(type=T('apply_effect'), stamina=14, cooldown=140, damage=5, range=4, duration=100, particle='minecraft:item_slime', color=0x60C040, icon='Vs',
                                 params=dict(effects=[dict(effect='minecraft:poison', amplifier=1)])),
            'Venom Strike', 'Ядовитый удар', 'Strike the target and poison it.', 'Удар, отравляющий цель.')
    ability('smoke_bomb', dict(type=T('area_burst'), mana=12, cooldown=300, damage=2, range=8, radius=4, duration=80, particle='minecraft:large_smoke', color=0x808080, icon='Sm',
                               params=dict(self_centered=1, effects=[dict(effect='minecraft:blindness'), dict(effect='minecraft:slowness')])),
            'Smoke Bomb', 'Дымовая бомба', 'Blinds and slows enemies around you.', 'Ослепляет и замедляет врагов вокруг.')
    ability('death_mark', dict(type=T('apply_effect'), mana=30, stamina=20, cooldown=1600, damage=22, range=12, duration=120, ultimate=True, animation='ultimate',
                               particle='minecraft:soul', color=0x8030C0, icon='DM', params=dict(effects=[dict(effect='minecraft:wither', amplifier=1), dict(effect='minecraft:glowing')])),
            'Death Mark', 'Метка смерти', 'Ultimate: heavy strike that marks and withers the target.', 'Ультимейт: мощный удар, помечающий и иссушающий цель.')

    ability('arcane_bolt', dict(type=T('projectile'), category='magic', mana=12, cooldown=40, damage=5, range=24, speed=1.8, radius=0, particle='minecraft:enchant', color=0x9B6BFF, icon='AB'),
            'Arcane Bolt', 'Тайный снаряд', 'A fast bolt of magic.', 'Быстрый магический снаряд.')
    ability('fire_nova', dict(type=T('area_burst'), category='magic', mana=26, cooldown=200, damage=7, range=14, radius=3.5, particle='minecraft:flame', color=0xFF7030, icon='FN', params=dict(ignite=3)),
            'Fire Nova', 'Огненная нова', 'An explosion of fire at the aimed point (never breaks blocks).', 'Взрыв пламени в точке прицела (блоки не ломает).')
    ability('frost_field', dict(type=T('area_burst'), category='magic', mana=22, cooldown=260, damage=3, range=12, radius=4, count=3, duration=60, particle='minecraft:snowflake', color=0x90D8FF, icon='FF',
                                params=dict(interval=12, effects=[dict(effect='minecraft:slowness', amplifier=1)])),
            'Frost Field', 'Ледяное поле', 'Freezing ground that slows and damages enemies.', 'Морозная земля замедляет и ранит врагов.')
    ability('mana_shield', dict(type=T('shield'), category='magic', mana=30, cooldown=500, duration=160, amplifier=1, particle='minecraft:enchant', color=0x80A0FF, icon='MS'),
            'Mana Shield', 'Щит маны', 'Absorption barrier made of mana.', 'Барьер поглощения из маны.')
    ability('meteor', dict(type=T('area_burst'), category='magic', mana=70, cooldown=2000, damage=20, range=20, radius=5, ultimate=True, animation='ultimate', particle='minecraft:lava', color=0xFF5020,
                           icon='Me', params=dict(delay=20, explosion_visual=1, ignite=4)),
            'Meteor', 'Метеор', 'Ultimate: calls down a meteor (visual explosion, no block damage unless the server allows it).', 'Ультимейт: обрушивает метеор (визуальный взрыв, блоки не ломает, если сервер не разрешил).')

    ability('summon_spirit', dict(type=T('summon'), category='magic', mana=40, cooldown=900, duration=600, count=1, particle='minecraft:end_rod', color=0x9B6BFF, icon='Sp',
                                  params=dict(character='animegacha:astral_spirit')),
            'Summon Astral Spirit', 'Призыв астрального духа', 'Summons a temporary astral spirit that fights for you.', 'Призывает временного астрального духа, сражающегося за тебя.')
    ability('spirit_link', dict(type=T('heal'), category='support', mana=25, cooldown=300, damage=0, radius=8, affects_allies=True, particle='minecraft:heart', color=0xF080C0, icon='SL', params=dict(heal=6)),
            'Spirit Link', 'Духовная связь', 'Heals you and nearby companions.', 'Лечит тебя и компаньонов рядом.')
    ability('rally_cry', dict(type=T('rally'), category='support', mana=20, cooldown=600, duration=300, radius=10, affects_allies=True, particle='minecraft:note', color=0xF2C94C, icon='RC',
                              params=dict(effects=[dict(effect='minecraft:strength'), dict(effect='minecraft:speed')])),
            'Rally Cry', 'Боевой клич', 'Empowers you and allies around you.', 'Усиливает тебя и союзников рядом.')
    ability('spirit_legion', dict(type=T('summon'), category='magic', mana=80, cooldown=2400, duration=600, count=3, ultimate=True, animation='ultimate', particle='minecraft:end_rod', color=0xC080FF,
                                  icon='SL', params=dict(character='animegacha:astral_spirit')),
            'Spirit Legion', 'Легион духов', 'Ultimate: summons several spirits (limited by server config).', 'Ультимейт: призывает нескольких духов (ограничено настройками сервера).')

    ability('provoke', dict(type=T('taunt'), stamina=14, cooldown=240, radius=8, duration=80, particle='minecraft:angry_villager', color=0xE0A040, icon='Pv'),
            'Provoke', 'Провокация', 'Forces nearby mobs to target you and raises your guard.', 'Заставляет мобов рядом атаковать тебя и поднимает защиту.')
    ability('guardian_wall', dict(type=T('shield'), stamina=24, cooldown=500, duration=200, amplifier=2, radius=8, affects_allies=True, particle='minecraft:wax_on', color=0xE0C060, icon='GW',
                                  params=dict(stance='guard')),
            'Guardian Wall', 'Стена стража', 'Shields you and nearby allies.', 'Защищает тебя и союзников рядом.')
    ability('shield_bash', dict(type=T('melee_burst'), stamina=14, cooldown=120, damage=6, range=3, count=1, duration=40, particle='minecraft:crit', color=0xE0C060, icon='SB',
                                params=dict(knockback=1.2)),
            'Shield Bash', 'Удар щитом', 'A heavy bash that knocks enemies back.', 'Тяжёлый удар, отбрасывающий врагов.')
    ability('fortress', dict(type=T('shield'), stamina=50, cooldown=2000, duration=300, amplifier=4, radius=10, affects_allies=True, ultimate=True, animation='ultimate',
                             particle='minecraft:totem_of_undying', color=0xFFE080, icon='Fo', params=dict(stance='guard')),
            'Fortress', 'Крепость', 'Ultimate: a huge barrier for the whole party.', 'Ультимейт: огромный барьер для всей группы.')

    ability('bloodlust', dict(type=T('self_buff'), stamina=16, cooldown=500, duration=200, particle='minecraft:damage_indicator', color=0xC02020, icon='BL',
                              params=dict(stance='rage', effects=[dict(effect='minecraft:strength')])),
            'Bloodlust', 'Жажда крови', 'Enter a rage (+25% damage).', 'Впадает в ярость (+25% урона).')
    ability('cleave', dict(type=T('spin'), stamina=22, cooldown=160, damage=7, radius=3.5, count=1, particle='minecraft:sweep_attack', color=0xC02020, icon='Cv', params=dict(knockback=0.8)),
            'Cleave', 'Рассечение', 'A wide swing hitting everyone around.', 'Широкий замах по всем вокруг.')
    ability('savage_leap', dict(type=T('dash_strike'), stamina=18, cooldown=160, damage=8, range=8, particle='minecraft:crit', color=0xC02020, icon='SL', params=dict(jump=0.45, knockback=0.6)),
            'Savage Leap', 'Свирепый прыжок', 'Leap onto an enemy.', 'Прыжок на врага.')
    ability('frenzy', dict(type=T('self_buff'), stamina=40, cooldown=2000, duration=300, ultimate=True, animation='ultimate', particle='minecraft:angry_villager', color=0xFF3030, icon='Fr',
                           params=dict(stance='rage', heal=8, effects=[dict(effect='minecraft:strength', amplifier=1), dict(effect='minecraft:speed'), dict(effect='minecraft:haste', amplifier=1)])),
            'Frenzy', 'Неистовство', 'Ultimate: heal and enter a powerful frenzy.', 'Ультимейт: исцеление и мощное неистовство.')

    # ------------------------------------------------------------- classes
    klass('swordsman', 0xC0C8E0, 'Sw', dict(physical_damage=0.05), [
        node('blade_rush', 'active', 0, 0, 'Blade Rush', 'Клинковый рывок', ability='animegacha:blade_rush'),
        node('sharp_edge', 'stat', 1, 0, 'Sharp Edge', 'Острая кромка', bonuses=dict(attack_damage=1.0), requires=['blade_rush']),
        node('whirlwind', 'active', 0, 1, 'Whirlwind Slash', 'Вихрь клинка', ability='animegacha:whirlwind_slash', requires=['blade_rush'], level=15),
        node('rush_mastery', 'upgrade', 1, 1, 'Rush Mastery', 'Мастерство рывка', upgrade_target='animegacha:blade_rush', upgrade=dict(damage=1.3, cooldown=0.85), requires=['sharp_edge'], level=15),
        node('swift_blade', 'passive', 2, 1, 'Swift Blade', 'Быстрый клинок', bonuses=dict(attack_speed=0.08, crit_chance=0.03), requires=['sharp_edge'], level=18),
        node('sword_wave', 'active', 0, 2, 'Sword Wave', 'Волна меча', ability='animegacha:sword_wave', requires=['whirlwind'], level=25, rank='D'),
        node('duelist', 'specialization', 1, 2, 'Duelist', 'Дуэлянт', cost=2, bonuses=dict(crit_damage=0.25, dodge=0.03), requires=['rush_mastery'], level=30, rank='C', stats=dict(AGI=15)),
        node('juggernaut', 'specialization', 2, 2, 'Juggernaut', 'Джаггернаут', cost=2, bonuses=dict(max_health=4, armor=2), requires=['swift_blade'], level=30, rank='C', stats=dict(VIT=15)),
        node('wave_mastery', 'upgrade', 0, 3, 'Wave Mastery', 'Мастерство волны', upgrade_target='animegacha:sword_wave', upgrade=dict(damage=1.35, cost=0.8), requires=['sword_wave'], level=40, rank='B'),
        node('blade_saint', 'stat', 1, 3, 'Blade Saint', 'Святой клинка', bonuses=dict(physical_damage=0.1), requires=['duelist'], level=45, rank='B'),
        node('thousand_cuts', 'ultimate', 1, 4, 'Thousand Cuts', 'Тысяча порезов', cost=3, ability='animegacha:thousand_cuts', requires=['blade_saint'], level=50, rank='A'),
    ], 'Swordsman', 'Мечник', 'Balanced melee fighter: dashes, sweeping slashes and sword waves.', 'Сбалансированный боец ближнего боя: рывки, круговые удары и волны меча.')

    klass('assassin', 0x8050C0, 'As', dict(crit_chance=0.03), [
        node('shadow_step', 'active', 0, 0, 'Shadow Step', 'Шаг тени', ability='animegacha:shadow_step'),
        node('keen_eye', 'stat', 1, 0, 'Keen Eye', 'Острый глаз', bonuses=dict(crit_chance=0.04), requires=['shadow_step']),
        node('venom_strike', 'active', 0, 1, 'Venom Strike', 'Ядовитый удар', ability='animegacha:venom_strike', requires=['shadow_step'], level=15),
        node('light_feet', 'passive', 1, 1, 'Light Feet', 'Лёгкая поступь', bonuses=dict(move_speed=0.05, dodge=0.04), requires=['keen_eye'], level=15),
        node('step_mastery', 'upgrade', 2, 1, 'Step Mastery', 'Мастерство шага', upgrade_target='animegacha:shadow_step', upgrade=dict(cooldown=0.7, cost=0.8), requires=['keen_eye'], level=18),
        node('smoke_bomb', 'active', 0, 2, 'Smoke Bomb', 'Дымовая бомба', ability='animegacha:smoke_bomb', requires=['venom_strike'], level=25, rank='D'),
        node('executioner', 'specialization', 1, 2, 'Executioner', 'Палач', cost=2, bonuses=dict(crit_damage=0.35, low_health_damage=0.15), requires=['light_feet'], level=30, rank='C', stats=dict(PER=15)),
        node('phantom', 'specialization', 2, 2, 'Phantom', 'Фантом', cost=2, bonuses=dict(dodge=0.08, move_speed=0.05), requires=['step_mastery'], level=30, rank='C', stats=dict(AGI=20)),
        node('toxin_mastery', 'upgrade', 0, 3, 'Toxin Mastery', 'Мастерство ядов', upgrade_target='animegacha:venom_strike', upgrade=dict(damage=1.4, duration=1.5), requires=['smoke_bomb'], level=40, rank='B'),
        node('assassinate', 'stat', 1, 3, 'Assassinate', 'Устранение', bonuses=dict(physical_damage=0.08, crit_chance=0.03), requires=['executioner'], level=45, rank='B'),
        node('death_mark', 'ultimate', 1, 4, 'Death Mark', 'Метка смерти', cost=3, ability='animegacha:death_mark', requires=['assassinate'], level=50, rank='A'),
    ], 'Assassin', 'Ассасин', 'Mobile critical-hit specialist with teleports, poison and smoke.', 'Мобильный мастер критических ударов: телепорты, яды и дым.')

    klass('mage', 0x9B6BFF, 'Mg', dict(magic_damage=0.05, mana_max=0.2), [
        node('arcane_bolt', 'active', 0, 0, 'Arcane Bolt', 'Тайный снаряд', ability='animegacha:arcane_bolt'),
        node('mana_well', 'stat', 1, 0, 'Mana Well', 'Источник маны', bonuses=dict(mana_max=0.3, mana_regen=0.5), requires=['arcane_bolt']),
        node('fire_nova', 'active', 0, 1, 'Fire Nova', 'Огненная нова', ability='animegacha:fire_nova', requires=['arcane_bolt'], level=15),
        node('focus', 'passive', 1, 1, 'Focus', 'Концентрация', bonuses=dict(magic_damage=0.08, cooldown_reduction=0.05), requires=['mana_well'], level=15),
        node('mana_shield', 'active', 2, 1, 'Mana Shield', 'Щит маны', ability='animegacha:mana_shield', requires=['mana_well'], level=18),
        node('frost_field', 'active', 0, 2, 'Frost Field', 'Ледяное поле', ability='animegacha:frost_field', requires=['fire_nova'], level=25, rank='D'),
        node('pyromancer', 'specialization', 1, 2, 'Pyromancer', 'Пиромант', cost=2, bonuses=dict(magic_damage=0.15), requires=['focus'], level=30, rank='C', stats=dict(INT=20)),
        node('archmage', 'specialization', 2, 2, 'Archmage', 'Архимаг', cost=2, bonuses=dict(mana_max=0.5, mana_regen=1.0, cooldown_reduction=0.05), requires=['mana_shield'], level=30, rank='C', stats=dict(INT=15)),
        node('nova_mastery', 'upgrade', 0, 3, 'Nova Mastery', 'Мастерство новы', upgrade_target='animegacha:fire_nova', upgrade=dict(damage=1.35, cost=0.85), requires=['frost_field'], level=40, rank='B'),
        node('arcane_mastery', 'upgrade', 1, 3, 'Arcane Mastery', 'Мастерство тайного', upgrade_target='animegacha:arcane_bolt', upgrade=dict(damage=1.5), requires=['pyromancer'], level=45, rank='B'),
        node('meteor', 'ultimate', 1, 4, 'Meteor', 'Метеор', cost=3, ability='animegacha:meteor', requires=['arcane_mastery'], level=50, rank='A'),
    ], 'Mage', 'Маг', 'Ranged caster with projectiles, area spells and a mana shield.', 'Дальнобойный заклинатель: снаряды, заклинания по области и щит маны.')

    klass('summoner', 0xC080FF, 'Su', dict(companion_damage=0.05), [
        node('summon_spirit', 'active', 0, 0, 'Summon Astral Spirit', 'Призыв астрального духа', ability='animegacha:summon_spirit'),
        node('bond_power', 'stat', 1, 0, 'Bond Power', 'Сила связи', bonuses=dict(companion_damage=0.08), requires=['summon_spirit']),
        node('spirit_link', 'active', 0, 1, 'Spirit Link', 'Духовная связь', ability='animegacha:spirit_link', requires=['summon_spirit'], level=15),
        node('kinship', 'passive', 1, 1, 'Kinship', 'Родство', bonuses=dict(companion_defense=0.08), requires=['bond_power'], level=15),
        node('rally_cry', 'active', 2, 1, 'Rally Cry', 'Боевой клич', ability='animegacha:rally_cry', requires=['bond_power'], level=18),
        node('link_mastery', 'upgrade', 0, 2, 'Link Mastery', 'Мастерство связи', upgrade_target='animegacha:spirit_link', upgrade=dict(cooldown=0.75), requires=['spirit_link'], level=25, rank='D'),
        node('commander', 'specialization', 1, 2, 'Commander', 'Командир', cost=2, bonuses=dict(companion_damage=0.15), requires=['kinship'], level=30, rank='C', stats=dict(PER=15)),
        node('soulkeeper', 'specialization', 2, 2, 'Soulkeeper', 'Хранитель душ', cost=2, bonuses=dict(companion_defense=0.15, regen=0.3), requires=['rally_cry'], level=30, rank='C', stats=dict(VIT=15)),
        node('spirit_mastery', 'upgrade', 0, 3, 'Spirit Mastery', 'Мастерство духов', upgrade_target='animegacha:summon_spirit', upgrade=dict(duration=1.5, cooldown=0.8), requires=['link_mastery'], level=40, rank='B'),
        node('grand_bond', 'stat', 1, 3, 'Grand Bond', 'Великая связь', bonuses=dict(companion_damage=0.1, companion_defense=0.1), requires=['commander'], level=45, rank='B'),
        node('spirit_legion', 'ultimate', 1, 4, 'Spirit Legion', 'Легион духов', cost=3, ability='animegacha:spirit_legion', requires=['grand_bond'], level=50, rank='A'),
    ], 'Summoner', 'Призыватель', 'Fights alongside companions: stronger party, spirits, heals and buffs.', 'Сражается вместе с компаньонами: сильнее группа, духи, лечение и усиления.')

    klass('guardian', 0xE0C060, 'Gd', dict(armor=1, damage_reduction=0.03), [
        node('provoke', 'active', 0, 0, 'Provoke', 'Провокация', ability='animegacha:provoke'),
        node('thick_skin', 'stat', 1, 0, 'Thick Skin', 'Толстая кожа', bonuses=dict(max_health=2, armor=1), requires=['provoke']),
        node('shield_bash', 'active', 0, 1, 'Shield Bash', 'Удар щитом', ability='animegacha:shield_bash', requires=['provoke'], level=15),
        node('steadfast', 'passive', 1, 1, 'Steadfast', 'Непоколебимость', bonuses=dict(knockback_resistance=0.2, damage_reduction=0.04), requires=['thick_skin'], level=15),
        node('guardian_wall', 'active', 2, 1, 'Guardian Wall', 'Стена стража', ability='animegacha:guardian_wall', requires=['thick_skin'], level=18),
        node('bash_mastery', 'upgrade', 0, 2, 'Bash Mastery', 'Мастерство удара', upgrade_target='animegacha:shield_bash', upgrade=dict(damage=1.4, cooldown=0.8), requires=['shield_bash'], level=25, rank='D'),
        node('bulwark', 'specialization', 1, 2, 'Bulwark', 'Бастион', cost=2, bonuses=dict(max_health=6, armor=3), requires=['steadfast'], level=30, rank='C', stats=dict(VIT=20)),
        node('protector', 'specialization', 2, 2, 'Protector', 'Защитник', cost=2, bonuses=dict(companion_defense=0.15, regen=0.4), requires=['guardian_wall'], level=30, rank='C'),
        node('wall_mastery', 'upgrade', 0, 3, 'Wall Mastery', 'Мастерство стены', upgrade_target='animegacha:guardian_wall', upgrade=dict(duration=1.5), requires=['bash_mastery'], level=40, rank='B'),
        node('unbreakable', 'stat', 1, 3, 'Unbreakable', 'Несокрушимый', bonuses=dict(damage_reduction=0.06, max_health=4), requires=['bulwark'], level=45, rank='B'),
        node('fortress', 'ultimate', 1, 4, 'Fortress', 'Крепость', cost=3, ability='animegacha:fortress', requires=['unbreakable'], level=50, rank='A'),
    ], 'Guardian', 'Страж', 'Tank who protects the party with taunts and shields.', 'Танк, защищающий группу провокациями и щитами.')

    klass('berserker', 0xC02020, 'Bs', dict(physical_damage=0.04, low_health_damage=0.05), [
        node('bloodlust', 'active', 0, 0, 'Bloodlust', 'Жажда крови', ability='animegacha:bloodlust'),
        node('brute', 'stat', 1, 0, 'Brute', 'Громила', bonuses=dict(attack_damage=1.0, max_health=2), requires=['bloodlust']),
        node('cleave', 'active', 0, 1, 'Cleave', 'Рассечение', ability='animegacha:cleave', requires=['bloodlust'], level=15),
        node('blood_drinker', 'passive', 1, 1, 'Blood Drinker', 'Пьющий кровь', bonuses=dict(lifesteal=0.05), requires=['brute'], level=15),
        node('savage_leap', 'active', 2, 1, 'Savage Leap', 'Свирепый прыжок', ability='animegacha:savage_leap', requires=['brute'], level=18),
        node('cleave_mastery', 'upgrade', 0, 2, 'Cleave Mastery', 'Мастерство рассечения', upgrade_target='animegacha:cleave', upgrade=dict(damage=1.35), requires=['cleave'], level=25, rank='D'),
        node('reckless', 'specialization', 1, 2, 'Reckless', 'Безрассудство', cost=2, bonuses=dict(low_health_damage=0.25, physical_damage=0.08), requires=['blood_drinker'], level=30, rank='C', stats=dict(STR=20)),
        node('undying', 'specialization', 2, 2, 'Undying', 'Неумирающий', cost=2, bonuses=dict(lifesteal=0.05, regen=0.4), requires=['savage_leap'], level=30, rank='C', stats=dict(VIT=15)),
        node('rage_mastery', 'upgrade', 0, 3, 'Rage Mastery', 'Мастерство ярости', upgrade_target='animegacha:bloodlust', upgrade=dict(duration=1.5, cooldown=0.8), requires=['cleave_mastery'], level=40, rank='B'),
        node('warlust', 'stat', 1, 3, 'Warlust', 'Жажда битвы', bonuses=dict(physical_damage=0.1, attack_speed=0.05), requires=['reckless'], level=45, rank='B'),
        node('frenzy', 'ultimate', 1, 4, 'Frenzy', 'Неистовство', cost=3, ability='animegacha:frenzy', requires=['warlust'], level=50, rank='A'),
    ], 'Berserker', 'Берсерк', 'Aggressive fighter who grows stronger when wounded.', 'Агрессивный боец, который становится сильнее раненым.')
    lang(f'class.{NS}.warrior', 'Warrior', 'Воин')
    lang(f'class.{NS}.warrior.desc', 'Frontline fighter.', 'Боец передовой.')
    # companion-only roles (1.1.0)
    lang(f'class.{NS}.healer', 'Healer', 'Лекарь')
    lang(f'class.{NS}.healer.desc', 'Keeps the team alive; deals little damage.', 'Поддерживает команду в живых; урона наносит мало.')
    lang(f'class.{NS}.support', 'Support', 'Поддержка')
    lang(f'class.{NS}.support.desc', 'Buffs allies and controls enemies.', 'Усиливает союзников и контролирует врагов.')
    lang(f'class.{NS}.marksman', 'Marksman', 'Стрелок')
    lang(f'class.{NS}.marksman.desc', 'Fights from range.', 'Сражается на расстоянии.')
