"""The six v1 characters plus the hidden astral spirit. Dialogue lines are original, written for this mod."""
import os
from common import write, lang, DATA, NS

DIALOGUE_EVENTS = ['greeting', 'battle_start', 'victory', 'hurt', 'night', 'idle', 'owner_low_health', 'new_dimension', 'gift',
                   'gift_loved', 'recall', 'bond_up', 'talk_low', 'talk_mid', 'talk_high', 'transform', 'ultimate', 'combo', 'defeat']

CHARS = []

# 1.1.0 power hierarchy: level-1 base health / damage by rarity (2..6 stars)
HEALTH_BASE = {2: 20, 3: 30, 4: 45, 5: 65, 6: 90}
DAMAGE_BASE = {2: 3, 3: 5, 4: 7, 5: 10, 6: 14}
DEFENSE_BASE = {2: 1, 3: 1.5, 4: 2, 5: 3, 6: 4}
# combat-class multipliers (health, physical damage, defense, magic as a fraction of the damage base)
CLASS_MULT = {
    'berserker': (1.00, 1.10, 0.8, 0.10),
    'warrior':   (1.05, 1.00, 1.0, 0.30),
    'swordsman': (1.00, 1.05, 1.1, 0.10),
    'assassin':  (0.85, 1.15, 0.8, 0.45),
    'mage':      (0.85, 0.75, 0.8, 0.70),
    'summoner':  (0.85, 0.70, 0.8, 0.60),
    'guardian':  (1.30, 0.75, 1.6, 0.20),
    'marksman':  (0.85, 0.95, 0.8, 0.40),
    'support':   (0.95, 0.65, 1.0, 0.55),
    'healer':    (0.90, 0.55, 0.9, 0.60),
}
# (6-star L100 with max awakening, form and final boost stays under the vanilla 1024 max-health cap)
HEALTH_GROWTH, DAMAGE_GROWTH, DEFENSE_GROWTH, MAGIC_GROWTH = 0.045, 0.045, 0.04, 0.045


def balance(data):
    """Overrides health / attack / defense / magic from the rarity x class table; speed and knockback stay per character."""
    if data.get('hidden'):
        return
    r, cls = data['rarity'], data['combat_class']
    hm, am, dm, mm = CLASS_MULT[cls]
    hp = round(HEALTH_BASE[r] * hm, 1)
    atk = round(DAMAGE_BASE[r] * am, 2)
    df = round(DEFENSE_BASE[r] * dm, 2)
    mag = round(DAMAGE_BASE[r] * mm * data.pop('magic_bias', 1.0), 2)
    b = data.setdefault('base_stats', {})
    b.update(health=hp, attack=atk, defense=df, magic=mag)
    b.setdefault('speed', 0.3)
    g = data.setdefault('growth', {})
    g.update(health=round(hp * HEALTH_GROWTH, 3), attack=round(atk * DAMAGE_GROWTH, 3), defense=round(df * DEFENSE_GROWTH, 3),
             magic=round(mag * MAGIC_GROWTH, 3), speed=0)


def character(cid, data, en, ru):
    """en/ru: dict(name, bio, dialogue{event:[lines]}, stories[...], costumes{}, forms{})"""
    dlg_en, dlg_ru = en.get('dialogue', {}), ru.get('dialogue', {})
    counts = {}
    for ev, lines in dlg_en.items():
        ru_lines = dlg_ru.get(ev, [])
        if len(ru_lines) != len(lines):
            raise SystemExit(f'{cid}: dialogue {ev} en/ru count mismatch')
        counts[ev] = len(lines)
        for i, (le, lr) in enumerate(zip(lines, ru_lines)):
            lang(f'dialogue.{NS}.{cid}.{ev}.{i}', le, lr)
    data['dialogue'] = counts
    balance(data)
    data['stories'] = len(en.get('stories', []))
    for i, (se, sr) in enumerate(zip(en.get('stories', []), ru.get('stories', [])), 1):
        lang(f'character.{NS}.{cid}.story.{i}', se, sr)
    lang(f'character.{NS}.{cid}.name', en['name'], ru['name'])
    lang(f'character.{NS}.{cid}.bio', en['bio'], ru['bio'])
    for k in en.get('forms', {}):
        lang(f'character.{NS}.{cid}.form.{k}', en['forms'][k], ru['forms'][k])
    for k in en.get('costumes', {}):
        lang(f'character.{NS}.{cid}.costume.{k}', en['costumes'][k], ru['costumes'][k])
    lang(f'entity.{NS}.companion.{cid}', en['name'], ru['name'])
    write(os.path.join(DATA, 'gacha_characters', cid + '.json'), data)
    CHARS.append(cid)


def gen():
    # ================================================================== DENJI
    character('denji', dict(
        name='Denji', anime='chainsaw_man', rarity=5, gender='male', combat_class='berserker', element='blood',
        tags=['devil_hunter', 'hybrid', 'demon', 'protagonist'], personality='reckless', color=0xE8862E, role='combat',
        base_stats=dict(health=38, attack=7, defense=2, speed=0.32, magic=1, knockback_resistance=0.1),
        growth=dict(health=2.2, attack=0.32, defense=0.1, speed=0, magic=0.02),
        abilities=['denji_chainsaw_flurry', 'denji_chainsaw_spin', 'denji_chainsaw_dash', 'denji_blood_regen', 'denji_power_combo'],
        passives=['denji_blood_hunger'], ultimate='denji_rampage',
        forms=[dict(id='base'),
               dict(id='hybrid', model='animegacha:geo/character/denji_hybrid.geo.json', texture='animegacha:textures/entity/character/denji_hybrid.png',
                    duration=600, cooldown=2400, stat_multipliers=dict(attack=1.5, health=1.3, speed=1.15, defense=1.2),
                    abilities=['denji_chainsaw_flurry', 'denji_chainsaw_spin', 'denji_chainsaw_dash'], particle='minecraft:lava', aura_color=0xFF7A1A,
                    animation_suffix='')],
        costumes=[dict(id='default'), dict(id='hunter_suit', texture='animegacha:textures/entity/character/denji_hunter_suit.png', model='animegacha:geo/character/denji_hunter_suit.geo.json', shard_cost=20, required_bond=3)],
        inheritance=[dict(ability='denji_chainsaw_flurry', bond=3, character_level=20, player_level=15, rank='D'),
                     dict(ability='denji_blood_regen', bond=6, character_level=40, player_level=30, rank='C', quest='animegacha:inherit_denji')],
        gifts=dict(liked=['minecraft:bread', 'minecraft:cookie', 'minecraft:honey_bottle'], loved=['minecraft:cake', 'minecraft:golden_apple']),
        scale=1.0, obtain=dict(gacha=True)),
        dict(name='Denji', bio='A devil hunter with a chainsaw devil for a heart. Pulling his starter cord turns him into a roaring hybrid. He fights for simple dreams: food, a bed, a good life.',
             forms=dict(base='Human', hybrid='Chainsaw Hybrid'), costumes=dict(default='Casual', hunter_suit='Hunter Suit'),
             dialogue=dict(
                 greeting=['Yo! Got any food? ...Kidding. Mostly.', 'Alright, boss, where are we cutting today?', 'Denji, reporting for duty. Is there a lunch break?'],
                 battle_start=['Time to rev it up!', 'Get over here so I can saw you!'],
                 victory=['Easy! Do I get a bonus for that?', 'Haha, that was kinda fun.'],
                 hurt=['Ow, ow, OW!', 'That\'s gonna leave a mark... nah, it\'ll heal.'],
                 night=['It\'s dark... perfect time for a midnight snack.', 'Zombies come out at night. I hate zombies.'],
                 idle=['Think there\'s bread in this world?', 'If I had a jam toast right now, I\'d be the happiest guy alive.', 'Hey, wanna race? Loser buys food.'],
                 owner_low_health=['Hey! Don\'t you die on me, I still need my paycheck!', 'Step back, I\'ll take the hits!'],
                 new_dimension=['Whoa. This place looks like a bad dream. Cool.'],
                 gift=['Food! You\'re a real one.', 'Thanks! I\'ll eat it later... or now.'],
                 gift_loved=['A WHOLE cake?! I\'d follow you anywhere for this!'],
                 recall=['Break time? Sweet.'],
                 bond_up=['You know... you\'re alright. Like, really alright.', 'Feels kinda nice having someone who doesn\'t just use me.'],
                 talk_low=['What? I\'m busy thinking about food.', 'You\'re the boss now? Okay, as long as I get fed.'],
                 talk_mid=['You ever think about what a normal life is like? I do. A lot.', 'You\'re not bad at this hero stuff.'],
                 talk_high=['If it\'s you, I\'d rev up even without the paycheck. Don\'t tell anyone.', 'Let\'s keep doing this. Together. Got it?'],
                 transform=['VRRRRRMMM!'],
                 ultimate=['Let\'s go all out! RIP AND TEAR!'],
                 combo=['Power! Now! Hit \'em together!'],
                 defeat=['Ugh... gonna need... a lot of blood...']),
             stories=['Denji once lived only to pay off a debt. Now, every morning with real breakfast still feels like a small miracle to him.',
                      'He admits he does not really understand big ideals. He just knows he wants the people near him to keep eating, sleeping and laughing.',
                      'Denji says your world is weird, but it has bread, beds and a boss who does not treat him like a tool. That is enough to fight for.',
                      'In a rare quiet moment he says: "Before, I just wanted stuff. Now I kinda want this, too. You, the team, the dumb adventures."']),
        dict(name='Денджи', bio='Охотник на демонов, у которого вместо сердца — демон-бензопила. Дёрнув за шнур, он становится рычащим гибридом. Сражается ради простых мечт: еды, кровати и нормальной жизни.',
             forms=dict(base='Человек', hybrid='Гибрид-бензопила'), costumes=dict(default='Повседневный', hunter_suit='Костюм охотника'),
             dialogue=dict(
                 greeting=['Йо! Еда есть? ...Шучу. Почти.', 'Ну что, босс, кого сегодня пилим?', 'Денджи прибыл. А обед по расписанию будет?'],
                 battle_start=['Пора завести мотор!', 'Иди сюда, я тебя распилю!'],
                 victory=['Легкотня! Премию дадут?', 'Ха-ха, а было даже весело.'],
                 hurt=['Ай, ай, АЙ!', 'Останется шрам... не, заживёт.'],
                 night=['Темно... самое время для ночного перекуса.', 'Ночью лезут зомби. Терпеть не могу зомби.'],
                 idle=['Как думаешь, в этом мире есть хлеб?', 'Будь у меня сейчас тост с джемом — я был бы самым счастливым.', 'Слушай, наперегонки? Проигравший платит за еду.'],
                 owner_low_health=['Эй! Не вздумай помирать, мне ещё зарплату получать!', 'Отойди, я приму удар!'],
                 new_dimension=['Ого. Похоже на страшный сон. Круто.'],
                 gift=['Еда! Ты нормальный человек.', 'Спасибо! Потом съем... или сейчас.'],
                 gift_loved=['ЦЕЛЫЙ торт?! За такое я за тобой хоть куда!'],
                 recall=['Перерыв? Отлично.'],
                 bond_up=['Знаешь... а ты ничего. Реально ничего.', 'Приятно, когда тебя не просто используют.'],
                 talk_low=['Чего? Я тут о еде думаю.', 'Ты теперь начальник? Ладно, если кормить будешь.'],
                 talk_mid=['Ты когда-нибудь думал, какая она — нормальная жизнь? Я — часто.', 'А ты неплохо справляешься с этими геройскими делами.'],
                 talk_high=['Ради тебя я заведусь и без зарплаты. Только никому не говори.', 'Давай и дальше так. Вместе. Договорились?'],
                 transform=['ВРРРРРММ!'],
                 ultimate=['Выкладываемся на полную! В клочья!'],
                 combo=['Пауэр! Сейчас! Бьём вместе!'],
                 defeat=['Уф... мне нужно... много крови...']),
             stories=['Когда-то Денджи жил только ради выплаты долга. Теперь каждое утро с настоящим завтраком кажется ему маленьким чудом.',
                      'Он признаётся, что не очень понимает высокие идеалы. Он просто хочет, чтобы те, кто рядом, ели, спали и смеялись.',
                      'Денджи говорит, что твой мир странный, но тут есть хлеб, кровать и босс, который не считает его инструментом. За это стоит драться.',
                      'В редкую тихую минуту он говорит: «Раньше я просто хотел всякого. А теперь хочу и вот этого тоже. Тебя, команду, наши дурацкие приключения».']))

    # ================================================================== POWER
    character('power', dict(
        name='Power', anime='chainsaw_man', rarity=4, gender='female', combat_class='warrior', element='blood', magic_bias=1.9,
        tags=['devil_hunter', 'fiend', 'demon'], personality='arrogant', color=0xC8202A, role='combat',
        base_stats=dict(health=32, attack=6, defense=2, speed=0.31, magic=4),
        growth=dict(health=1.8, attack=0.27, defense=0.08, speed=0, magic=0.18),
        abilities=['power_blood_hammer', 'power_blood_spears', 'power_blood_burst', 'power_blood_frenzy', 'power_denji_combo'],
        passives=['power_fiend_pride'], ultimate='power_blood_rain',
        forms=[dict(id='base')],
        costumes=[dict(id='default'), dict(id='hunter_suit', texture='animegacha:textures/entity/character/power_hunter_suit.png', model='animegacha:geo/character/power_hunter_suit.geo.json', shard_cost=15, required_bond=3)],
        inheritance=[dict(ability='power_blood_spears', bond=3, character_level=20, player_level=15, rank='D')],
        gifts=dict(liked=['minecraft:cooked_beef', 'minecraft:cooked_porkchop', 'minecraft:cooked_chicken'], loved=['minecraft:golden_carrot', 'minecraft:rabbit_stew']),
        scale=0.95, obtain=dict(gacha=True)),
        dict(name='Power', bio='A blood fiend with a huge ego and a short attention span. She shapes her own blood into hammers, spears and spikes, and insists she is the greatest at everything.',
             costumes=dict(default='Casual', hunter_suit='Hunter Suit'),
             dialogue=dict(
                 greeting=['Kneel! The great Power has arrived!', 'You summoned me? Wise. I am the best choice.', 'Hmph. Bring meat next time.'],
                 battle_start=['Bow before the Blood Fiend!', 'I will crush you myself! Mostly myself!'],
                 victory=['Ha! Witness my absolute victory!', 'That was all me. Write it down.'],
                 hurt=['How DARE you!', 'That did not hurt! ...It hurt a little.'],
                 night=['The night belongs to fiends. And to me.', 'If a ghost shows up, you go first.'],
                 idle=['I am bored. Entertain me, human.', 'I hid a vegetable in your inventory. Do not look.', 'Where is the cat? There should be a cat.'],
                 owner_low_health=['Do not die! Who would praise me then?!', 'Stay behind Power! I am the shield now!'],
                 new_dimension=['A new territory! I claim it in the name of Power!'],
                 gift=['Meat! You are learning your place.', 'Acceptable tribute.'],
                 gift_loved=['This tribute is... worthy! You may stand beside me!'],
                 recall=['Fine, I will rest. Because I want to.'],
                 bond_up=['You are... tolerable. Very tolerable.', 'I suppose I can call you a minion. A favourite minion.'],
                 talk_low=['Why are you talking to me? Bring meat.', 'I do not do small talk. I do big talk.'],
                 talk_mid=['You are not as boring as other humans. Do not let it go to your head.', 'If anyone bullies you, tell Power.'],
                 talk_high=['You are my buddy. My second-best buddy. Okay, maybe first.', 'Stay with me, and nothing will scare us. Not even bath day.'],
                 transform=['Behold my true power!'],
                 ultimate=['Let it rain blood! BWAHAHA!'],
                 combo=['Denji! Follow the great Power\'s lead!'],
                 defeat=['This... is a tactical retreat...']),
             stories=['Power claims she has never lost a fight. When asked about the times she ran away, she calls them "strategic victories".',
                      'She keeps a list of everyone who praised her. Your name is on it, written in big letters, with three exclamation marks.',
                      'Late at night she admits that she likes having a place to come back to, even if she would never say it in daylight.',
                      'Power quietly gives you the last piece of meat. "Do not get used to it," she says, looking away. "...Buddy."']),
        dict(name='Пауэр', bio='Демон крови с огромным самомнением и короткой концентрацией внимания. Превращает собственную кровь в молоты, копья и шипы и уверяет, что она лучшая во всём.',
             costumes=dict(default='Повседневный', hunter_suit='Костюм охотника'),
             dialogue=dict(
                 greeting=['На колени! Великая Пауэр прибыла!', 'Призвал меня? Мудро. Я — лучший выбор.', 'Хмф. В следующий раз неси мясо.'],
                 battle_start=['Склонитесь перед Демоном Крови!', 'Я сама вас раздавлю! Ну, почти сама!'],
                 victory=['Ха! Узрите мою абсолютную победу!', 'Это всё я. Запиши.'],
                 hurt=['Да как ты СМЕЕШЬ!', 'Мне не больно! ...Чуть-чуть больно.'],
                 night=['Ночь принадлежит демонам. И мне.', 'Если появится призрак — ты идёшь первым.'],
                 idle=['Мне скучно. Развлеки меня, человек.', 'Я спрятала овощ в твоём инвентаре. Не смотри.', 'Где кот? Тут должен быть кот.'],
                 owner_low_health=['Не умирай! Кто тогда будет меня хвалить?!', 'За спину Пауэр! Теперь я щит!'],
                 new_dimension=['Новая территория! Объявляю её владениями Пауэр!'],
                 gift=['Мясо! Ты начинаешь понимать своё место.', 'Приемлемая дань.'],
                 gift_loved=['Эта дань... достойна! Можешь стоять рядом со мной!'],
                 recall=['Ладно, отдохну. Потому что сама хочу.'],
                 bond_up=['Ты... терпим. Очень терпим.', 'Пожалуй, назову тебя прислужником. Любимым прислужником.'],
                 talk_low=['Зачем ты со мной говоришь? Неси мясо.', 'Я не веду светских бесед. Я веду великие беседы.'],
                 talk_mid=['Ты не такой скучный, как другие люди. Только не зазнавайся.', 'Если кто-то тебя обидит — скажи Пауэр.'],
                 talk_high=['Ты мой приятель. Второй лучший. Ладно, может, первый.', 'Держись рядом, и нам ничего не страшно. Даже день купания.'],
                 transform=['Узрите мою истинную силу!'],
                 ultimate=['Да прольётся кровавый дождь! БУА-ХА-ХА!'],
                 combo=['Денджи! Следуй за великой Пауэр!'],
                 defeat=['Это... тактическое отступление...']),
             stories=['Пауэр утверждает, что никогда не проигрывала. Случаи, когда она убегала, она называет «стратегическими победами».',
                      'Она ведёт список всех, кто её хвалил. Твоё имя там написано крупными буквами и с тремя восклицательными знаками.',
                      'Поздно ночью она признаётся, что ей нравится иметь место, куда можно вернуться, — хотя днём она бы ни за что так не сказала.',
                      'Пауэр молча отдаёт тебе последний кусок мяса. «Не привыкай», — говорит она, отворачиваясь. — «...Приятель».']))

    # ================================================================== KAKASHI
    character('kakashi', dict(
        name='Kakashi Hatake', anime='naruto', rarity=5, gender='male', combat_class='assassin', element='lightning', magic_bias=1.4,
        tags=['ninja', 'leaf_village', 'teacher', 'sharingan'], personality='calm', color=0x8FD8FF, role='combat',
        base_stats=dict(health=32, attack=6.5, defense=2.5, speed=0.34, magic=6),
        growth=dict(health=1.8, attack=0.28, defense=0.1, speed=0, magic=0.25),
        abilities=['kakashi_raikiri', 'kakashi_shadow_clone', 'kakashi_body_flicker', 'kakashi_substitution'],
        passives=['kakashi_copy_eye'], ultimate='kakashi_kamui',
        forms=[dict(id='base')],
        costumes=[dict(id='default'), dict(id='anbu', texture='animegacha:textures/entity/character/kakashi_anbu.png', model='animegacha:geo/character/kakashi_anbu.geo.json', shard_cost=25, required_bond=5)],
        inheritance=[dict(ability='kakashi_body_flicker', bond=2, character_level=15, player_level=10, rank='D'),
                     dict(ability='kakashi_raikiri', bond=5, character_level=35, player_level=30, rank='C', quest='animegacha:inherit_kakashi')],
        gifts=dict(liked=['minecraft:book', 'minecraft:writable_book', 'minecraft:cooked_salmon'], loved=['minecraft:enchanted_book']),
        scale=1.0, obtain=dict(gacha=True)),
        dict(name='Kakashi Hatake', bio='The Copy Ninja: a laid-back jonin who is always late, always reading, and always several moves ahead. His lightning blade and copy eye make him a deadly assassin.',
             costumes=dict(default='Jonin Vest', anbu='Anbu Uniform'),
             dialogue=dict(
                 greeting=['Yo. Sorry I\'m late, I got lost on the road of life.', 'Hm? Oh, you called. Let\'s get this done quickly.', 'Ready when you are. Mostly ready.'],
                 battle_start=['Stay sharp. Watch their movements.', 'Let\'s see what they\'ve got.'],
                 victory=['Not bad. Teamwork matters.', 'That\'s that. Back to my book.'],
                 hurt=['Careless of me.', 'Hm. They\'re better than they look.'],
                 night=['Nights like this are good for keeping watch.', 'Don\'t wander off in the dark. That\'s a rule.'],
                 idle=['This next chapter is getting good...', 'Patience is also a ninja skill.', 'I\'ll keep an eye out. Literally.'],
                 owner_low_health=['Fall back. I\'ll cover you.', 'Don\'t be reckless. A ninja who abandons a comrade is worse than scum.'],
                 new_dimension=['A strange place. Let\'s not split up.'],
                 gift=['Oh? For me? Thank you.', 'I\'ll put it to good use.'],
                 gift_loved=['A new book... you really know how to win me over.'],
                 recall=['Taking a break. Call me if anything happens.'],
                 bond_up=['You\'re growing on me. Don\'t tell the others.', 'I trust you to watch my back.'],
                 talk_low=['Hm? Ask me after this chapter.', 'Keep training. Effort never lies.'],
                 talk_mid=['A good leader thinks of the team first. You\'re learning.', 'People who break the rules are scum, but those who abandon friends are worse.'],
                 talk_high=['I\'ve lost a lot of comrades. I don\'t intend to lose you.', 'You remind me why I keep going. Thank you.'],
                 transform=['Let\'s get serious.'],
                 ultimate=['Kamui!'],
                 combo=['Together, now.'],
                 defeat=['Looks like... I overdid it...']),
             stories=['Kakashi is always late. When he is asked why, the stories get stranger each time — but he always shows up when it matters.',
                      'He once believed rules mattered more than people. A friend taught him otherwise, and he has carried that lesson ever since.',
                      'Kakashi admits that teaching is harder than fighting. Watching people he cares about grow is the reward he never expected.',
                      'He closes his book and says: "My precious people are few. Lucky for you, you made the list."']),
        dict(name='Какаши Хатаке', bio='Ниндзя-копировщик: расслабленный джонин, который всегда опаздывает, всегда читает и всегда на несколько ходов впереди. Клинок молнии и копирующий глаз делают его смертоносным убийцей.',
             costumes=dict(default='Жилет джонина', anbu='Форма АНБУ'),
             dialogue=dict(
                 greeting=['Йо. Прости за опоздание, заблудился на дороге жизни.', 'Хм? А, ты звал. Давай быстро закончим.', 'Готов, когда ты готов. Почти готов.'],
                 battle_start=['Не расслабляйся. Следи за их движениями.', 'Посмотрим, на что они способны.'],
                 victory=['Неплохо. Командная работа — главное.', 'Вот и всё. Вернусь к книге.'],
                 hurt=['Беспечно с моей стороны.', 'Хм. Они сильнее, чем кажутся.'],
                 night=['В такие ночи хорошо нести дозор.', 'Не уходи в темноту один. Это правило.'],
                 idle=['Следующая глава становится интересной...', 'Терпение — тоже навык ниндзя.', 'Я присмотрю. Буквально.'],
                 owner_low_health=['Отступай. Я прикрою.', 'Не геройствуй. Тот, кто бросает товарища, хуже мусора.'],
                 new_dimension=['Странное место. Давай не разделяться.'],
                 gift=['О? Мне? Спасибо.', 'Найду этому хорошее применение.'],
                 gift_loved=['Новая книга... ты знаешь, как меня подкупить.'],
                 recall=['Беру перерыв. Зови, если что.'],
                 bond_up=['Ты мне всё больше нравишься. Только не говори остальным.', 'Доверяю тебе свою спину.'],
                 talk_low=['Хм? Спроси после этой главы.', 'Тренируйся. Усилия не врут.'],
                 talk_mid=['Хороший лидер сначала думает о команде. Ты учишься.', 'Нарушившие правила — мусор, но бросившие друзей — хуже мусора.'],
                 talk_high=['Я потерял многих товарищей. Тебя терять не собираюсь.', 'Ты напоминаешь мне, ради чего я иду дальше. Спасибо.'],
                 transform=['Пора стать серьёзнее.'],
                 ultimate=['Камуи!'],
                 combo=['Вместе, сейчас.'],
                 defeat=['Похоже... я перестарался...']),
             stories=['Какаши всегда опаздывает. На вопрос «почему» истории каждый раз всё страннее — но он всегда появляется, когда это действительно важно.',
                      'Когда-то он верил, что правила важнее людей. Друг научил его обратному, и этот урок он несёт до сих пор.',
                      'Какаши признаётся, что учить труднее, чем сражаться. Видеть, как растут дорогие ему люди, — награда, которой он не ждал.',
                      'Он закрывает книгу и говорит: «Дорогих мне людей немного. Тебе повезло — ты в этом списке».']))

    # ================================================================== ITACHI
    character('itachi', dict(
        name='Itachi Uchiha', anime='naruto', rarity=6, gender='male', combat_class='mage', element='fire',
        tags=['ninja', 'uchiha', 'sharingan', 'antagonist', 'genjutsu'], personality='quiet', color=0xD02030, role='combat',
        base_stats=dict(health=34, attack=6, defense=2.5, speed=0.33, magic=9),
        growth=dict(health=1.9, attack=0.26, defense=0.1, speed=0, magic=0.4),
        abilities=['itachi_fireball', 'itachi_genjutsu', 'itachi_amaterasu', 'itachi_crow_clone'],
        passives=['itachi_prodigy'], ultimate='itachi_susanoo',
        forms=[dict(id='base'),
               dict(id='susanoo', model='animegacha:geo/character/itachi_susanoo.geo.json', texture='animegacha:textures/entity/character/itachi_susanoo.png',
                    duration=500, cooldown=3000, stat_multipliers=dict(defense=2.0, attack=1.35, health=1.4, speed=0.9), required_awakening=0,
                    particle='minecraft:dragon_breath', aura_color=0xD03040)],
        costumes=[dict(id='default'), dict(id='anbu', texture='animegacha:textures/entity/character/itachi_anbu.png', model='animegacha:geo/character/itachi_anbu.geo.json', shard_cost=30, required_bond=5)],
        inheritance=[dict(ability='itachi_fireball', bond=3, character_level=20, player_level=20, rank='D'),
                     dict(ability='itachi_amaterasu', bond=7, character_level=55, player_level=50, rank='B', awakening=2, quest='animegacha:inherit_itachi')],
        gifts=dict(liked=['minecraft:sweet_berries', 'minecraft:melon_slice'], loved=['minecraft:pumpkin_pie', 'minecraft:cookie']),
        scale=1.0, obtain=dict(gacha=True)),
        dict(name='Itachi Uchiha', bio='A prodigy of the Uchiha clan whose calm hides a heavy burden. Master of fire, illusions and black flames; his Susanoo shields him like a spectral fortress.',
             forms=dict(base='Base', susanoo='Susanoo'), costumes=dict(default='Cloak', anbu='Anbu Uniform'),
             dialogue=dict(
                 greeting=['You called. I am here.', 'Let us proceed carefully.', 'I will lend you my strength.'],
                 battle_start=['Do not look into their eyes... or mine.', 'This will end quickly.'],
                 victory=['It is over.', 'Unnecessary bloodshed is not my wish.'],
                 hurt=['A minor wound.', 'I underestimated them.'],
                 night=['The night is quiet. Use it to rest.', 'Even in darkness, you can see if you know where to look.'],
                 idle=['Strength alone does not make one wise.', 'Do you have something you wish to protect?', 'The wind is changing.'],
                 owner_low_health=['Step back. Let me handle this.', 'Your life matters more than this fight.'],
                 new_dimension=['A different world. Stay close.'],
                 gift=['Thank you. This is kind.', 'I will accept it.'],
                 gift_loved=['...Dango would be better. But this is close. Thank you.'],
                 recall=['I will wait.'],
                 bond_up=['You are more perceptive than you seem.', 'I am glad our paths crossed.'],
                 talk_low=['Words are not always necessary.', 'Observe before you act.'],
                 talk_mid=['People live bound by what they believe to be true.', 'Do not carry everything alone.'],
                 talk_high=['If I can protect what you treasure, that is enough for me.', 'Thank you for trusting me. That is not something I take lightly.'],
                 transform=['Susanoo.'],
                 ultimate=['Let this be the end.'],
                 combo=['Now.'],
                 defeat=['Forgive me...']),
             stories=['Itachi rarely talks about his past. When he does, he speaks of duty, of choices no one should have to make, and of a younger brother.',
                      'He enjoys simple things: sweets, quiet tea, a calm evening. He says peace is precious because it is fragile.',
                      'Itachi tells you that strength is not about how many enemies you defeat, but about what you choose to protect.',
                      'He looks at the sky and says: "In this world I can choose differently. Let us make it a gentler one, together."']),
        dict(name='Итачи Учиха', bio='Гений клана Учиха, за спокойствием которого скрыта тяжёлая ноша. Мастер огня, иллюзий и чёрного пламени; Сусаноо защищает его, словно призрачная крепость.',
             forms=dict(base='Обычная', susanoo='Сусаноо'), costumes=dict(default='Плащ', anbu='Форма АНБУ'),
             dialogue=dict(
                 greeting=['Ты звал. Я здесь.', 'Будем действовать осторожно.', 'Я одолжу тебе свою силу.'],
                 battle_start=['Не смотри им в глаза... и мне тоже.', 'Это закончится быстро.'],
                 victory=['Всё кончено.', 'Лишнее кровопролитие — не моё желание.'],
                 hurt=['Пустяковая рана.', 'Я их недооценил.'],
                 night=['Ночь тиха. Используй её для отдыха.', 'Даже во тьме можно видеть, если знать, куда смотреть.'],
                 idle=['Одна лишь сила не делает мудрым.', 'Есть ли у тебя то, что ты хочешь защитить?', 'Ветер меняется.'],
                 owner_low_health=['Отойди. Я разберусь.', 'Твоя жизнь важнее этой битвы.'],
                 new_dimension=['Другой мир. Держись рядом.'],
                 gift=['Спасибо. Это мило.', 'Я приму это.'],
                 gift_loved=['...Данго было бы лучше. Но это близко. Спасибо.'],
                 recall=['Я подожду.'],
                 bond_up=['Ты проницательнее, чем кажешься.', 'Я рад, что наши пути пересеклись.'],
                 talk_low=['Слова не всегда нужны.', 'Наблюдай, прежде чем действовать.'],
                 talk_mid=['Люди живут, связанные тем, что считают правдой.', 'Не неси всё в одиночку.'],
                 talk_high=['Если я смогу защитить то, что тебе дорого, — мне этого достаточно.', 'Спасибо за доверие. Я не отношусь к нему легкомысленно.'],
                 transform=['Сусаноо.'],
                 ultimate=['Пусть это будет конец.'],
                 combo=['Сейчас.'],
                 defeat=['Прости...']),
             stories=['Итачи редко говорит о прошлом. А когда говорит — о долге, о выборе, который никто не должен делать, и о младшем брате.',
                      'Он любит простые вещи: сладости, тихий чай, спокойный вечер. Говорит, что мир ценен, потому что хрупок.',
                      'Итачи говорит, что сила измеряется не числом побеждённых врагов, а тем, что ты решаешь защищать.',
                      'Он смотрит на небо: «В этом мире я могу выбрать иначе. Давай сделаем его чуть добрее — вместе».']))

    # ================================================================== GUTS
    character('guts', dict(
        name='Guts', anime='berserk', rarity=5, gender='male', combat_class='swordsman', element='steel',
        tags=['swordsman', 'mercenary', 'berserker', 'demon_hunter'], personality='stoic', color=0xA0A4B4, role='combat',
        base_stats=dict(health=44, attack=8, defense=4, speed=0.29, magic=0, knockback_resistance=0.6),
        growth=dict(health=2.6, attack=0.34, defense=0.16, speed=0, magic=0),
        abilities=['guts_heavy_slash', 'guts_whirlwind', 'guts_cannon_arm', 'guts_rage'],
        passives=['guts_iron_will'], ultimate='guts_berserker_armor',
        forms=[dict(id='base'),
               dict(id='berserker', model='animegacha:geo/character/guts_berserker.geo.json', texture='animegacha:textures/entity/character/guts_berserker.png',
                    duration=500, cooldown=3000, stat_multipliers=dict(attack=1.6, defense=1.5, speed=1.15, health=1.2),
                    particle='minecraft:smoke', aura_color=0x2A2A30)],
        costumes=[dict(id='default'), dict(id='hawk', texture='animegacha:textures/entity/character/guts_hawk.png', model='animegacha:geo/character/guts_hawk.geo.json', shard_cost=25, required_bond=5)],
        inheritance=[dict(ability='guts_rage', bond=3, character_level=20, player_level=20, rank='D'),
                     dict(ability='guts_heavy_slash', bond=6, character_level=40, player_level=35, rank='C', stat='STR', stat_value=25, quest='animegacha:inherit_guts')],
        gifts=dict(liked=['minecraft:cooked_beef', 'minecraft:bread'], loved=['minecraft:iron_ingot', 'minecraft:netherite_scrap']),
        scale=1.08, obtain=dict(gacha=True)),
        dict(name='Guts', bio='The Black Swordsman. A mercenary who survived a lifetime of battles through sheer will, carrying a sword too big to be called a sword. When pushed to the limit, the Berserker Armor awakens.',
             forms=dict(base='Black Swordsman', berserker='Berserker Armor'), costumes=dict(default='Black Swordsman', hawk='Band of the Hawk'),
             dialogue=dict(
                 greeting=['...You need a sword? Fine.', 'Let\'s move.', 'Stay out of my swing.'],
                 battle_start=['Come on, then.', 'I\'ll cut through all of you.'],
                 victory=['Hmph. Still breathing.', 'Next.'],
                 hurt=['Tch. Not enough to stop me.', 'Pain just means I\'m alive.'],
                 night=['Nights are when the worst things crawl out. Keep your guard up.', 'I don\'t sleep much. I\'ll keep watch.'],
                 idle=['The sword needs sharpening.', 'Don\'t get comfortable.', 'Hm.'],
                 owner_low_health=['Get behind me. Now.', 'Don\'t you dare give up.'],
                 new_dimension=['Another hell. I\'ve seen worse.'],
                 gift=['...Thanks.', 'Useful. I\'ll take it.'],
                 gift_loved=['Good steel. You know what matters.'],
                 recall=['I\'ll be around.'],
                 bond_up=['You\'re not half bad.', 'It\'s been a while since I fought next to someone I trust.'],
                 talk_low=['What do you want?', 'Talk less. Train more.'],
                 talk_mid=['Struggle. That\'s all any of us can do.', 'If you fall, get back up. That\'s it.'],
                 talk_high=['I used to think I only needed the sword. Guess I was wrong.', 'I\'ll keep swinging. For the ones next to me. For you, too.'],
                 transform=['RRAAAGH!'],
                 ultimate=['Let the beast out!'],
                 combo=['Now! Together!'],
                 defeat=['Not... yet...']),
             stories=['Guts has fought since he was a child. He says he does not remember the first battle, only that he swore never to stop.',
                      'He does not trust easily. Once, he had comrades he would have died for. He still carries that weight.',
                      'Guts admits that the armor frightens him more than any enemy: it is easy to lose yourself to rage.',
                      'He hands you a whetstone and says: "Keep your blade sharp and your people close. That\'s all I know."']),
        dict(name='Гатс', bio='Чёрный Мечник. Наёмник, переживший бесчисленные битвы одной лишь волей, с мечом, слишком огромным, чтобы называться мечом. На пределе пробуждается Доспех Берсерка.',
             forms=dict(base='Чёрный Мечник', berserker='Доспех Берсерка'), costumes=dict(default='Чёрный Мечник', hawk='Отряд Ястреба'),
             dialogue=dict(
                 greeting=['...Нужен меч? Ладно.', 'Двигаем.', 'Не попадайся под замах.'],
                 battle_start=['Ну, давайте.', 'Прорублюсь через вас всех.'],
                 victory=['Хмф. Ещё дышу.', 'Следующий.'],
                 hurt=['Тц. Этого мало, чтобы меня остановить.', 'Боль значит, что я жив.'],
                 night=['Ночью выползает самое худшее. Будь начеку.', 'Я мало сплю. Посторожу.'],
                 idle=['Меч надо наточить.', 'Не расслабляйся.', 'Хм.'],
                 owner_low_health=['За меня. Живо.', 'Не смей сдаваться.'],
                 new_dimension=['Очередной ад. Видал и похуже.'],
                 gift=['...Спасибо.', 'Пригодится. Возьму.'],
                 gift_loved=['Хорошая сталь. Ты знаешь, что важно.'],
                 recall=['Буду неподалёку.'],
                 bond_up=['А ты ничего.', 'Давно я не сражался рядом с тем, кому доверяю.'],
                 talk_low=['Чего тебе?', 'Меньше болтай. Больше тренируйся.'],
                 talk_mid=['Бороться. Это всё, что нам остаётся.', 'Упал — вставай. Вот и всё.'],
                 talk_high=['Раньше я думал, что мне нужен только меч. Похоже, ошибался.', 'Я буду махать мечом дальше. За тех, кто рядом. И за тебя.'],
                 transform=['РРАААГХ!'],
                 ultimate=['Выпущу зверя!'],
                 combo=['Сейчас! Вместе!'],
                 defeat=['Ещё... не конец...']),
             stories=['Гатс сражается с детства. Он не помнит первую битву — только то, что поклялся никогда не останавливаться.',
                      'Он нелегко доверяет. Когда-то у него были товарищи, за которых он бы умер. Он до сих пор несёт этот груз.',
                      'Гатс признаётся, что доспех пугает его больше любого врага: слишком легко потерять себя в ярости.',
                      'Он протягивает тебе точильный камень: «Держи клинок острым, а своих — рядом. Это всё, что я знаю».']))

    # ================================================================== ASTA
    character('asta', dict(
        name='Asta', anime='black_clover', rarity=5, gender='male', combat_class='swordsman', element='antimagic',
        tags=['magic_knight', 'black_bulls', 'antimagic', 'protagonist', 'devil_host'], personality='energetic', color=0x303030, role='combat',
        base_stats=dict(health=38, attack=7, defense=3, speed=0.34, magic=0, knockback_resistance=0.2),
        growth=dict(health=2.1, attack=0.3, defense=0.12, speed=0, magic=0),
        abilities=['asta_antimagic_strike', 'asta_reflect', 'asta_power_slash', 'asta_air_dash'],
        passives=['asta_no_magic'], ultimate='asta_black_asta',
        forms=[dict(id='base'),
               dict(id='black', model='animegacha:geo/character/asta_black.geo.json', texture='animegacha:textures/entity/character/asta_black.png',
                    duration=500, cooldown=2400, stat_multipliers=dict(attack=1.5, speed=1.3, defense=1.2),
                    particle='minecraft:squid_ink', aura_color=0x101010)],
        costumes=[dict(id='default'), dict(id='black_bulls', texture='animegacha:textures/entity/character/asta_black_bulls.png', model='animegacha:geo/character/asta_black_bulls.geo.json', shard_cost=20, required_bond=3)],
        inheritance=[dict(ability='asta_air_dash', bond=2, character_level=15, player_level=10, rank='D'),
                     dict(ability='asta_antimagic_strike', bond=6, character_level=40, player_level=35, rank='C', quest='animegacha:inherit_asta')],
        gifts=dict(liked=['minecraft:baked_potato', 'minecraft:bread'], loved=['minecraft:golden_apple', 'minecraft:mushroom_stew']),
        scale=0.95, obtain=dict(gacha=True)),
        dict(name='Asta', bio='A boy born without magic in a world ruled by it, who trained his body until it could swing anti-magic swords. Loud, stubborn and impossible to discourage.',
             forms=dict(base='Base', black='Black Asta'), costumes=dict(default='Training Clothes', black_bulls='Black Bulls Robe'),
             dialogue=dict(
                 greeting=['YOSH! Let\'s do this!', 'I\'m ready! I\'m always ready!', 'Hey hey! What are we fighting today?!'],
                 battle_start=['I won\'t lose! Not to anyone!', 'My magic is never giving up!'],
                 victory=['YEAAAH! Did you see that?!', 'Another step closer to the top!'],
                 hurt=['That\'s nothing! I\'ve trained harder!', 'Ugh! Still standing!'],
                 night=['Night training! Five hundred more swings!', 'Even when it\'s dark, we keep going!'],
                 idle=['Push-ups! One! Two! Three!', 'I\'m gonna be the strongest someday!', 'Hey, wanna spar?'],
                 owner_low_health=['Hang in there! I\'ve got you!', 'You can\'t give up now! Neither of us can!'],
                 new_dimension=['Whoa! A whole new place to get stronger in!'],
                 gift=['Thank you! I\'ll train twice as hard!', 'Food! Awesome!'],
                 gift_loved=['This is the best! You\'re the best!'],
                 recall=['Okay! I\'ll train while I wait!'],
                 bond_up=['We\'re rivals AND friends now! That\'s the strongest combo!', 'I\'m really glad I met you!'],
                 talk_low=['Hey! I\'m Asta! Nice to meet you!', 'Do you train? You should train!'],
                 talk_mid=['People said I couldn\'t do anything without magic. I proved them wrong!', 'Being weak just means you have room to grow!'],
                 talk_high=['You never laughed at my dream. That means a lot. Seriously!', 'Let\'s both reach the top! Promise!'],
                 transform=['Black Asta! Let\'s GO!'],
                 ultimate=['Surpass your limits! Right here, right now!'],
                 combo=['Together! Let\'s go!'],
                 defeat=['I\'m... not... done...']),
             stories=['Asta grew up in a church on the edge of the kingdom. He trained every day, even when everyone told him it was pointless.',
                      'His swords came from a grimoire nobody else wanted. Asta says it suits him: the leftover who refused to be left behind.',
                      'He tells you that the strongest magic is never giving up. You are not sure it is magic, but you cannot argue with the results.',
                      'Asta grins: "When I reach the top, I\'m bringing you along. That\'s a promise between rivals!"']),
        dict(name='Аста', bio='Мальчик, родившийся без магии в мире, где правит магия, и натренировавший тело, чтобы владеть антимагическими мечами. Громкий, упрямый, и его невозможно сломить.',
             forms=dict(base='Обычная', black='Чёрный Аста'), costumes=dict(default='Тренировочная одежда', black_bulls='Мантия Чёрных Быков'),
             dialogue=dict(
                 greeting=['ЙОШ! Погнали!', 'Я готов! Я всегда готов!', 'Эй-эй! С кем сегодня деремся?!'],
                 battle_start=['Я не проиграю! Никому!', 'Моя магия — никогда не сдаваться!'],
                 victory=['ДААА! Видел?!', 'Ещё на шаг ближе к вершине!'],
                 hurt=['Это ерунда! Я тренировался больше!', 'Угх! Ещё стою!'],
                 night=['Ночная тренировка! Ещё пятьсот взмахов!', 'Даже в темноте — вперёд!'],
                 idle=['Отжимания! Раз! Два! Три!', 'Однажды я стану сильнейшим!', 'Эй, давай спарринг?'],
                 owner_low_health=['Держись! Я с тобой!', 'Нельзя сдаваться! Никому из нас!'],
                 new_dimension=['Ого! Целое новое место, чтобы стать сильнее!'],
                 gift=['Спасибо! Буду тренироваться вдвое больше!', 'Еда! Класс!'],
                 gift_loved=['Это лучшее! Ты лучший!'],
                 recall=['Ладно! Потренируюсь, пока жду!'],
                 bond_up=['Теперь мы и соперники, и друзья! Сильнейшее комбо!', 'Я правда рад, что мы встретились!'],
                 talk_low=['Привет! Я Аста! Приятно познакомиться!', 'Ты тренируешься? Тебе надо тренироваться!'],
                 talk_mid=['Говорили, что без магии я ничего не смогу. Я доказал обратное!', 'Быть слабым — значит иметь, куда расти!'],
                 talk_high=['Ты ни разу не смеялся над моей мечтой. Это очень много значит. Серьёзно!', 'Давай оба доберёмся до вершины! Обещаешь?'],
                 transform=['Чёрный Аста! ВПЕРЁД!'],
                 ultimate=['Превзойди свой предел! Здесь и сейчас!'],
                 combo=['Вместе! Погнали!'],
                 defeat=['Я... ещё... не всё...']),
             stories=['Аста вырос в церкви на окраине королевства. Он тренировался каждый день, даже когда все твердили, что это бессмысленно.',
                      'Его мечи достались из гримуара, который никому не был нужен. Аста говорит, что это ему подходит: остаток, который отказался остаться позади.',
                      'Он говорит тебе, что сильнейшая магия — никогда не сдаваться. Ты не уверен, что это магия, но с результатами не поспоришь.',
                      'Аста ухмыляется: «Когда я доберусь до вершины, возьму тебя с собой. Это обещание между соперниками!»']))

    # ================================================================== ASTRAL SPIRIT (hidden summon)
    character('astral_spirit', dict(
        name='Astral Spirit', anime='original', rarity=3, gender='none', combat_class='summoner', element='astral',
        tags=['summon'], personality='calm', color=0x9B6BFF, role='summon', hidden=True,
        base_stats=dict(health=20, attack=4, defense=1, speed=0.33, magic=3), growth=dict(health=1.2, attack=0.2, defense=0.05, speed=0, magic=0.1),
        abilities=['spirit_claw'], passives=[], forms=[dict(id='base')], costumes=[dict(id='default')], scale=0.8, obtain=dict(gacha=False)),
        dict(name='Astral Spirit', bio='A small spirit woven from astral light, summoned by players of the Summoner class.'),
        dict(name='Астральный дух', bio='Маленький дух из астрального света, призываемый игроками класса Призыватель.'))
