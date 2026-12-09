"""Characters added in 1.1.0 (2-4 stars). Real anime characters with original, mod-written lines (no quotes from the shows).
Stats come from the rarity x class table in characters.balance(); abilities reuse the existing Java ability types."""
from common import ability, lang, NS
from characters import character

T = lambda t: 'animegacha:' + t
EVENTS = ('greeting', 'battle_start', 'victory', 'hurt', 'idle', 'night', 'owner_low_health', 'new_dimension', 'gift', 'gift_loved',
          'recall', 'bond_up', 'talk_low', 'talk_mid', 'talk_high', 'ultimate', 'defeat')


def split(dlg):
    en, ru = {}, {}
    for ev, pairs in dlg.items():
        assert ev in EVENTS, ev
        en[ev] = [p[0] for p in pairs]
        ru[ev] = [p[1] for p in pairs]
    return en, ru


def C(cid, anime, rarity, gender, cls, element, tags, personality, color, abilities, passives=(), ultimate=None, *, name, bio, dialogue,
      stories, speed=0.3, kb=0.0, scale=1.0, magic_bias=1.0, liked=(), loved=()):
    den, dru = split(dialogue)
    data = dict(name=name[0], anime=anime, rarity=rarity, gender=gender, combat_class=cls, element=element, tags=list(tags),
                personality=personality, color=color, role='combat', magic_bias=magic_bias,
                base_stats=dict(speed=speed, knockback_resistance=kb), growth=dict(),
                abilities=list(abilities), passives=list(passives), forms=[dict(id='base')], costumes=[dict(id='default')], inheritance=[],
                gifts=dict(liked=list(liked) or ['minecraft:bread', 'minecraft:apple'], loved=list(loved) or ['minecraft:cake']),
                scale=scale, obtain=dict(gacha=True))
    if ultimate:
        data['ultimate'] = ultimate
    character(cid, data,
              dict(name=name[0], bio=bio[0], dialogue=den, stories=[s[0] for s in stories], forms=dict(base='Base'), costumes=dict(default='Default')),
              dict(name=name[1], bio=bio[1], dialogue=dru, stories=[s[1] for s in stories], forms=dict(base='Обычная'), costumes=dict(default='Обычный')))


def abilities():
    # ------------------------------------------------------------ 2 stars (one ability each)
    ability('kobeni_desperate_dodge', dict(type=T('counter'), category='physical', stamina=10, cooldown=240, duration=60, damage=9,
            particle='minecraft:cloud', color=0xA05030, icon='Dg'),
            'Desperate Dodge', 'Отчаянное уклонение', 'For 3 seconds she slips past the next hit and answers with a frantic knife strike.',
            '3 секунды она уворачивается от следующего удара и отвечает отчаянным ударом ножа.')
    ability('iruka_encouragement', dict(type=T('rally'), category='support', mana=12, cooldown=500, duration=200, radius=8,
            particle='minecraft:happy_villager', color=0x6A8A4A, icon='En',
            params=dict(effects=[dict(effect='minecraft:strength', amplifier=0), dict(effect='minecraft:resistance', amplifier=0)])),
            'Teacher\'s Encouragement', 'Наставление учителя', 'Rallies nearby allies: a little more strength and toughness for 10 seconds.',
            'Ободряет союзников рядом: чуть больше силы и стойкости на 10 секунд.')
    ability('konohamaru_clone', dict(type=T('clone'), category='magic', mana=20, cooldown=900, duration=200, count=1,
            particle='minecraft:cloud', color=0xF08A24, icon='Cl', params=dict(character='animegacha:konohamaru')),
            'Clumsy Shadow Clone', 'Неуклюжий теневой клон', 'Makes one short-lived clone of himself (server clone limit applies).',
            'Создаёт одного недолговечного клона (действует серверный лимит клонов).')
    ability('hanataro_healing_kido', dict(type=T('heal'), category='support', mana=16, cooldown=300, damage=12, radius=8, affects_allies=True,
            particle='minecraft:heart', color=0x8AD0A0, icon='Hl'),
            'Healing Kido', 'Лечебное кидо', 'Restores health to himself and to allies around him.',
            'Восстанавливает здоровье себе и союзникам вокруг.')

    # ------------------------------------------------------------ 3 stars (two abilities each)
    ability('aki_sword_strike', dict(type=T('dash_strike'), category='physical', stamina=14, cooldown=120, damage=8, range=6,
            particle='minecraft:crit', color=0x404858, icon='Sw', params=dict(knockback=0.4)),
            'Cursed Blade Strike', 'Удар проклятым мечом', 'A quick lunge with his katana at the nearest enemy.',
            'Быстрый выпад катаной к ближайшему врагу.')
    ability('aki_fox_bite', dict(type=T('area_burst'), category='magic', mana=26, cooldown=400, damage=11, range=12, radius=3, count=1,
            particle='minecraft:white_ash', color=0xE8E0C8, icon='Fx', params=dict(launch=0.4)),
            'Fox Devil: Bite', 'Демон-лис: укус', 'A giant fox head bursts from the ground and bites everything in a small area.',
            'Огромная голова лиса вырывается из земли и кусает всех в небольшой области.')
    ability('himeno_ghost_grip', dict(type=T('apply_effect'), category='magic', mana=22, cooldown=360, damage=4, range=12, duration=80,
            particle='minecraft:soul', color=0x9AA8C0, icon='Gh',
            params=dict(effects=[dict(effect='minecraft:slowness', amplifier=3), dict(effect='minecraft:weakness', amplifier=0)])),
            'Ghost Devil\'s Grip', 'Хватка демона-призрака', 'An invisible hand grabs the target, slowing and weakening it.',
            'Невидимая рука хватает цель, замедляя и ослабляя её.')
    ability('himeno_smoke_step', dict(type=T('blink'), category='magic', mana=10, cooldown=140, range=8, damage=0,
            particle='minecraft:smoke', color=0x707070, icon='Sm'),
            'Smoke Step', 'Шаг сквозь дым', 'Vanishes in cigarette smoke and reappears a few blocks away.',
            'Исчезает в сигаретном дыму и появляется в нескольких блоках.')
    ability('shikamaru_shadow_bind', dict(type=T('apply_effect'), category='magic', mana=24, cooldown=420, damage=0, range=14, duration=100, radius=3,
            particle='minecraft:squid_ink', color=0x303040, icon='Sb',
            params=dict(aoe=1, effects=[dict(effect='minecraft:slowness', amplifier=5), dict(effect='minecraft:weakness', amplifier=1)])),
            'Shadow Possession', 'Техника захвата тени', 'Shadows pin enemies in a small area: they can barely move or hit.',
            'Тени сковывают врагов в небольшой области: они едва двигаются и слабо бьют.')
    ability('shikamaru_strategist', dict(type=T('passive'), passive=True, icon='St', color=0x505868, bonuses=dict(cooldown_reduction=0.08, dodge=0.03)),
            'Strategist', 'Стратег', 'Passive: plans ahead — shorter cooldowns and a bit more dodge.',
            'Пассивно: всё просчитывает — короче перезарядка и чуть выше уклонение.')
    ability('lee_leaf_hurricane', dict(type=T('spin'), category='physical', stamina=18, cooldown=140, damage=6, radius=3, count=2,
            particle='minecraft:sweep_attack', color=0x30A040, icon='Lh', params=dict(interval=5, knockback=0.8)),
            'Leaf Hurricane', 'Листовой ураган', 'A spinning kick that sweeps enemies around him.',
            'Вращающийся удар ногой, сметающий врагов вокруг.')
    ability('lee_primary_lotus', dict(type=T('dash_strike'), category='physical', stamina=26, cooldown=360, damage=12, range=6,
            particle='minecraft:poof', color=0x30A040, icon='Lo', params=dict(knockback=1.2)),
            'Front Lotus', 'Первый лотос', 'Bursts forward and slams one enemy with all his strength.',
            'Рывок вперёд и сокрушительный удар по одному врагу.')
    ability('levi_odm_spin', dict(type=T('spin'), category='physical', stamina=20, cooldown=160, damage=7, radius=3.5, count=3,
            particle='minecraft:sweep_attack', color=0x6A7A5A, icon='Od', params=dict(interval=4, knockback=0.3)),
            'Spinning Slash', 'Вращающийся разрез', 'Spins with twin blades like on manoeuvre gear, cutting all around.',
            'Вращается с двумя клинками, как на приводе маневрирования, рассекая всё вокруг.')
    ability('levi_precise_cut', dict(type=T('melee_burst'), category='physical', stamina=14, cooldown=100, damage=5, range=3.5, count=3,
            particle='minecraft:crit', color=0x6A7A5A, icon='Pc', params=dict(interval=3, knockback=0.1)),
            'Precise Cuts', 'Точные разрезы', 'Three fast, exact cuts at the enemy in front.',
            'Три быстрых и точных разреза по врагу впереди.')

    # ------------------------------------------------------------ 4 stars (three abilities each)
    ability('kishibe_knife_flurry', dict(type=T('melee_burst'), category='physical', stamina=16, cooldown=100, damage=5.5, range=3.5, count=4,
            particle='minecraft:crit', color=0x505050, icon='Kn', params=dict(interval=3, knockback=0.15)),
            'Knife Flurry', 'Шквал ножей', 'A veteran\'s rapid knife combination.', 'Быстрая связка ударов ножом от ветерана.')
    ability('kishibe_veteran_counter', dict(type=T('counter'), category='physical', stamina=12, cooldown=260, duration=60, damage=12,
            particle='minecraft:crit', color=0x505050, icon='Vc'),
            'Veteran\'s Counter', 'Контратака ветерана', 'Reads the next attack and punishes it.', 'Читает следующую атаку и наказывает за неё.')
    ability('kishibe_hardened', dict(type=T('passive'), passive=True, icon='Hd', color=0x505050, bonuses=dict(regen=0.3, dodge=0.05)),
            'Hardened Hunter', 'Закалённый охотник', 'Passive: decades of hunting — slow regeneration and better dodge.',
            'Пассивно: десятилетия охоты — медленная регенерация и лучшее уклонение.')
    ability('gaara_sand_shield', dict(type=T('shield'), category='support', mana=20, cooldown=420, damage=8, duration=160, radius=6, affects_allies=True,
            particle='minecraft:falling_dust', color=0xD8B070, icon='Ss', params=dict(stance='guard')),
            'Sand Shield', 'Песчаный щит', 'Sand wraps him and nearby allies, absorbing damage.',
            'Песок окутывает его и союзников рядом, поглощая урон.')
    ability('gaara_sand_coffin', dict(type=T('apply_effect'), category='magic', mana=30, cooldown=500, damage=9, range=14, duration=60,
            particle='minecraft:falling_dust', color=0xD8B070, icon='Sc',
            params=dict(effects=[dict(effect='minecraft:slowness', amplifier=4)])),
            'Sand Coffin', 'Песчаный гроб', 'Sand engulfs one enemy, crushing and holding it.',
            'Песок поглощает одного врага, сдавливая и удерживая его.')
    ability('gaara_sand_shuriken', dict(type=T('projectile'), category='magic', mana=16, cooldown=120, damage=4, range=20, count=3, speed=1.4, radius=0,
            particle='minecraft:falling_dust', color=0xD8B070, icon='Sh', params=dict(spread=12)),
            'Sand Shuriken', 'Песчаные сюрикены', 'Throws a fan of hardened sand.', 'Бросает веер затвердевшего песка.')
    ability('nobara_nail_shot', dict(type=T('projectile'), category='magic', mana=14, cooldown=90, damage=4.5, range=22, count=3, speed=1.8, radius=0,
            particle='minecraft:enchanted_hit', color=0xC06040, icon='Nl', params=dict(spread=6)),
            'Hairpin: Nails', 'Шпилька: гвозди', 'Hammers cursed-energy nails at enemies from range.',
            'Молотком посылает гвозди с проклятой энергией во врагов на расстоянии.')
    ability('nobara_resonance', dict(type=T('apply_effect'), category='magic', mana=28, cooldown=420, damage=10, range=16, duration=60,
            particle='minecraft:enchanted_hit', color=0xC06040, icon='Rs',
            params=dict(effects=[dict(effect='minecraft:weakness', amplifier=1)])),
            'Resonance', 'Резонанс', 'Strikes a straw doll to hurt the marked enemy from afar and weaken it.',
            'Удар по соломенной кукле ранит отмеченного врага издалека и ослабляет его.')
    ability('nobara_hairpin_burst', dict(type=T('area_burst'), category='magic', mana=24, cooldown=300, damage=7, range=16, radius=3, count=1,
            particle='minecraft:crit', color=0xC06040, icon='Hp'),
            'Hairpin', 'Шпилька', 'Nails stuck in an area burst with cursed energy.', 'Гвозди в области взрываются проклятой энергией.')
    ability('noelle_sea_dragon', dict(type=T('projectile'), category='magic', mana=24, cooldown=160, damage=8, range=22, count=1, speed=1.1, radius=3,
            particle='minecraft:splash', color=0x40A8E0, icon='Sd'),
            'Sea Dragon\'s Roar', 'Рёв морского дракона', 'A torrent of water shaped like a dragon crashes into the target area.',
            'Поток воды в форме дракона обрушивается на область цели.')
    ability('noelle_water_dome', dict(type=T('shield'), category='support', mana=26, cooldown=500, damage=8, duration=160, radius=6, affects_allies=True,
            particle='minecraft:bubble', color=0x40A8E0, icon='Dm'),
            'Sea Dragon\'s Nest', 'Гнездо морского дракона', 'A dome of water protects her and allies nearby.',
            'Купол воды защищает её и союзников рядом.')
    ability('noelle_royal_pride', dict(type=T('passive'), passive=True, icon='Rp', color=0x40A8E0, bonuses=dict(magic_damage=0.08)),
            'Royal Pride', 'Королевская гордость', 'Passive: stronger water magic.', 'Пассивно: более сильная водная магия.')
    ability('tanjiro_water_wheel', dict(type=T('melee_burst'), category='physical', stamina=16, cooldown=110, damage=9, range=3.5, count=1,
            particle='minecraft:splash', color=0x3070C0, icon='Ww', params=dict(knockback=0.6)),
            'Water Wheel', 'Водяное колесо', 'A rolling vertical slash in the Water Breathing style.', 'Вертикальный вращающийся удар в стиле Дыхания воды.')
    ability('tanjiro_constant_flux', dict(type=T('dash_strike'), category='physical', stamina=20, cooldown=200, damage=11, range=7,
            particle='minecraft:splash', color=0x3070C0, icon='Cf', params=dict(knockback=0.5)),
            'Constant Flux', 'Изменчивое течение', 'A flowing charge that strikes like a water dragon.', 'Плавный рывок, бьющий словно водяной дракон.')
    ability('tanjiro_hinokami', dict(type=T('area_burst'), category='physical', stamina=36, cooldown=1600, damage=10, range=6, radius=3.5, count=2,
            particle='minecraft:flame', color=0xF06020, icon='Hk', ultimate=True, animation='ultimate', params=dict(interval=8, launch=0.3)),
            'Hinokami Kagura', 'Хиноками Кагура', 'Ultimate: a burning dance of blades engulfs nearby enemies in flame.',
            'Ультимейт: пылающий танец клинка охватывает огнём врагов рядом.')


def gen():
    abilities()
    lang(f'anime.{NS}.bleach', 'Bleach', 'Блич')
    lang(f'anime.{NS}.attack_on_titan', 'Attack on Titan', 'Атака титанов')
    lang(f'anime.{NS}.jujutsu_kaisen', 'Jujutsu Kaisen', 'Магическая битва')
    lang(f'anime.{NS}.demon_slayer', 'Demon Slayer', 'Клинок, рассекающий демонов')

    # ================================================================== 2 STARS
    C('kobeni', 'chainsaw_man', 2, 'female', 'assassin', 'none', ['devil_hunter', 'public_safety'], 'timid', 0xA05030,
      ['kobeni_desperate_dodge'], speed=0.35,
      name=('Kobeni Higashiyama', 'Кобэни Хигасияма'),
      bio=('A nervous devil hunter who never wanted the job, yet survives fights that bring down veterans thanks to frightening reflexes.',
           'Нервная охотница на демонов, которая никогда не хотела этой работы, но выживает там, где гибнут ветераны, — благодаря пугающим рефлексам.'),
      dialogue=dict(
          greeting=[('Um... hello. Please don\'t make me fight anything big.', 'Э-э... здравствуйте. Пожалуйста, только не что-то большое.'),
                    ('I-I\'m here! Do I get paid for today too?', 'Я-я здесь! А за сегодня тоже заплатят?')],
          battle_start=[('Why is it always me?!', 'Ну почему всегда я?!')],
          victory=[('It\'s over? It\'s really over? Okay. Breathing now.', 'Всё? Правда всё? Ладно. Дышу.')],
          hurt=[('Ow! I knew this would happen!', 'Ай! Я знала, что так будет!')],
          idle=[('Maybe I could open a small restaurant one day...', 'Может, когда-нибудь я открою маленький ресторанчик...'),
                ('Is there a quieter job around here?', 'Тут нет работы поспокойнее?')],
          night=[('It\'s too dark. Something is definitely watching us.', 'Слишком темно. Кто-то точно за нами следит.')],
          owner_low_health=[('Please don\'t die! I can\'t do this alone!', 'Только не умирайте! Я одна не справлюсь!')],
          new_dimension=[('No, no, no. This place looks dangerous.', 'Нет-нет-нет. Тут явно опасно.')],
          gift=[('For me? Thank you... really.', 'Мне? Спасибо... правда.')],
          gift_loved=[('This is the nicest thing anyone has done for me in months.', 'Мне так приятно... такого не было уже много месяцев.')],
          recall=[('A break! Thank you!', 'Перерыв! Спасибо!')],
          bond_up=[('You don\'t yell at me. That\'s... nice.', 'Вы на меня не кричите. Это... приятно.')],
          talk_low=[('Please just tell me what to do. Clearly.', 'Просто скажите, что делать. Чётко.')],
          talk_mid=[('I still hate fighting. But with you it\'s a bit less awful.', 'Я всё ещё ненавижу драться. Но с вами не так ужасно.')],
          talk_high=[('If you need me, I\'ll come. Even if I cry on the way.', 'Если понадоблюсь — приду. Даже если по дороге расплачусь.')],
          defeat=[('I told you... I\'m not cut out for this...', 'Я же говорила... я для этого не гожусь...')]),
      stories=[('Kobeni joined the hunters to support a large family. She counts every coin and dreams of a calm, ordinary job.',
                'Кобэни пошла в охотники, чтобы содержать большую семью. Она считает каждую монету и мечтает о спокойной обычной работе.'),
               ('She panics before every fight, and still somehow walks out of each one. She would rather not think about why.',
                'Перед каждым боем она паникует — и всё же каждый раз выходит живой. Почему, она предпочитает не думать.')])

    C('iruka', 'naruto', 2, 'male', 'support', 'none', ['ninja', 'leaf_village', 'teacher'], 'kind', 0x6A8A4A,
      ['iruka_encouragement'],
      name=('Iruka Umino', 'Ирука Умино'),
      bio=('An Academy teacher of the Hidden Leaf who believes in every student, especially the ones nobody else believes in.',
           'Учитель Академии Скрытого Листа, который верит в каждого ученика — особенно в тех, в кого не верит никто.'),
      dialogue=dict(
          greeting=[('Good to see you! Ready for today\'s lesson?', 'Рад видеть! Готов к сегодняшнему уроку?'),
                    ('Remember: preparation first, heroics second.', 'Помни: сначала подготовка, подвиги потом.')],
          battle_start=[('Stay together and watch your flanks!', 'Держимся вместе и следим за флангами!')],
          victory=[('Well done, everyone. Full marks.', 'Отлично, все молодцы. Высший балл.')],
          hurt=[('Just a scratch. Keep going!', 'Всего лишь царапина. Продолжаем!')],
          idle=[('I know a great ramen place... well, in another world.', 'Я знаю отличную раменную... правда, в другом мире.'),
                ('Have you been practising your basics?', 'Ты тренируешь основы?')],
          night=[('Let\'s set a watch rotation for tonight.', 'Давай распределим ночные дежурства.')],
          owner_low_health=[('Fall back! I\'ll cover you!', 'Отступай! Я прикрою!')],
          new_dimension=[('A new place to learn about. Stay alert.', 'Новое место, есть чему поучиться. Будь начеку.')],
          gift=[('Thank you! That\'s very thoughtful.', 'Спасибо! Очень внимательно с твоей стороны.')],
          gift_loved=[('You remembered what I like? I\'m touched.', 'Ты запомнил, что я люблю? Я тронут.')],
          recall=[('Class dismissed. For now.', 'Урок окончен. Пока что.')],
          bond_up=[('You\'ve grown a lot. I\'m proud of you.', 'Ты сильно вырос. Я тобой горжусь.')],
          talk_low=[('Ask me anything. There are no silly questions.', 'Спрашивай что угодно. Глупых вопросов не бывает.')],
          talk_mid=[('A teacher\'s job is to make himself unnecessary. You\'re getting there.', 'Задача учителя — стать ненужным. Ты к этому близок.')],
          talk_high=[('Whatever happens, I\'ll stand with you. That\'s what teachers do.', 'Что бы ни случилось, я буду рядом. Так поступают учителя.')],
          defeat=[('Don\'t worry about me... protect the others...', 'Не волнуйся за меня... защити остальных...')]),
      stories=[('Iruka lost his parents young and knows how lonely it feels when nobody sees you. That is why he notices everyone.',
                'Ирука рано потерял родителей и знает, как одиноко, когда тебя никто не замечает. Поэтому он замечает всех.'),
               ('He says the strongest jutsu is still the one you practise every day without anyone watching.',
                'Он говорит, что самая сильная техника — та, что ты отрабатываешь каждый день, когда никто не смотрит.')])

    C('konohamaru', 'naruto', 2, 'male', 'warrior', 'wind', ['ninja', 'leaf_village', 'genin'], 'energetic', 0xF08A24,
      ['konohamaru_clone'], scale=0.85, speed=0.32,
      name=('Konohamaru Sarutobi', 'Конохамару Сарутоби'),
      bio=('The young grandson of the Third Hokage at the start of his ninja path: loud, stubborn and determined to be acknowledged.',
           'Юный внук Третьего Хокаге в начале пути ниндзя: шумный, упрямый и решивший добиться признания.'),
      dialogue=dict(
          greeting=[('Hey, boss! I\'m gonna be Hokage, so watch closely!', 'Эй, босс! Я стану Хокаге, так что смотри внимательно!'),
                    ('Training time? Training time!', 'Тренировка? Тренировка!')],
          battle_start=[('Here I come! Don\'t underestimate me!', 'Иду! Не недооценивай меня!')],
          victory=[('Did you see that? I totally won!', 'Видел? Я точно победил!')],
          hurt=[('That... didn\'t hurt at all! Ow.', 'Это... совсем не больно! Ай.')],
          idle=[('My scarf is the coolest scarf, right?', 'Мой шарф самый крутой, да?'),
                ('One day everyone will call me by my name, not "grandson".', 'Однажды все будут звать меня по имени, а не «внуком».')],
          night=[('I\'m not scared of the dark! ...Stay close though.', 'Я не боюсь темноты! ...Но держись рядом.')],
          owner_low_health=[('Hang in there! I\'ll protect you this time!', 'Держись! На этот раз я тебя защищу!')],
          new_dimension=[('Whoa, a whole new world! Adventure!', 'Ого, целый новый мир! Приключение!')],
          gift=[('A present? You\'re the best!', 'Подарок? Ты лучший!')],
          gift_loved=[('This is awesome! I\'m keeping it forever!', 'Это потрясающе! Буду хранить вечно!')],
          recall=[('Aw, already? Fine...', 'Уже? Ну ладно...')],
          bond_up=[('You actually see me. Not my grandpa. Me.', 'Ты видишь именно меня. Не деда. Меня.')],
          talk_low=[('Teach me a cool technique!', 'Научи меня крутой технике!')],
          talk_mid=[('Getting strong is hard. But I\'m not quitting!', 'Стать сильным трудно. Но я не сдамся!')],
          talk_high=[('When I become Hokage, you\'ll be my first advisor!', 'Когда стану Хокаге, ты будешь моим первым советником!')],
          defeat=[('Next time... I\'ll win for sure...', 'В следующий раз... я точно выиграю...')]),
      stories=[('Konohamaru hates being treated as "the honourable grandson". He wants a name that is his own.',
                'Конохамару терпеть не может, когда к нему относятся как к «почтенному внуку». Он хочет собственное имя.'),
               ('His shadow clones still pop at the worst moment, but he practises every evening anyway.',
                'Его теневые клоны всё ещё лопаются в самый неподходящий момент, но он всё равно тренируется каждый вечер.')])

    C('hanataro', 'bleach', 2, 'male', 'healer', 'spirit', ['soul_reaper', 'fourth_division', 'healer'], 'shy', 0x8AD0A0,
      ['hanataro_healing_kido'],
      name=('Hanataro Yamada', 'Ханатаро Ямада'),
      bio=('A timid Soul Reaper of the Fourth Division. He is no fighter, but his healing is worth more than many swords.',
           'Робкий синигами Четвёртого отряда. Он не боец, но его лечение стоит больше многих мечей.'),
      dialogue=dict(
          greeting=[('H-hello! I brought bandages, just in case.', 'З-здравствуйте! Я взял бинты, на всякий случай.'),
                    ('Please tell me if anything hurts.', 'Пожалуйста, скажите, если что-то болит.')],
          battle_start=[('I\'ll stay behind you and keep you healthy!', 'Я буду позади и буду вас лечить!')],
          victory=[('Is everyone okay? Let me check your wounds.', 'Все целы? Дайте осмотреть раны.')],
          hurt=[('Eek! I-I\'m fine!', 'Ой! Я-я в порядке!')],
          idle=[('Did you know clean water is the first medicine?', 'А вы знали, что чистая вода — первое лекарство?'),
                ('I\'m used to cleaning sewers... this is much nicer.', 'Я привык чистить канализацию... тут гораздо приятнее.')],
          night=[('Please rest tonight. Healing works better after sleep.', 'Отдохните ночью. После сна лечение действует лучше.')],
          owner_low_health=[('Hold still, I\'ll heal you right away!', 'Не двигайтесь, сейчас вылечу!')],
          new_dimension=[('A new world... I hope they have medicinal herbs.', 'Новый мир... надеюсь, тут есть лечебные травы.')],
          gift=[('For me? Th-thank you very much!', 'Мне? Б-большое спасибо!')],
          gift_loved=[('Nobody ever gives me presents... I\'m so happy.', 'Мне никто никогда не дарит подарков... я так рад.')],
          recall=[('I\'ll restock my supplies!', 'Пополню запасы!')],
          bond_up=[('You trust me even though I\'m weak. Thank you.', 'Вы доверяете мне, хоть я и слабый. Спасибо.')],
          talk_low=[('Sorry, I\'m not very good at talking.', 'Простите, я не очень умею разговаривать.')],
          talk_mid=[('Healing people is the one thing I\'m proud of.', 'Лечить людей — единственное, чем я горжусь.')],
          talk_high=[('I\'ll always be right behind you. That\'s a promise.', 'Я всегда буду прямо за вами. Обещаю.')],
          defeat=[('Sorry... I couldn\'t... heal myself...', 'Простите... себя... вылечить не смог...')]),
      stories=[('Hanataro is the seventh seat of the Fourth Division and gets the jobs nobody wants. He does them carefully anyway.',
                'Ханатаро — седьмой офицер Четвёртого отряда, ему достаётся работа, которую никто не хочет. Он всё равно делает её старательно.'),
               ('He shakes before every fight, but he has never once left a wounded friend behind.',
                'Он дрожит перед каждым боем, но ни разу не бросил раненого друга.')])

    # ================================================================== 3 STARS
    C('aki', 'chainsaw_man', 3, 'male', 'swordsman', 'curse', ['devil_hunter', 'public_safety', 'contractor'], 'serious', 0x404858,
      ['aki_sword_strike', 'aki_fox_bite'], magic_bias=2.0,
      name=('Aki Hayakawa', 'Аки Хаякава'),
      bio=('A disciplined devil hunter with a katana and contracts with several devils, driven by a quiet, personal vengeance.',
           'Дисциплинированный охотник на демонов с катаной и контрактами с несколькими демонами, которого ведёт тихая личная месть.'),
      dialogue=dict(
          greeting=[('Hayakawa. Let\'s keep this efficient.', 'Хаякава. Давай без лишнего.'),
                    ('Did you eat breakfast? Don\'t skip meals.', 'Ты завтракал? Не пропускай еду.')],
          battle_start=[('Stay behind me. Follow my lead.', 'Держись за мной. Делай как я.')],
          victory=[('Clean. Check for stragglers.', 'Чисто. Проверь, не остался ли кто.')],
          hurt=[('Tch. I\'ll live.', 'Тц. Жить буду.')],
          idle=[('I need to buy groceries later.', 'Потом надо купить продуктов.'),
                ('Smoking is bad for you. I know.', 'Курить вредно. Я знаю.')],
          night=[('Get some sleep. I\'ll take first watch.', 'Поспи. Первое дежурство моё.')],
          owner_low_health=[('Pull back now. That\'s an order.', 'Отходи. Это приказ.')],
          new_dimension=[('Unknown territory. Nobody wanders off alone.', 'Незнакомая территория. В одиночку никто не уходит.')],
          gift=[('...Thanks. I\'ll use it.', '...Спасибо. Пригодится.')],
          gift_loved=[('You didn\'t have to. But I appreciate it.', 'Не стоило. Но мне приятно.')],
          recall=[('Understood.', 'Понял.')],
          bond_up=[('You\'re more reliable than you look.', 'Ты надёжнее, чем кажешься.')],
          talk_low=[('Don\'t get attached to hunters. We don\'t last.', 'Не привязывайся к охотникам. Мы долго не живём.')],
          talk_mid=[('I used to only think about revenge. Lately I think about dinner plans too.', 'Раньше я думал только о мести. Теперь думаю и о том, что приготовить на ужин.')],
          talk_high=[('If something happens to me, take care of the others. Promise.', 'Если со мной что-то случится — позаботься об остальных. Обещай.')],
          defeat=[('Sorry... I was supposed to protect...', 'Прости... я должен был защитить...')]),
      stories=[('Aki keeps the apartment spotless and cooks for everyone, even when he insists he does not care.',
                'Аки держит квартиру в идеальной чистоте и готовит на всех, даже когда уверяет, что ему всё равно.'),
               ('Every contract he makes costs him something. He has stopped counting what.',
                'Каждый его контракт чего-то ему стоит. Он перестал считать, чего именно.')])

    C('himeno', 'chainsaw_man', 3, 'female', 'support', 'ghost', ['devil_hunter', 'public_safety', 'contractor'], 'playful', 0x9AA8C0,
      ['himeno_ghost_grip', 'himeno_smoke_step'], speed=0.32,
      name=('Himeno', 'Химэно'),
      bio=('A laid-back senior devil hunter with an eyepatch and a contract with the Ghost Devil, whose invisible hands hold enemies in place.',
           'Расслабленная старшая охотница на демонов с повязкой на глазу и контрактом с демоном-призраком, чьи невидимые руки удерживают врагов.'),
      dialogue=dict(
          greeting=[('Hey there, rookie. Try not to die today, okay?', 'Привет, новичок. Постарайся сегодня не умереть, ладно?'),
                    ('Mm, you look tired. Want a drink after work?', 'Хм, выглядишь уставшим. Выпьем после работы?')],
          battle_start=[('Ghost, lend me a hand. Or six.', 'Призрак, подай руку. Или шесть.')],
          victory=[('See? Teamwork. I love it.', 'Видишь? Командная работа. Обожаю.')],
          hurt=[('Ouch. Rude.', 'Ауч. Как грубо.')],
          idle=[('Hunters who are too serious burn out fast.', 'Слишком серьёзные охотники быстро выгорают.'),
                ('I could really use a smoke break.', 'Сейчас бы перекур.')],
          night=[('Night shifts are the worst. Stay close.', 'Ночные смены хуже всего. Держись рядом.')],
          owner_low_health=[('Hey, hey! Don\'t you dare leave me!', 'Эй, эй! Даже не думай меня бросать!')],
          new_dimension=[('Ooh, spooky. I like it.', 'О-о, жутковато. Мне нравится.')],
          gift=[('For me? Cute.', 'Мне? Мило.')],
          gift_loved=[('You know the way to my heart.', 'Ты знаешь путь к моему сердцу.')],
          recall=[('Break time! I\'m off.', 'Перерыв! Я пошла.')],
          bond_up=[('You\'re fun. Keep surviving, alright?', 'С тобой весело. Продолжай выживать, хорошо?')],
          talk_low=[('Rule one: don\'t fall for your partner. Rule two: run if it\'s scary.', 'Правило первое: не влюбляйся в напарника. Второе: беги, если страшно.')],
          talk_mid=[('I\'ve lost a lot of partners. You\'re the first in a while I want to keep.', 'Я потеряла многих напарников. Тебя первого за долгое время хочу сохранить.')],
          talk_high=[('If it comes to it, I\'ll give whatever it takes to keep you safe.', 'Если придётся, я отдам всё, чтобы ты остался цел.')],
          defeat=[('Ha... not my best day...', 'Ха... не лучший мой день...')]),
      stories=[('Himeno gave her right eye to the Ghost Devil for its power. She jokes about it more than anyone should.',
                'Химэно отдала правый глаз демону-призраку за его силу. Шутит об этом она чаще, чем стоило бы.'),
               ('Behind the jokes she remembers every partner she has lost, by name.',
                'За шутками она помнит каждого потерянного напарника — по имени.')])

    C('shikamaru', 'naruto', 3, 'male', 'support', 'shadow', ['ninja', 'leaf_village', 'nara', 'strategist'], 'lazy', 0x505868,
      ['shikamaru_shadow_bind'], ['shikamaru_strategist'],
      name=('Shikamaru Nara', 'Шикамару Нара'),
      bio=('A genius tactician of the Hidden Leaf who finds everything troublesome, yet sees ten moves ahead and binds enemies with his shadow.',
           'Гениальный тактик Скрытого Листа, которому всё лень, но который видит на десять ходов вперёд и сковывает врагов своей тенью.'),
      dialogue=dict(
          greeting=[('Ugh, what a drag... Fine, I\'m here.', 'Эх, вот морока... Ладно, я тут.'),
                    ('Let me guess. You need a plan.', 'Дай угадаю. Тебе нужен план.')],
          battle_start=[('Alright. Let\'s make this quick and clever.', 'Ладно. Сделаем быстро и с умом.')],
          victory=[('As expected. Can I nap now?', 'Как и рассчитывал. Можно теперь вздремнуть?')],
          hurt=[('That wasn\'t in the plan.', 'Этого в плане не было.')],
          idle=[('Clouds are nice. They don\'t have missions.', 'Облака хорошие. У них нет заданий.'),
                ('Want to play shogi? ...Never mind, too much effort.', 'Сыграем в сёги? ...Хотя нет, слишком лень.')],
          night=[('Shadows are longer at night. Useful.', 'Ночью тени длиннее. Полезно.')],
          owner_low_health=[('Retreat. I\'ll hold them with my shadow.', 'Отступай. Я удержу их тенью.')],
          new_dimension=[('New rules, new map. Give me a minute to think.', 'Новые правила, новая карта. Дай подумать минуту.')],
          gift=[('Oh. Thanks. Didn\'t expect that.', 'О. Спасибо. Не ожидал.')],
          gift_loved=[('Huh. You actually figured out what I like. Impressive.', 'Хм. Ты правда понял, что мне нравится. Впечатляет.')],
          recall=[('Finally. Cloud watching time.', 'Наконец-то. Время смотреть на облака.')],
          bond_up=[('You\'re less troublesome than most people.', 'С тобой меньше мороки, чем с большинством.')],
          talk_low=[('Don\'t expect me to be enthusiastic.', 'Только не жди от меня энтузиазма.')],
          talk_mid=[('Being lazy and being careless aren\'t the same thing.', 'Лень и беспечность — разные вещи.')],
          talk_high=[('I\'d never admit it out loud, but I\'d fight for you without a plan.', 'Вслух не признаюсь, но за тебя я бы дрался и без плана.')],
          defeat=[('Should have... thought of that...', 'Надо было... это предусмотреть...')]),
      stories=[('Shikamaru\'s test scores were terrible because filling in answers was a drag. His actual intelligence is another story.',
                'Оценки у Шикамару были ужасные — писать ответы было лень. С настоящим умом у него всё в порядке.'),
               ('He claims he wants a boring life. Still, he keeps volunteering for the dangerous jobs.',
                'Он говорит, что хочет скучной жизни. И всё равно вызывается на опасные задания.')])

    C('rock_lee', 'naruto', 3, 'male', 'warrior', 'none', ['ninja', 'leaf_village', 'taijutsu'], 'passionate', 0x30A040,
      ['lee_leaf_hurricane', 'lee_primary_lotus'], speed=0.34, kb=0.1, magic_bias=0.1,
      name=('Rock Lee', 'Рок Ли'),
      bio=('A ninja who cannot use ninjutsu or genjutsu and became strong through taijutsu and relentless, joyful hard work.',
           'Ниндзя, не способный к ниндзюцу и гендзюцу, который стал сильным благодаря тайдзюцу и упорному, радостному труду.'),
      dialogue=dict(
          greeting=[('Good morning! Let\'s run a hundred laps to celebrate!', 'Доброе утро! Отпразднуем сотней кругов!'),
                    ('My youth is burning brightly today!', 'Моя юность сегодня пылает ярко!')],
          battle_start=[('Hard work beats talent! Let me prove it!', 'Труд побеждает талант! Позволь доказать!')],
          victory=[('Victory! Now five hundred push-ups!', 'Победа! А теперь пятьсот отжиманий!')],
          hurt=[('Pain is just training in disguise!', 'Боль — это просто замаскированная тренировка!')],
          idle=[('If I can\'t do it a hundred times, I\'ll do it a thousand!', 'Не получится сто раз — сделаю тысячу!'),
                ('Have you tried training with weights on your legs?', 'А ты пробовал тренироваться с утяжелителями на ногах?')],
          night=[('Night training is excellent for the spirit!', 'Ночная тренировка отлично закаляет дух!')],
          owner_low_health=[('I will protect you with my life!', 'Я защищу тебя ценой жизни!')],
          new_dimension=[('A new place to train! Amazing!', 'Новое место для тренировок! Потрясающе!')],
          gift=[('Thank you! I will treasure it!', 'Спасибо! Буду беречь!')],
          gift_loved=[('Such kindness! My tears of youth are flowing!', 'Какая доброта! Слёзы юности текут сами!')],
          recall=[('I\'ll use this time to train!', 'Использую это время для тренировки!')],
          bond_up=[('You are a true rival and a true friend!', 'Ты настоящий соперник и настоящий друг!')],
          talk_low=[('Let\'s become stronger together!', 'Давай становиться сильнее вместе!')],
          talk_mid=[('People said I could never be a ninja. I just kept going.', 'Мне говорили, что я никогда не стану ниндзя. А я просто не останавливался.')],
          talk_high=[('For you, I would open every gate there is!', 'Ради тебя я открою все врата до одних!')],
          defeat=[('I... will get back up... one more time...', 'Я... поднимусь... ещё раз...')]),
      stories=[('Lee was told he had no talent for ninjutsu. He decided that meant he would simply train harder than anyone.',
                'Ли сказали, что у него нет таланта к ниндзюцу. Он решил, что значит, будет просто тренироваться больше всех.'),
               ('He sets himself punishments for failure — laps, push-ups — and somehow enjoys every one of them.',
                'Он назначает себе наказания за неудачи — круги, отжимания — и почему-то наслаждается каждым.')])

    C('levi', 'attack_on_titan', 3, 'male', 'swordsman', 'steel', ['soldier', 'survey_corps', 'captain'], 'stern', 0x6A7A5A,
      ['levi_odm_spin', 'levi_precise_cut'], speed=0.36, scale=0.92,
      name=('Levi Ackerman', 'Леви Аккерман'),
      bio=('A captain of the Survey Corps, short in stature and frighteningly fast with twin blades. He also demands a very clean base.',
           'Капитан Разведкорпуса, невысокий и пугающе быстрый с двумя клинками. А ещё требует, чтобы база была идеально чистой.'),
      dialogue=dict(
          greeting=[('You\'re late. Let\'s move.', 'Опаздываешь. Выдвигаемся.'),
                    ('This place is filthy. We clean after the mission.', 'Здесь грязно. После задания — уборка.')],
          battle_start=[('Don\'t hesitate. Cut and move.', 'Не колебаться. Режь и двигайся.')],
          victory=[('Done. Clean your blades.', 'Готово. Почисти клинки.')],
          hurt=[('Tch. Sloppy.', 'Тц. Неаккуратно.')],
          idle=[('Tea would be good right now.', 'Сейчас бы чаю.'),
                ('Dust. Everywhere. Unbelievable.', 'Пыль. Везде. Невероятно.')],
          night=[('Stay sharp. Night is when people get careless.', 'Не расслабляйся. Ночью люди становятся беспечными.')],
          owner_low_health=[('Get back. I\'ll handle it.', 'Назад. Я разберусь.')],
          new_dimension=[('New ground. Scout first, regret later.', 'Новая местность. Сначала разведка, сожаления потом.')],
          gift=[('...Fine. Thank you.', '...Ладно. Спасибо.')],
          gift_loved=[('Good tea leaves. You\'ve got taste.', 'Хорошая заварка. У тебя есть вкус.')],
          recall=[('Understood. I\'ll be cleaning.', 'Понял. Пойду убираться.')],
          bond_up=[('You don\'t give up. I respect that.', 'Ты не сдаёшься. Уважаю.')],
          talk_low=[('Talk less. Train more.', 'Меньше слов. Больше тренировок.')],
          talk_mid=[('No one knows how a choice will turn out. Choose the one you won\'t regret.', 'Никто не знает, чем обернётся выбор. Выбирай тот, о котором не пожалеешь.')],
          talk_high=[('I\'ve lost too many people. I won\'t lose you.', 'Я потерял слишком многих. Тебя не потеряю.')],
          defeat=[('Tch... not yet...', 'Тц... ещё рано...')]),
      stories=[('Levi grew up in an underground city and learned to survive before he learned to trust.',
                'Леви вырос в подземном городе и научился выживать раньше, чем доверять.'),
               ('His obsession with cleanliness is half habit, half a way to keep control when everything else is chaos.',
                'Его одержимость чистотой — наполовину привычка, наполовину способ сохранить контроль посреди хаоса.')])

    # ================================================================== 4 STARS
    C('kishibe', 'chainsaw_man', 4, 'male', 'assassin', 'none', ['devil_hunter', 'public_safety', 'veteran', 'teacher'], 'gruff', 0x505050,
      ['kishibe_knife_flurry', 'kishibe_veteran_counter'], ['kishibe_hardened'], speed=0.33, kb=0.2, magic_bias=0.2,
      name=('Kishibe', 'Кисибэ'),
      bio=('The strongest veteran devil hunter of Public Safety: a heavy drinker, a merciless trainer and very hard to kill.',
           'Сильнейший ветеран-охотник Общественной безопасности: много пьёт, тренирует безжалостно и почти неубиваем.'),
      dialogue=dict(
          greeting=[('You again. Fine. Try not to bore me.', 'Опять ты. Ладно. Постарайся не нагнать скуку.'),
                    ('Got anything to drink?', 'Выпить есть?')],
          battle_start=[('Think like the enemy. Then do something stranger.', 'Думай как враг. А потом сделай что-нибудь страннее.')],
          victory=[('Passable.', 'Сойдёт.')],
          hurt=[('Heh. Been worse.', 'Хе. Бывало хуже.')],
          idle=[('The ones who survive are the ones who are a little crazy.', 'Выживают те, у кого чуть-чуть не все дома.'),
                ('My liver hates me.', 'Моя печень меня ненавидит.')],
          night=[('Night\'s when the smart devils hunt.', 'Ночью охотятся умные демоны.')],
          owner_low_health=[('Back off and breathe. I\'ll take over.', 'Отойди и отдышись. Я подменю.')],
          new_dimension=[('Weird place. Good. Weird keeps you awake.', 'Странное место. Хорошо. Странное не даёт заснуть.')],
          gift=[('Hm. Thanks.', 'Хм. Спасибо.')],
          gift_loved=[('Good stuff. Don\'t tell my doctor.', 'Хорошая вещь. Врачу не говори.')],
          recall=[('Wake me if something interesting happens.', 'Разбуди, если будет что-то интересное.')],
          bond_up=[('You\'re still alive. That\'s the best compliment I give.', 'Ты всё ещё жив. Это лучший комплимент от меня.')],
          talk_low=[('Don\'t make friends with me. Everyone I like dies.', 'Не дружи со мной. Все, кто мне нравится, умирают.')],
          talk_mid=[('I keep training kids so fewer of them end up as names on a list.', 'Я продолжаю учить молодёжь, чтобы меньше из них стали именами в списке.')],
          talk_high=[('Outlive me, got it? That\'s an order from your teacher.', 'Переживи меня, понял? Это приказ учителя.')],
          defeat=[('Getting old... huh...', 'Старею... хех...')]),
      stories=[('Kishibe has outlived almost every partner he ever had. He trains rookies harshly so they will not join that list.',
                'Кисибэ пережил почти всех своих напарников. Новичков он гоняет жёстко, чтобы они не пополнили этот список.'),
               ('He claims not to care about anyone. He still remembers which of his students liked which drink.',
                'Он говорит, что ему ни до кого нет дела. Но помнит, какой напиток любил каждый его ученик.')])

    C('gaara', 'naruto', 4, 'male', 'guardian', 'sand', ['ninja', 'sand_village', 'jinchuriki', 'kazekage'], 'quiet', 0xD8B070,
      ['gaara_sand_shuriken', 'gaara_sand_coffin', 'gaara_sand_shield'], kb=0.5, magic_bias=2.5, speed=0.28,
      name=('Gaara', 'Гаара'),
      bio=('A ninja of the Hidden Sand who controls sand that guards him on its own. Once feared and alone, he chose to protect others.',
           'Ниндзя Скрытого Песка, управляющий песком, который сам его защищает. Когда-то одинокий и внушавший страх, он выбрал защищать других.'),
      dialogue=dict(
          greeting=[('I am here. My sand will protect you.', 'Я здесь. Мой песок защитит тебя.'),
                    ('Good. You came back safely.', 'Хорошо. Ты вернулся невредимым.')],
          battle_start=[('Stand behind the sand.', 'Встань за песок.')],
          victory=[('It is over. No one was lost.', 'Всё кончено. Никого не потеряли.')],
          hurt=[('The sand was too slow.', 'Песок не успел.')],
          idle=[('I used to not sleep at all. Now I sometimes do.', 'Раньше я не спал вовсе. Теперь иногда сплю.'),
                ('This land has good, fine sand.', 'В этих краях хороший, мелкий песок.')],
          night=[('The moon is calm tonight.', 'Луна сегодня спокойна.')],
          owner_low_health=[('Stay inside the shield. I will not let them reach you.', 'Оставайся внутри щита. Я не дам им добраться до тебя.')],
          new_dimension=[('An unknown land. I will walk ahead.', 'Неизвестная земля. Я пойду первым.')],
          gift=[('...Thank you. I am still learning how to accept gifts.', '...Спасибо. Я всё ещё учусь принимать подарки.')],
          gift_loved=[('This makes me... happy. I think that is the word.', 'Мне от этого... радостно. Кажется, это так называется.')],
          recall=[('Call me when you need me.', 'Позови, когда буду нужен.')],
          bond_up=[('You are a precious person to me.', 'Ты дорогой мне человек.')],
          talk_low=[('I am not good with words.', 'Я плохо умею говорить.')],
          talk_mid=[('Someone once showed me that bonds make you stronger than hatred.', 'Однажды мне показали, что узы делают сильнее, чем ненависть.')],
          talk_high=[('I protect my village. You are part of it now.', 'Я защищаю свою деревню. Теперь ты её часть.')],
          defeat=[('The sand... is quiet...', 'Песок... затих...')]),
      stories=[('As a child Gaara was avoided by everyone. The sand that protected him also kept every friend away.',
                'В детстве Гаару сторонились все. Песок, который его защищал, отгонял и всех друзей.'),
               ('Meeting someone who understood loneliness changed him. Now he uses the same sand to shield others.',
                'Встреча с тем, кто понимал одиночество, изменила его. Теперь тем же песком он защищает других.')])

    C('nobara', 'jujutsu_kaisen', 4, 'female', 'marksman', 'cursed_energy', ['jujutsu_sorcerer', 'student'], 'bold', 0xC06040,
      ['nobara_nail_shot', 'nobara_hairpin_burst', 'nobara_resonance'], magic_bias=1.6, speed=0.31,
      name=('Nobara Kugisaki', 'Нобара Кугисаки'),
      bio=('A first-year jujutsu sorcerer from the countryside who fights with a hammer, nails and a straw doll — and with plenty of attitude.',
           'Первокурсница-маг из провинции, сражающаяся молотком, гвоздями и соломенной куклой — и с изрядным характером.'),
      dialogue=dict(
          greeting=[('Finally! I was getting bored.', 'Наконец-то! Я уже заскучала.'),
                    ('Let\'s get this done and then go shopping.', 'Разберёмся с этим — и по магазинам.')],
          battle_start=[('Hold still. This won\'t take long.', 'Не дёргайся. Это быстро.')],
          victory=[('Nailed it. Literally.', 'Пригвоздила. В прямом смысле.')],
          hurt=[('Hey! Watch the face!', 'Эй! Только не по лицу!')],
          idle=[('Is there a decent clothing store in this world?', 'В этом мире есть приличный магазин одежды?'),
                ('I didn\'t leave my village to be ordinary.', 'Я уехала из деревни не для того, чтобы быть обычной.')],
          night=[('Curses love the dark. So do I, apparently.', 'Проклятия любят темноту. Похоже, я тоже.')],
          owner_low_health=[('Don\'t you dare go down! I\'ll cover you!', 'Даже не думай падать! Прикрою!')],
          new_dimension=[('Ugh, this place has zero style.', 'Фу, тут вообще никакого стиля.')],
          gift=[('Ooh, not bad. You\'ve got some taste.', 'О, неплохо. Вкус у тебя есть.')],
          gift_loved=[('Okay, this is actually perfect. Thank you!', 'Так, это правда идеально. Спасибо!')],
          recall=[('Fine, I\'ll go fix my hair.', 'Ладно, пойду поправлю причёску.')],
          bond_up=[('You\'re alright. I\'d let you carry my shopping bags.', 'Ты нормальный. Даже доверю тебе нести мои пакеты.')],
          talk_low=[('Don\'t underestimate me just because I\'m new.', 'Не недооценивай меня из-за того, что я новенькая.')],
          talk_mid=[('I\'m me, no matter where I am. That\'s my rule.', 'Я — это я, где бы ни была. Это моё правило.')],
          talk_high=[('Whatever we\'re up against, I\'ve got your back. Always.', 'С чем бы мы ни столкнулись — я прикрою. Всегда.')],
          defeat=[('Not... like this... my hair...', 'Не... так... моя причёска...')]),
      stories=[('Nobara left her small village for the city to become a sorcerer and to live by her own rules.',
                'Нобара уехала из маленькой деревни в город, чтобы стать магом и жить по своим правилам.'),
               ('Her technique links a straw doll to an enemy: what happens to one, happens to the other.',
                'Её техника связывает соломенную куклу с врагом: что происходит с одним, происходит и с другим.')])

    C('noelle', 'black_clover', 4, 'female', 'mage', 'water', ['magic_knight', 'black_bulls', 'royal'], 'proud', 0x40A8E0,
      ['noelle_sea_dragon', 'noelle_water_dome'], ['noelle_royal_pride'], speed=0.3,
      name=('Noelle Silva', 'Ноэль Сильва'),
      bio=('A royal Magic Knight of the Black Bulls with immense water magic she once could not control. Proud, stubborn and kinder than she admits.',
           'Аристократка, рыцарь-маг Чёрных Быков с огромной водной магией, которую когда-то не могла контролировать. Гордая, упрямая и добрее, чем признаёт.'),
      dialogue=dict(
          greeting=[('Hmph. It\'s not like I was waiting for you.', 'Хмф. Я тебя вовсе не ждала.'),
                    ('A royal is here. You may be grateful.', 'С тобой особа королевской крови. Можешь быть благодарен.')],
          battle_start=[('Watch closely. This is royal magic!', 'Смотри внимательно. Это королевская магия!')],
          victory=[('Of course we won. I was here.', 'Конечно, мы победили. Ведь я здесь.')],
          hurt=[('H-how dare you!', 'К-как ты смеешь!')],
          idle=[('My aim is much better now. Don\'t bring up the past.', 'Я теперь целюсь гораздо лучше. Не напоминай о прошлом.'),
                ('These boots are not made for dirt.', 'Эти сапоги не для грязи.')],
          night=[('The stars are... pretty. Don\'t look at me like that.', 'Звёзды... красивые. Не смотри на меня так.')],
          owner_low_health=[('Get inside the water dome, quickly!', 'Быстро внутрь водяного купола!')],
          new_dimension=[('This place is beneath a royal. But I\'ll manage.', 'Это место недостойно особы королевской крови. Но я справлюсь.')],
          gift=[('W-well, I suppose I\'ll accept it.', 'Н-ну, пожалуй, приму.')],
          gift_loved=[('It\'s... lovely. Thank you. Really.', 'Это... прелестно. Спасибо. Правда.')],
          recall=[('Don\'t keep me waiting too long.', 'Не заставляй меня долго ждать.')],
          bond_up=[('You believed in me when my magic went everywhere. I won\'t forget.', 'Ты верил в меня, когда моя магия летела куда попало. Я не забуду.')],
          talk_low=[('Don\'t get too familiar.', 'Не забывайся.')],
          talk_mid=[('My family called me a failure. I\'m proving them wrong, one spell at a time.', 'Семья звала меня неудачницей. Я доказываю обратное — заклинание за заклинанием.')],
          talk_high=[('You\'re important to me. There. I said it. Don\'t make it weird.', 'Ты мне дорог. Вот. Сказала. Только не делай из этого событие.')],
          defeat=[('This is... humiliating...', 'Это... унизительно...')]),
      stories=[('Noelle grew up in a royal house that looked down on her because she could not control her magic.',
                'Ноэль выросла в королевском доме, где на неё смотрели свысока, потому что она не могла управлять своей магией.'),
               ('Among the rowdy Black Bulls she found people who laughed with her instead of at her.',
                'Среди буйных Чёрных Быков она нашла тех, кто смеётся вместе с ней, а не над ней.')])

    C('tanjiro', 'demon_slayer', 4, 'male', 'swordsman', 'water', ['demon_slayer_corps', 'swordsman', 'protagonist'], 'kind', 0x3070C0,
      ['tanjiro_water_wheel', 'tanjiro_constant_flux'], ultimate='tanjiro_hinokami', speed=0.33, kb=0.2,
      name=('Tanjiro Kamado', 'Танджиро Камадо'),
      bio=('A kind-hearted demon slayer with a keen sense of smell who uses Water Breathing and his family\'s fire dance to protect people.',
           'Добросердечный истребитель демонов с острым нюхом, использующий Дыхание воды и огненный танец своей семьи, чтобы защищать людей.'),
      dialogue=dict(
          greeting=[('Good morning! I can smell breakfast somewhere.', 'Доброе утро! Где-то пахнет завтраком.'),
                    ('I\'m ready! Let\'s do our best today!', 'Я готов! Постараемся сегодня изо всех сил!')],
          battle_start=[('Total concentration... Water Breathing!', 'Полная концентрация... Дыхание воды!')],
          victory=[('Everyone\'s safe. Thank goodness.', 'Все в безопасности. Слава богу.')],
          hurt=[('I\'m the eldest — I can endure this!', 'Я старший — я выдержу!')],
          idle=[('I wonder if my sister is resting well.', 'Интересно, хорошо ли отдыхает моя сестра.'),
                ('Smells like rain is coming.', 'Пахнет дождём.')],
          night=[('Demons come out at night. Stay close to me.', 'Ночью выходят демоны. Держись рядом.')],
          owner_low_health=[('Hold on! I won\'t let anyone else get hurt!', 'Держись! Я больше никому не дам пострадать!')],
          new_dimension=[('So many new smells... stay alert.', 'Столько новых запахов... будь начеку.')],
          gift=[('Thank you so much! You\'re very kind.', 'Большое спасибо! Ты очень добр.')],
          gift_loved=[('This reminds me of home. Thank you.', 'Это напоминает мне о доме. Спасибо.')],
          recall=[('I\'ll train while I wait!', 'Пока жду — потренируюсь!')],
          bond_up=[('You smell like someone I can trust.', 'От тебя пахнет человеком, которому можно доверять.')],
          talk_low=[('Nice to meet you! I\'ll work hard!', 'Рад знакомству! Буду стараться!')],
          talk_mid=[('Even demons were human once. I try to remember that.', 'Даже демоны когда-то были людьми. Я стараюсь об этом помнить.')],
          talk_high=[('You\'re like family to me now. I\'ll protect you no matter what.', 'Ты теперь мне как семья. Я защищу тебя, что бы ни случилось.')],
          ultimate=[('Hinokami Kagura!', 'Хиноками Кагура!')],
          defeat=[('I can\'t... give up... yet...', 'Я не могу... сдаться... пока...')]),
      stories=[('Tanjiro sold charcoal in the mountains before tragedy struck his family. He still carries their warmth with him.',
                'Танджиро продавал уголь в горах, пока на его семью не обрушилась беда. Он до сих пор несёт с собой их тепло.'),
               ('His nose can smell emotions — fear, lies, sadness — which makes him gentle even with enemies.',
                'Его нюх различает чувства — страх, ложь, печаль, — поэтому он мягок даже с врагами.')])
