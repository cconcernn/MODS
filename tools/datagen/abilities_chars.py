"""Abilities of the v1 characters. Every ability is data selecting a reusable Java ability type."""
from common import ability

T = lambda t: 'animegacha:' + t


def gen():
    # ---------------------------------------------------------------- Denji
    ability('denji_chainsaw_flurry', dict(type=T('melee_burst'), category='physical', stamina=18, cooldown=100, damage=4.5, range=3.5,
            count=5, speed=1, particle='minecraft:crit', color=0xE8862E, icon='Fl', animation='ability', sound='minecraft:entity.player.attack.sweep',
            params=dict(interval=3, knockback=0.1)),
            'Chainsaw Flurry', 'Шквал бензопил', 'A rapid series of ripping chainsaw strikes in front of you.',
            'Быстрая серия рвущих ударов бензопилами перед собой.')
    ability('denji_chainsaw_spin', dict(type=T('spin'), category='physical', stamina=24, cooldown=160, damage=6, radius=3.5, count=3,
            particle='minecraft:sweep_attack', color=0xE8862E, icon='Sp', params=dict(interval=6, knockback=0.6)),
            'Chainsaw Spin', 'Вращение бензопил', 'Spins with the chainsaws out, cutting every enemy nearby.',
            'Раскручивается с выпущенными пилами, задевая всех врагов рядом.')
    ability('denji_chainsaw_dash', dict(type=T('dash_strike'), category='physical', stamina=16, cooldown=120, damage=8, range=7,
            particle='minecraft:crit', color=0xE8862E, icon='Da', params=dict(knockback=0.5)),
            'Chainsaw Dash', 'Рывок с пилой', 'Charges forward and tears through the first enemy in the way.',
            'Рывок вперёд, разрывающий первого врага на пути.')
    ability('denji_blood_regen', dict(type=T('self_buff'), category='support', mana=10, stamina=10, cooldown=400, duration=160,
            particle='minecraft:damage_indicator', color=0xB0202A, icon='Rg',
            params=dict(heal=6, effects=[dict(effect='minecraft:regeneration', amplifier=1, duration=160)])),
            'Blood Regeneration', 'Кровавая регенерация', 'Drinks in the blood of battle to close wounds over time.',
            'Впитывает кровь битвы и постепенно затягивает раны.')
    ability('denji_rampage', dict(type=T('transform'), category='physical', mana=30, stamina=40, cooldown=2400, duration=600, ultimate=True,
            particle='minecraft:lava', color=0xFF7A1A, icon='CM', animation='transform',
            params=dict(form='hybrid', stance='rage', effects=[dict(effect='minecraft:strength', amplifier=1), dict(effect='minecraft:speed', amplifier=0),
                                                                dict(effect='minecraft:resistance', amplifier=0)])),
            'Chainsaw Rampage', 'Ярость Человека-бензопилы', 'Pulls the starter cord and becomes the hybrid: stronger, faster and furious for a while.',
            'Дёргает за шнур и превращается в гибрида: на время сильнее, быстрее и яростнее.')
    ability('denji_blood_hunger', dict(type=T('passive'), passive=True, icon='Bh', color=0xB0202A, bonuses=dict(lifesteal=0.08, regen=0.4)),
            'Blood Hunger', 'Жажда крови', 'Passive: heals a little from every hit and slowly regenerates.',
            'Пассивно: немного лечится с каждого удара и медленно регенерирует.')
    ability('denji_power_combo', dict(type=T('combo'), category='physical', stamina=20, cooldown=1200, damage=10, range=8, radius=4, count=3,
            particle='minecraft:dripping_lava', color=0xD0302A, icon='Cb', ultimate=False,
            params=dict(partner='animegacha:power', bond=3, interval=8)),
            'Chainsaw & Blood', 'Пила и кровь', 'Combo with Power: saws and blood weapons crash down together. Needs Power nearby and bond 3.',
            'Комбо с Пауэр: пилы и кровавое оружие обрушиваются вместе. Нужна Пауэр рядом и связь 3.')

    # ---------------------------------------------------------------- Power
    ability('power_blood_hammer', dict(type=T('melee_burst'), category='physical', stamina=20, cooldown=120, damage=11, range=3.5, count=1,
            particle='minecraft:dripping_lava', color=0xC8202A, icon='Hm', params=dict(knockback=1.0)),
            'Blood Hammer', 'Кровавый молот', 'Forms a huge hammer from blood and smashes it down.',
            'Создаёт огромный молот из крови и обрушивает его.')
    ability('power_blood_spears', dict(type=T('projectile'), category='magic', mana=18, cooldown=100, damage=5, range=20, count=3, speed=1.6, radius=0,
            particle='minecraft:dripping_lava', color=0xC8202A, icon='Sr', params=dict(spread=10)),
            'Blood Spears', 'Кровавые копья', 'Throws a fan of hardened blood spears.',
            'Метает веер копий из затвердевшей крови.')
    ability('power_blood_burst', dict(type=T('area_burst'), category='magic', mana=26, cooldown=220, damage=7, range=10, radius=4, count=2,
            particle='minecraft:dripping_lava', color=0xC8202A, icon='Bu', params=dict(interval=10, launch=0.3)),
            'Blood Spikes', 'Кровавые шипы', 'Spikes of blood erupt from the ground in an area.',
            'Шипы крови вырываются из земли в выбранной области.')
    ability('power_blood_frenzy', dict(type=T('self_buff'), category='support', mana=14, cooldown=500, duration=240,
            particle='minecraft:damage_indicator', color=0xC8202A, icon='Fz', affects_allies=False,
            params=dict(effects=[dict(effect='minecraft:strength', amplifier=0), dict(effect='minecraft:haste', amplifier=1)])),
            'Blood Frenzy', 'Кровавое безумие', 'Boosts her own strength with blood manipulation.',
            'Усиливает себя управлением кровью.')
    ability('power_blood_rain', dict(type=T('area_burst'), category='magic', mana=45, cooldown=1800, damage=9, range=14, radius=6, count=4,
            particle='minecraft:dripping_lava', color=0xFF3040, icon='BR', ultimate=True, animation='ultimate',
            params=dict(interval=8, effects=[dict(effect='minecraft:slowness', amplifier=1, duration=60)])),
            'Crimson Downpour', 'Багровый ливень', 'Ultimate: a rain of blood blades falls over a wide area.',
            'Ультимейт: дождь кровавых клинков на большую область.')
    ability('power_fiend_pride', dict(type=T('passive'), passive=True, icon='Fp', color=0xC8202A, bonuses=dict(lifesteal=0.05)),
            'Fiend Pride', 'Гордость изверга', 'Passive: drinks a little blood from every hit.',
            'Пассивно: пьёт немного крови с каждого удара.')
    ability('power_denji_combo', dict(type=T('combo'), category='magic', mana=20, cooldown=1200, damage=10, range=8, radius=4, count=3,
            particle='minecraft:dripping_lava', color=0xD0302A, icon='Cb', params=dict(partner='animegacha:denji', bond=3, interval=8)),
            'Blood & Chainsaw', 'Кровь и пила', 'Combo with Denji. Needs Denji nearby and bond 3.',
            'Комбо с Денджи. Нужен Денджи рядом и связь 3.')

    # ---------------------------------------------------------------- Kakashi
    ability('kakashi_raikiri', dict(type=T('dash_strike'), category='magic', mana=30, cooldown=240, damage=16, range=9,
            particle='minecraft:electric_spark', color=0x8FD8FF, icon='Rk', sound='minecraft:entity.lightning_bolt.impact',
            params=dict(knockback=0.6)),
            'Raikiri', 'Райкири', 'A lightning-charged thrust that closes the distance in an instant.',
            'Удар рукой, заряженной молнией, мгновенно сокращающий дистанцию.')
    ability('kakashi_shadow_clone', dict(type=T('clone'), category='magic', mana=40, cooldown=900, duration=400, count=2,
            particle='minecraft:cloud', color=0xB8C4D0, icon='Cl', params=dict(character='animegacha:kakashi')),
            'Shadow Clones', 'Теневые клоны', 'Creates up to two temporary clones that fight for a short time (limit set by the server).',
            'Создаёт до двух временных клонов, которые недолго сражаются (лимит задаёт сервер).')
    ability('kakashi_body_flicker', dict(type=T('blink'), category='magic', mana=12, cooldown=100, range=10, damage=0,
            particle='minecraft:cloud', color=0xB8C4D0, icon='Bf'),
            'Body Flicker', 'Шуншин', 'Short, safe teleport in the looking direction.',
            'Короткий безопасный телепорт в направлении взгляда.')
    ability('kakashi_substitution', dict(type=T('counter'), category='physical', stamina=12, cooldown=300, duration=60, damage=8,
            particle='minecraft:cloud', color=0xB8C4D0, icon='Sb'),
            'Substitution Counter', 'Замена и контратака', 'For 3 seconds the next hit is replaced by a log and answered with a counterattack.',
            '3 секунды следующий удар приходится в бревно, а враг получает контратаку.')
    ability('kakashi_kamui', dict(type=T('area_burst'), category='magic', mana=60, cooldown=2000, damage=14, range=16, radius=3.5, count=3,
            particle='minecraft:portal', color=0x6A4CD8, icon='Km', ultimate=True, animation='ultimate',
            params=dict(interval=10, pull=0.5)),
            'Kamui Distortion', 'Искажение Камуи', 'Ultimate: twists space at a point, pulling enemies in and tearing at them.',
            'Ультимейт: искривляет пространство в точке, затягивая и разрывая врагов.')
    ability('kakashi_copy_eye', dict(type=T('passive'), passive=True, icon='Se', color=0xD03030, bonuses=dict(crit_chance=0.05, dodge=0.04)),
            'Copy Eye', 'Копирующий глаз', 'Passive: reads attacks — slightly better crits and dodge.',
            'Пассивно: читает атаки — немного выше крит и уклонение.')

    # ---------------------------------------------------------------- Itachi
    ability('itachi_fireball', dict(type=T('projectile'), category='magic', mana=22, cooldown=120, damage=9, range=24, count=1, speed=1.2, radius=2.5,
            particle='minecraft:flame', color=0xFF7020, icon='Fb', params=dict(ignite=4)),
            'Great Fireball', 'Великий огненный шар', 'Breathes a large fireball that bursts and burns.',
            'Выдыхает большой огненный шар, который взрывается и поджигает.')
    ability('itachi_genjutsu', dict(type=T('apply_effect'), category='magic', mana=30, cooldown=500, damage=2, range=14, duration=100,
            particle='minecraft:witch', color=0xD02030, icon='Gj',
            params=dict(effects=[dict(effect='animegacha:genjutsu', duration=100)])),
            'Genjutsu', 'Гендзюцу', 'Traps a mob in an illusion so it loses its target. Players are only briefly slowed and dizzied, never locked.',
            'Погружает моба в иллюзию — он теряет цель. Игроков лишь ненадолго замедляет и дезориентирует, без полной блокировки.')
    ability('itachi_amaterasu', dict(type=T('apply_effect'), category='magic', mana=50, cooldown=900, damage=6, range=18, duration=160,
            particle='minecraft:squid_ink', color=0x201018, icon='At',
            params=dict(effects=[dict(effect='animegacha:amaterasu', duration=160, amplifier=1)])),
            'Amaterasu', 'Аматэрасу', 'Black flames burn the target over time. They burn entities only, never blocks.',
            'Чёрное пламя сжигает цель со временем. Горят только существа, блоки не затрагиваются.')
    ability('itachi_crow_clone', dict(type=T('blink'), category='magic', mana=16, cooldown=160, range=8, damage=0,
            particle='minecraft:smoke', color=0x302030, icon='Cr'),
            'Crow Clone', 'Вороний клон', 'Disperses into crows and reappears a short distance away.',
            'Рассыпается стаей ворон и появляется неподалёку.')
    ability('itachi_susanoo', dict(type=T('transform'), category='magic', mana=70, cooldown=3000, duration=500, ultimate=True,
            particle='minecraft:dragon_breath', color=0xD03040, icon='Su', animation='transform',
            params=dict(form='susanoo', stance='guard', effects=[dict(effect='minecraft:resistance', amplifier=1), dict(effect='minecraft:strength', amplifier=0)])),
            'Susanoo', 'Сусаноо', 'Ultimate: a spectral warrior surrounds him, cutting incoming damage and empowering attacks.',
            'Ультимейт: призрачный воин окружает его, снижая получаемый урон и усиливая атаки.')
    ability('itachi_prodigy', dict(type=T('passive'), passive=True, icon='Pr', color=0xD02030, bonuses=dict(magic_damage=0.1, cooldown_reduction=0.05)),
            'Prodigy', 'Гений клана', 'Passive: stronger and faster jutsu.',
            'Пассивно: техники сильнее и быстрее восстанавливаются.')

    # ---------------------------------------------------------------- Guts
    ability('guts_heavy_slash', dict(type=T('melee_burst'), category='physical', stamina=22, cooldown=110, damage=13, range=4.5, count=1,
            particle='minecraft:sweep_attack', color=0xA0A4B4, icon='Hs', params=dict(knockback=1.2)),
            'Dragonslayer Cleave', 'Удар Драконоборца', 'A massive cleave with the giant sword.',
            'Мощный рубящий удар гигантским мечом.')
    ability('guts_whirlwind', dict(type=T('spin'), category='physical', stamina=30, cooldown=200, damage=9, radius=4.5, count=2,
            particle='minecraft:sweep_attack', color=0xA0A4B4, icon='Ww', params=dict(interval=8, knockback=1.0)),
            'Iron Whirlwind', 'Железный вихрь', 'Swings the giant sword in a full circle.',
            'Описывает гигантским мечом полный круг.')
    ability('guts_cannon_arm', dict(type=T('projectile'), category='physical', stamina=20, cooldown=300, damage=12, range=20, count=1, speed=1.8, radius=2.5,
            particle='minecraft:smoke', color=0x505058, icon='Ca', params=dict(explosion_visual=1)),
            'Cannon Arm', 'Пушка в протезе', 'Fires the hidden cannon in his prosthetic arm. Never breaks blocks.',
            'Выстрел из пушки, скрытой в протезе. Блоки не разрушает.')
    ability('guts_rage', dict(type=T('self_buff'), category='physical', stamina=20, cooldown=600, duration=200,
            particle='minecraft:angry_villager', color=0x8A1A1A, icon='Ra',
            params=dict(stance='rage', effects=[dict(effect='minecraft:strength', amplifier=0)])),
            'Struggler\'s Rage', 'Ярость Борца', 'Enters a rage: +25% damage for a while.',
            'Впадает в ярость: +25% урона на время.')
    ability('guts_berserker_armor', dict(type=T('transform'), category='physical', stamina=50, cooldown=3000, duration=500, ultimate=True,
            particle='minecraft:smoke', color=0x2A2A30, icon='BA', animation='transform',
            params=dict(form='berserker', stance='rage', effects=[dict(effect='minecraft:strength', amplifier=1), dict(effect='minecraft:speed', amplifier=0),
                                                                    dict(effect='minecraft:resistance', amplifier=0)])),
            'Berserker Armor', 'Доспех Берсерка', 'Ultimate: the cursed armor pushes his body past its limits.',
            'Ультимейт: проклятый доспех выводит тело за пределы возможностей.')
    ability('guts_iron_will', dict(type=T('passive'), passive=True, icon='Iw', color=0xA0A4B4, bonuses=dict(regen=0.3)),
            'Iron Will', 'Железная воля', 'Passive: stands firm against knockback and keeps fighting while wounded.',
            'Пассивно: устойчив к отбрасыванию и продолжает бой раненым.')

    # ---------------------------------------------------------------- Asta
    ability('asta_antimagic_strike', dict(type=T('melee_burst'), category='physical', stamina=18, cooldown=100, damage=9, range=3.5, count=2,
            particle='minecraft:squid_ink', color=0x303030, icon='Am', params=dict(interval=5, antimagic=True, magic_bonus=0.6)),
            'Anti-Magic Strike', 'Удар антимагии', 'Slashes with the anti-magic sword: removes this mod\'s buffs and stances and hits magical creatures harder.',
            'Удар антимагическим мечом: снимает усиления и стойки этого мода и сильнее бьёт магических существ.')
    ability('asta_reflect', dict(type=T('reflect'), category='physical', stamina=16, cooldown=300, duration=80,
            particle='minecraft:squid_ink', color=0x303030, icon='Rf'),
            'Magic Reflection', 'Отражение магии', 'For 4 seconds, reflects this mod\'s magic projectiles and tagged projectiles back at the attacker.',
            '4 секунды отражает магические снаряды этого мода и снаряды из тега обратно в атакующего.')
    ability('asta_power_slash', dict(type=T('projectile'), category='physical', stamina=24, cooldown=180, damage=10, range=18, count=1, speed=1.5, radius=1.5,
            particle='minecraft:squid_ink', color=0x202020, icon='Ps', params=dict(antimagic=True, pierce=1)),
            'Bull Thrust Slash', 'Рубящая волна', 'Sends a wave of anti-magic forward.',
            'Посылает вперёд волну антимагии.')
    ability('asta_air_dash', dict(type=T('dash_strike'), category='physical', stamina=14, cooldown=100, damage=6, range=8,
            particle='minecraft:cloud', color=0x303030, icon='Ad', params=dict(jump=0.5, knockback=0.4)),
            'Air Dash', 'Воздушный рывок', 'Leaps forward through the air and strikes.',
            'Прыжок-рывок по воздуху с ударом.')
    ability('asta_black_asta', dict(type=T('transform'), category='physical', stamina=40, cooldown=2400, duration=500, ultimate=True,
            particle='minecraft:squid_ink', color=0x101010, icon='BA', animation='transform',
            params=dict(form='black', effects=[dict(effect='minecraft:speed', amplifier=1), dict(effect='minecraft:strength', amplifier=1),
                                               dict(effect='minecraft:jump_boost', amplifier=0)])),
            'Black Asta', 'Чёрный Аста', 'Ultimate: a devil\'s wing and horn of anti-magic; much faster and stronger for a while.',
            'Ультимейт: крыло и рог демона антимагии; на время намного быстрее и сильнее.')
    ability('asta_no_magic', dict(type=T('passive'), passive=True, icon='Nm', color=0x303030, bonuses=dict(damage_reduction=0.06)),
            'Never Give Up', 'Не сдаваться', 'Passive: a body trained without magic — takes slightly less damage.',
            'Пассивно: тело, натренированное без магии, получает чуть меньше урона.')

    # ---------------------------------------------------------------- astral spirit (summoner class helper)
    ability('spirit_claw', dict(type=T('melee_burst'), category='magic', mana=0, cooldown=60, damage=4, range=3, count=2,
            particle='minecraft:end_rod', color=0x9B6BFF, icon='Sc', params=dict(interval=4)),
            'Spirit Claw', 'Коготь духа', 'Astral spirit attack.', 'Атака астрального духа.')
