package com.animegacha.brain;

import java.util.Locale;

/**
 * Keyword intent parser used when no language model is configured (and as a safety net when a request fails).
 * Understands short commands in English and Russian; anything else is small talk.
 */
public final class OfflineBrain {
    private OfflineBrain() {}

    private static final String[][] RULES = {
            // order matters: the first matching rule wins
            {"stop", "хватит", "стоп", "отмен", "прекрати", "брось", "stop", "cancel", "quit", "enough"},
            {"mine", "шахт", "руд", "копа", "копай", "выкопа", "добуд", "пещер", "mine", "mining", "ore", "dig", "cave"},
            {"harvest", "урожай", "пожни", "собери пшен", "ферм", "грядк", "harvest", "crops", "farm"},
            {"find_food", "еда", "еду", "еды", "поесть", "покушать", "голод", "пожрать", "жрать", "мяс", "food", "hungry", "eat", "meat"},
            {"chop_wood", "дерев", "дров", "древесин", "бревн", "сруби", "руби", "wood", "chop", "logs", "lumber", "tree"},
            {"give_items", "отдай", "дай мне", "давай сюда", "что собрал", "покажи что", "give", "hand over", "hand me"},
            {"come", "ко мне", "сюда", "подойди", "come here", "over here", "come to me"},
            {"follow", "за мной", "следуй", "пошли", "идём", "идем", "follow", "with me", "let's go", "lets go"},
            {"stay", "стой", "жди", "ждать", "оставайся", "сиди", "останься", "stay", "wait", "hold position", "sit"},
            {"wander", "гуляй", "погуляй", "свободен", "свободна", "отдыхай", "wander", "roam", "free time"},
            {"aggressive", "атакуй всех", "агрессив", "убивай монстр", "aggressive", "attack everything"},
            {"passive", "не дерись", "не сражайся", "пассив", "мирн", "passive", "don't fight", "dont fight"},
            {"defend", "защищай", "охраняй", "прикрой", "defend", "protect", "guard"},
    };

    public static CompanionAction parse(String text) {
        String t = text.toLowerCase(Locale.ROOT).replace('ё', 'е');
        for (String[] rule : RULES) {
            for (int i = 1; i < rule.length; i++) {
                if (matches(t, rule[i].replace('ё', 'е'))) return CompanionAction.byId(rule[0]);
            }
        }
        return CompanionAction.NONE;
    }

    /**
     * Keywords must start at a word start. Latin keywords are whole words ("ore" must not hit "more"); Cyrillic ones
     * are stems ("руд" hits "руду", "руда").
     */
    static boolean matches(String text, String kw) {
        boolean latin = kw.chars().anyMatch(c -> c >= 'a' && c <= 'z');
        int from = 0;
        while (true) {
            int i = text.indexOf(kw, from);
            if (i < 0) return false;
            int end = i + kw.length();
            boolean startOk = i == 0 || !Character.isLetter(text.charAt(i - 1));
            boolean endOk = !latin || end >= text.length() || !Character.isLetter(text.charAt(end));
            if (startOk && endOk) return true;
            from = i + 1;
        }
    }

    /** Light classification of small talk, used to pick a fitting prewritten line. */
    public static String smallTalkEvent(String text, int bond) {
        String t = text.toLowerCase(Locale.ROOT);
        if (t.matches(".*(привет|здравствуй|хай|доброе|добрый|hello|hi |hey|good morning|good evening).*")) return "greeting";
        if (t.matches(".*(спасибо|благодар|thanks|thank you|thx).*")) return "gift";
        if (t.matches(".*(ноч|темн|night|dark).*")) return "night";
        return bond >= 8 ? "talk_high" : bond >= 4 ? "talk_mid" : "talk_low";
    }
}
