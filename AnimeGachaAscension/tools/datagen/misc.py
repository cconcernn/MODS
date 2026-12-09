"""Banners, quests, tags, recipes, loot tables, item/block models."""
import os
from common import write, lang, DATA, ASSETS, RES, NS

CHAR_QUEST_NAMES = {'denji': ('Denji', 'Денджи'), 'power': ('Power', 'Пауэр'), 'kakashi': ('Kakashi', 'Какаши'),
                    'itachi': ('Itachi', 'Итачи'), 'guts': ('Guts', 'Гатс'), 'asta': ('Asta', 'Аста')}


def banner(bid, data, en, ru):
    write(os.path.join(DATA, 'gacha_banners', bid + '.json'), data)
    lang(f'banner.{NS}.{bid}', en, ru)


def quest(qid, data, en, ru, en_desc, ru_desc):
    write(os.path.join(DATA, 'gacha_quests', qid + '.json'), data)
    lang(f'quest.{NS}.{qid}', en, ru)
    lang(f'quest.{NS}.{qid}.desc', en_desc, ru_desc)


def gen_banners():
    banner('standard', dict(featured='animegacha:itachi', pool=dict(all=True), featured_share=0.0, color=0x8A5CF6, order=0, category='standard'),
           'Astral Standard', 'Астральный стандартный')
    banner('chainsaw_man', dict(featured='animegacha:denji', pool=dict(anime=['chainsaw_man']), featured_share=0.5, color=0xE8862E, order=10),
           'Chainsaw Man', 'Человек-бензопила')
    banner('naruto', dict(featured='animegacha:kakashi', pool=dict(anime=['naruto']), featured_share=0.5, color=0xF08A24, order=11), 'Naruto', 'Наруто')
    banner('berserk', dict(featured='animegacha:guts', pool=dict(anime=['berserk']), featured_share=0.5, color=0xA0A4B4, order=12), 'Berserk', 'Берсерк')
    banner('black_clover', dict(featured='animegacha:asta', pool=dict(anime=['black_clover']), featured_share=0.5, color=0x3A7A3A, order=13), 'Black Clover', 'Чёрный клевер')
    banner('demons', dict(featured='animegacha:denji', pool=dict(tags=['demon', 'devil_host', 'fiend']), color=0xB0202A, order=30, category='theme'), 'Demons & Devils', 'Демоны и дьяволы')
    banner('swordsmen', dict(featured='animegacha:guts', pool=dict(classes=['swordsman']), color=0xC0C8E0, order=31, category='theme'), 'Masters of the Blade', 'Мастера клинка')
    banner('mages', dict(featured='animegacha:itachi', pool=dict(classes=['mage'], tags=['genjutsu', 'magic_knight']), color=0x9B6BFF, order=32, category='theme'), 'Mages & Sorcerers', 'Маги и чародеи')
    banner('antagonists', dict(featured='animegacha:itachi', pool=dict(tags=['antagonist']), color=0x8A1020, order=33, category='theme'), 'Antagonists', 'Антагонисты')
    banner('heroines', dict(featured='animegacha:power', pool=dict(all=True, gender='female'), color=0xF080B0, order=34, category='theme'), 'Heroines', 'Героини')
    # 1.1.0: same rates as every banner; its own pool is only 5-6 star, lower results come from the standard pool
    banner('legendary', dict(featured='animegacha:itachi', pool=dict(all=True, min_rarity=5), color=0xF2C94C, order=35, category='theme'),
           'Legendary Hall', 'Зал легенд')


def gen_quests():
    # ---- story / starter
    quest('astral_awakening', dict(category='story', order=0, objectives=[dict(type='reach_level', count=1)],
                                   rewards=dict(crystals=160, exp=50, random_character=[2, 3], items=[dict(item='animegacha:mana_potion', count=2)])),
          'Astral Awakening', 'Астральное пробуждение',
          'A strange star answered your call. Claim its gift — your first companion (a common or rare character) and Astral Crystals for one summon — then open the Codex (Y).',
          'Странная звезда откликнулась на твой зов. Забери её дар — первого компаньона (обычного или редкого) и Астральные кристаллы на один призыв — и открой Кодекс (Y).')
    quest('first_summon', dict(category='story', order=1, requirements=dict(quest='astral_awakening'), objectives=[dict(type='summon', count=1)],
                               rewards=dict(crystals=80, exp=80)),
          'First Summon', 'Первый призыв', 'Perform any summon on a banner.', 'Соверши любой призыв на баннере.')
    quest('assemble_party', dict(category='story', order=2, requirements=dict(quest='first_summon'), objectives=[dict(type='own_characters', count=3)],
                                 rewards=dict(crystals=100, exp=120, character_exp=300)),
          'Assemble a Party', 'Собери отряд', 'Own three different characters. Add them to your party in the Collection tab.',
          'Получи трёх разных персонажей. Добавь их в отряд во вкладке «Коллекция».')
    quest('first_hunt', dict(category='story', order=3, requirements=dict(quest='astral_awakening'), objectives=[dict(type='kill', target='any_hostile', count=15)],
                             rewards=dict(crystals=60, exp=150, stat_points=2)),
          'First Hunt', 'Первая охота', 'Defeat 15 hostile creatures from any mod.', 'Победи 15 враждебных существ из любого мода.')
    quest('class_awakening', dict(category='story', order=4, requirements=dict(quest='first_hunt'), objectives=[dict(type='reach_level', count=10)],
                                  rewards=dict(crystals=100, skill_points=2, items=[dict(item='animegacha:ascension_stone', count=1)])),
          'Class Awakening', 'Пробуждение класса', 'Reach level 10. Then choose your class in the Status tab.', 'Достигни 10 уровня. Затем выбери класс во вкладке «Статус».')
    quest('bond_of_trust', dict(category='story', order=5, requirements=dict(quest='assemble_party'), objectives=[dict(type='bond', target='any', count=3)],
                                rewards=dict(crystals=100, seals=1)),
          'Bond of Trust', 'Узы доверия', 'Reach bond level 3 with any companion (talk, gift, fight together).',
          'Достигни 3 уровня связи с любым компаньоном (общение, подарки, совместные бои).')
    quest('first_boss', dict(category='story', order=6, requirements=dict(level=20), objectives=[dict(type='kill', target='boss', count=1)],
                             rewards=dict(crystals=300, seals=2, exp=1000, items=[dict(item='animegacha:ascension_stone', count=3)])),
          'Giant Slayer', 'Убийца гигантов', 'Defeat any boss (vanilla or modded with the forge:bosses or animegacha:bosses tag).',
          'Победи любого босса (ванильного или из мода с тегом forge:bosses или animegacha:bosses).')

    # ---- exploration
    quest('explore_nether', dict(category='exploration', order=10, requirements=dict(level=5), objectives=[dict(type='visit_dimension', target='minecraft:the_nether', count=1)],
                                 rewards=dict(crystals=100, exp=300)),
          'Into the Nether', 'В Незер', 'Visit the Nether.', 'Посети Незер.')
    quest('explore_end', dict(category='exploration', order=11, requirements=dict(level=25), objectives=[dict(type='visit_dimension', target='minecraft:the_end', count=1)],
                              rewards=dict(crystals=250, exp=800, seals=1)),
          'Edge of the World', 'Край мира', 'Visit the End.', 'Посети Энд.')
    quest('world_walker', dict(category='exploration', order=12, requirements=dict(level=15), objectives=[dict(type='visited_dimensions', count=4)],
                               rewards=dict(crystals=300, seals=2, items=[dict(item='animegacha:ascension_stone', count=2)])),
          'World Walker', 'Странник миров', 'Visit four different dimensions (modded dimensions count).', 'Посети четыре разных измерения (измерения модов тоже считаются).')
    quest('structure_hunter', dict(category='exploration', order=13, requirements=dict(level=5), objectives=[dict(type='discover_structure', target='any', count=5)],
                                   rewards=dict(crystals=100, exp=400)),
          'Ruin Seeker', 'Искатель руин', 'Discover five structures of any kind (modded structures count).', 'Найди пять любых строений (строения модов тоже считаются).')

    # ---- bounties (repeatable, no forced daily logins: they simply reset after a cooldown)
    quest('bounty_hunt', dict(category='bounty', order=20, requirements=dict(level=3), repeatable=True, cooldown=24000,
                              objectives=[dict(type='kill', target='any_hostile', count=30)], rewards=dict(crystals=50, exp=200)),
          'Bounty: Monster Hunt', 'Награда: охота на монстров', 'Defeat 30 hostile creatures. Can be repeated after one in-game day.',
          'Победи 30 враждебных существ. Можно повторить через игровой день.')
    quest('bounty_elite', dict(category='bounty', order=21, requirements=dict(level=15), repeatable=True, cooldown=24000,
                               objectives=[dict(type='kill', target='elite', count=3)], rewards=dict(crystals=150, exp=500, active_shards=2, items=[dict(item='animegacha:ascension_stone', count=1)])),
          'Bounty: Elite Targets', 'Награда: элитные цели', 'Defeat 3 elite or boss creatures. Shards go to your active companions.',
          'Победи 3 элитных существ или боссов. Осколки получат активные компаньоны.')
    quest('bounty_boss', dict(category='bounty', order=22, requirements=dict(level=30), repeatable=True, cooldown=72000,
                              objectives=[dict(type='kill', target='boss', count=1)], rewards=dict(crystals=300, seals=2, exp=1500, items=[dict(item='animegacha:ascension_stone', count=2)])),
          'Bounty: Titan', 'Награда: титан', 'Defeat a boss. Can be repeated every three in-game days.', 'Победи босса. Можно повторять раз в три игровых дня.')
    quest('bounty_gems', dict(category='bounty', order=23, requirements=dict(level=10), repeatable=True, cooldown=24000,
                              objectives=[dict(type='collect', target='minecraft:diamond', count=3, consume=True)], rewards=dict(crystals=80, exp=300)),
          'Bounty: Gem Delivery', 'Награда: доставка самоцветов', 'Hand in 3 diamonds.', 'Сдай 3 алмаза.')
    quest('bounty_teamwork', dict(category='bounty', order=24, requirements=dict(quest='assemble_party'), repeatable=True, cooldown=24000,
                                  objectives=[dict(type='companion_kill', target='any', count=20)], rewards=dict(crystals=60, character_exp=600, bond=1)),
          'Bounty: Teamwork', 'Награда: командная работа', 'Your companions defeat 20 enemies.', 'Твои компаньоны побеждают 20 врагов.')

    # ---- rank trials
    trials = [('d', 'D', 10, [dict(type='kill', target='any_hostile', count=40)], 150),
              ('c', 'C', 20, [dict(type='kill', target='elite', count=3), dict(type='discover_structure', target='any', count=3)], 200),
              ('b', 'B', 30, [dict(type='kill', target='elite', count=8), dict(type='visit_dimension', target='minecraft:the_nether', count=1)], 250),
              ('a', 'A', 50, [dict(type='kill', target='boss', count=1), dict(type='kill', target='elite', count=10)], 300),
              ('s', 'S', 70, [dict(type='kill', target='boss', count=2), dict(type='kill_streak', count=10)], 350),
              ('ss', 'SS', 90, [dict(type='kill', target='boss', count=3), dict(type='character_level', target='any', count=60)], 350),
              ('sss', 'SSS', 100, [dict(type='kill', target='minecraft:ender_dragon', count=1), dict(type='kill', target='minecraft:wither', count=1)], 350)]
    for k, r, lvl, objs, cr in trials:
        quest(f'rank_trial_{k}', dict(category='rank_trial', order=40 + lvl, requirements=dict(level=lvl), objectives=objs,
                                      rewards=dict(rank=r, crystals=cr, stat_points=3, skill_points=1, items=[dict(item='animegacha:ascension_stone', count=2)])),
              f'Rank Trial: {r}', f'Испытание ранга: {r}', f'Prove yourself worthy of rank {r}. Requires level {lvl}.',
              f'Докажи, что достоин ранга {r}. Требуется {lvl} уровень.')

    # ---- class trials
    for cls, en, ru in [('swordsman', 'Swordsman', 'Мечника'), ('assassin', 'Assassin', 'Ассасина'), ('mage', 'Mage', 'Мага'),
                        ('summoner', 'Summoner', 'Призывателя'), ('guardian', 'Guardian', 'Стража'), ('berserker', 'Berserker', 'Берсерка')]:
        quest(f'class_trial_{cls}', dict(category='class', order=60, requirements=dict(level=20, **{'class': cls}),
                                         objectives=[dict(type='use_ability', target='any', count=40), dict(type='kill', target='any_hostile', count=50)],
                                         rewards=dict(skill_points=3, crystals=200)),
              f'{en} Trial', f'Испытание {ru}', 'Use your class abilities in battle to master your path.', 'Используй способности класса в бою, чтобы освоить свой путь.')

    # ---- inheritance trials + personal stories
    inh = {'denji': ('animegacha:denji', 5, [dict(type='companion_kill', target='animegacha:denji', count=40)]),
           'kakashi': ('animegacha:kakashi', 4, [dict(type='companion_kill', target='animegacha:kakashi', count=40), dict(type='kill', target='elite', count=3)]),
           'itachi': ('animegacha:itachi', 6, [dict(type='companion_kill', target='animegacha:itachi', count=60), dict(type='kill', target='boss', count=1)]),
           'guts': ('animegacha:guts', 5, [dict(type='companion_kill', target='animegacha:guts', count=50), dict(type='kill', target='elite', count=5)]),
           'asta': ('animegacha:asta', 5, [dict(type='companion_kill', target='animegacha:asta', count=40), dict(type='kill', target='#animegacha:magical', count=10)])}
    for cid, (rl, bond, objs) in inh.items():
        en, ru = CHAR_QUEST_NAMES[cid]
        quest(f'inherit_{cid}', dict(category='inheritance', order=80, requirements=dict(character=rl, bond=bond), objectives=objs,
                                     rewards=dict(exp=800, shards={rl: 5})),
              f'Inheritance Trial: {en}', f'Испытание наследия: {ru}', f'Fight alongside {en} to earn the right to learn their signature technique.',
              f'Сражайся вместе с персонажем {ru}, чтобы заслужить право изучить его фирменную технику.')
    for cid, (en, ru) in CHAR_QUEST_NAMES.items():
        rl = 'animegacha:' + cid
        quest(f'story_{cid}', dict(category='character', order=90, requirements=dict(character=rl, bond=2),
                                   objectives=[dict(type='companion_kill', target=rl, count=25), dict(type='bond', target=rl, count=4)],
                                   rewards=dict(shards={rl: 10}, bond=1, crystals=100)),
              f'Side Story: {en}', f'Личная история: {ru}', f'Spend time and fight together with {en} to learn more about them.',
              f'Проводи время и сражайся вместе с персонажем {ru}, чтобы узнать о нём больше.')


def gen_tags():
    t = os.path.join(DATA, 'tags', 'entity_types')
    write(os.path.join(t, 'bosses.json'), dict(replace=False, values=['minecraft:ender_dragon', 'minecraft:wither', 'minecraft:warden', 'minecraft:elder_guardian']))
    write(os.path.join(t, 'elites.json'), dict(replace=False, values=['minecraft:ravager', 'minecraft:evoker', 'minecraft:piglin_brute', 'minecraft:vindicator',
                                                                      'minecraft:wither_skeleton', 'minecraft:blaze', 'minecraft:ghast', 'minecraft:witch']))
    write(os.path.join(t, 'magical.json'), dict(replace=False, values=['minecraft:evoker', 'minecraft:illusioner', 'minecraft:witch', 'minecraft:vex', 'minecraft:blaze',
                                                                       'minecraft:ender_dragon', 'minecraft:wither', 'minecraft:shulker', 'minecraft:enderman', 'minecraft:allay']))
    write(os.path.join(t, 'no_rewards.json'), dict(replace=False, values=['animegacha:companion', 'minecraft:armor_stand']))
    write(os.path.join(t, 'reflectable_projectiles.json'), dict(replace=False, values=['minecraft:small_fireball', 'minecraft:fireball', 'minecraft:dragon_fireball',
                                                                                      'minecraft:wither_skull', 'minecraft:shulker_bullet', 'minecraft:llama_spit']))
    # forge:bosses (shared convention); listing vanilla bosses here is harmless and merges with other mods
    write(os.path.join(t, 'mini_bosses.json'), dict(replace=False, values=['minecraft:elder_guardian', 'minecraft:warden']))
    write(os.path.join(RES, 'data', 'forge', 'tags', 'entity_types', 'bosses.json'), dict(replace=False, values=['minecraft:ender_dragon', 'minecraft:wither']))


ITEMS = {
    'gacha_codex': ('Astral Codex', 'Астральный кодекс'),
    'astral_crystal': ('Astral Crystal', 'Астральный кристалл'),
    'character_exp_book': ('Character EXP Book', 'Книга опыта персонажа'),
    'greater_character_exp_book': ('Greater Character EXP Book', 'Большая книга опыта персонажа'),
    'mana_potion': ('Mana Potion', 'Зелье маны'),
    'stamina_tonic': ('Stamina Tonic', 'Тоник выносливости'),
    'revival_charm': ('Revival Charm', 'Амулет возрождения'),
    'skill_reset_scroll': ('Skill Reset Scroll', 'Свиток сброса навыков'),
    'ascension_stone': ('Ascension Stone', 'Камень вознесения'),
}


def gen_items():
    for iid, (en, ru) in ITEMS.items():
        lang(f'item.{NS}.{iid}', en, ru)
        write(os.path.join(ASSETS, 'models', 'item', iid + '.json'), dict(parent='minecraft:item/generated', textures=dict(layer0=f'{NS}:item/{iid}')))
    lang(f'block.{NS}.astral_altar', 'Astral Altar', 'Астральный алтарь')
    write(os.path.join(ASSETS, 'blockstates', 'astral_altar.json'), dict(variants={'': dict(model=f'{NS}:block/astral_altar')}))
    write(os.path.join(ASSETS, 'models', 'block', 'astral_altar.json'), dict(parent='minecraft:block/cube_bottom_top', textures=dict(
        top=f'{NS}:block/astral_altar_top', side=f'{NS}:block/astral_altar_side', bottom=f'{NS}:block/astral_altar_bottom', particle=f'{NS}:block/astral_altar_side')))
    write(os.path.join(ASSETS, 'models', 'item', 'astral_altar.json'), dict(parent=f'{NS}:block/astral_altar'))
    write(os.path.join(DATA, 'loot_tables', 'blocks', 'astral_altar.json'), dict(type='minecraft:block', pools=[dict(
        rolls=1, entries=[dict(type='minecraft:item', name=f'{NS}:astral_altar')], conditions=[dict(condition='minecraft:survives_explosion')])]))
    write(os.path.join(RES, 'data', 'minecraft', 'tags', 'blocks', 'mineable', 'pickaxe.json'), dict(replace=False, values=[f'{NS}:astral_altar']))

    r = os.path.join(DATA, 'recipes')
    write(os.path.join(r, 'astral_altar.json'), dict(type='minecraft:crafting_shaped', pattern=['ACA', 'OGO', 'OOO'],
                                                     key=dict(A=dict(item='minecraft:amethyst_shard'), C=dict(item='minecraft:end_crystal'),
                                                              O=dict(item='minecraft:crying_obsidian'), G=dict(item='minecraft:gold_block')),
                                                     result=dict(item=f'{NS}:astral_altar')))
    write(os.path.join(r, 'gacha_codex.json'), dict(type='minecraft:crafting_shapeless', ingredients=[dict(item='minecraft:book'), dict(item='minecraft:amethyst_shard')],
                                                    result=dict(item=f'{NS}:gacha_codex')))
    write(os.path.join(r, 'mana_potion.json'), dict(type='minecraft:crafting_shapeless', ingredients=[dict(item='minecraft:glass_bottle'), dict(item='minecraft:lapis_lazuli'),
                                                                                                     dict(item='minecraft:amethyst_shard')], result=dict(item=f'{NS}:mana_potion')))
    write(os.path.join(r, 'stamina_tonic.json'), dict(type='minecraft:crafting_shapeless', ingredients=[dict(item='minecraft:glass_bottle'), dict(item='minecraft:sugar'),
                                                                                                       dict(item='minecraft:honeycomb')], result=dict(item=f'{NS}:stamina_tonic')))
    write(os.path.join(r, 'revival_charm.json'), dict(type='minecraft:crafting_shaped', pattern=[' G ', 'GTG', ' A '],
                                                      key=dict(G=dict(item='minecraft:gold_ingot'), T=dict(item='minecraft:ghast_tear'), A=dict(item='minecraft:amethyst_shard')),
                                                      result=dict(item=f'{NS}:revival_charm')))
    write(os.path.join(r, 'skill_reset_scroll.json'), dict(type='minecraft:crafting_shapeless', ingredients=[dict(item='minecraft:paper'), dict(item='minecraft:diamond'),
                                                                                                            dict(item='minecraft:lapis_lazuli'), dict(item='minecraft:echo_shard')],
                                                           result=dict(item=f'{NS}:skill_reset_scroll')))
    write(os.path.join(r, 'character_exp_book.json'), dict(type='minecraft:crafting_shapeless', ingredients=[dict(item='minecraft:book'), dict(item='minecraft:experience_bottle'),
                                                                                                            dict(item='minecraft:lapis_lazuli')], result=dict(item=f'{NS}:character_exp_book')))
    write(os.path.join(r, 'ascension_stone.json'), dict(type='minecraft:crafting_shapeless', ingredients=[dict(item='minecraft:diamond'), dict(item='minecraft:amethyst_shard'),
                                                                                                         dict(item='minecraft:amethyst_shard'), dict(item='minecraft:lapis_lazuli')],
                                                        result=dict(item=f'{NS}:ascension_stone')))
    write(os.path.join(r, 'greater_character_exp_book.json'), dict(type='minecraft:crafting_shaped', pattern=['BBB', 'BDB', 'BBB'],
                                                                   key=dict(B=dict(item=f'{NS}:character_exp_book'), D=dict(item='minecraft:diamond')),
                                                                   result=dict(item=f'{NS}:greater_character_exp_book')))


def gen():
    gen_banners()
    gen_quests()
    gen_tags()
    gen_items()
