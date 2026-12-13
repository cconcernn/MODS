package com.animegacha.brain;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Chat brain settings. Registered as a COMMON config ({@code config/animegacha-ai.toml}) on purpose: COMMON configs
 * are never sent to clients, so an API key written here stays on the machine that runs the server (in singleplayer:
 * on the player's own computer).
 */
public final class AIConfig {
    public static final ForgeConfigSpec SPEC;

    public enum Provider {AUTO, OFFLINE, ANTHROPIC, OPENAI_COMPATIBLE}

    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.EnumValue<Provider> PROVIDER;
    public static final ForgeConfigSpec.IntValue TIMEOUT_SECONDS;
    public static final ForgeConfigSpec.IntValue HISTORY_TURNS;
    public static final ForgeConfigSpec.IntValue PLAYER_COOLDOWN_TICKS;
    public static final ForgeConfigSpec.IntValue REQUESTS_PER_MINUTE;
    public static final ForgeConfigSpec.IntValue MAX_MESSAGE_LENGTH;
    public static final ForgeConfigSpec.IntValue REPLY_RANGE;
    public static final ForgeConfigSpec.BooleanValue ALL_KEYWORD;
    public static final ForgeConfigSpec.ConfigValue<String> REPLY_LANGUAGE;

    public static final ForgeConfigSpec.ConfigValue<String> ANTHROPIC_KEY;
    public static final ForgeConfigSpec.ConfigValue<String> ANTHROPIC_MODEL;
    public static final ForgeConfigSpec.ConfigValue<String> ANTHROPIC_EFFORT;
    public static final ForgeConfigSpec.IntValue ANTHROPIC_MAX_TOKENS;
    public static final ForgeConfigSpec.BooleanValue ANTHROPIC_FALLBACKS;
    public static final ForgeConfigSpec.ConfigValue<String> ANTHROPIC_URL;

    public static final ForgeConfigSpec.ConfigValue<String> OPENAI_URL;
    public static final ForgeConfigSpec.ConfigValue<String> OPENAI_KEY;
    public static final ForgeConfigSpec.ConfigValue<String> OPENAI_MODEL;
    public static final ForgeConfigSpec.IntValue OPENAI_MAX_TOKENS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Companion chat brain. Talk to a summoned companion by starting a chat message with its name,",
                "e.g. \"Levi, go mine some ore\". Without any key the companions use the built-in offline brain",
                "(understands simple commands in English and Russian and answers with prewritten lines).",
                "Chat text is sent to an external service ONLY when you configure a key or an endpoint below.").push("brain");
        ENABLED = b.comment("Companions react to chat messages addressed to them").define("enabled", true);
        PROVIDER = b.comment("AUTO: Anthropic if anthropicApiKey (or env ANTHROPIC_API_KEY) is set, else the OpenAI-compatible",
                "endpoint if openaiUrl is set, else OFFLINE.").defineEnum("provider", Provider.AUTO);
        TIMEOUT_SECONDS = b.defineInRange("timeoutSeconds", 40, 5, 300);
        HISTORY_TURNS = b.comment("How many previous exchanges per player and companion are remembered (memory only, not saved)")
                .defineInRange("historyTurns", 8, 0, 40);
        PLAYER_COOLDOWN_TICKS = b.comment("Minimum ticks between two messages of one player that reach the language model")
                .defineInRange("playerCooldownTicks", 40, 0, 12000);
        REQUESTS_PER_MINUTE = b.comment("Maximum language model requests per player per minute (cost protection)")
                .defineInRange("requestsPerMinute", 8, 1, 120);
        MAX_MESSAGE_LENGTH = b.defineInRange("maxMessageLength", 256, 16, 2000);
        REPLY_RANGE = b.comment("Players within this many blocks of the companion also see its answer").defineInRange("replyRange", 32, 0, 256);
        ALL_KEYWORD = b.comment("\"all, ...\" / \"все, ...\" addresses every summoned companion").define("allowEveryone", true);
        REPLY_LANGUAGE = b.comment("Language companions answer in.",
                "auto: the language of your last message to a companion (write in Russian -> Russian answers, even if the game runs in English)",
                "client: the game language of each player; ru_ru / en_us: always this language")
                .define("replyLanguage", "auto", o -> o instanceof String s && java.util.Set.of("auto", "client", "ru_ru", "en_us").contains(s.toLowerCase(java.util.Locale.ROOT)));
        b.pop();

        b.comment("Anthropic Claude (https://console.anthropic.com). Paste the key, nothing else is required.").push("anthropic");
        ANTHROPIC_KEY = b.comment("API key. Leave empty to read the ANTHROPIC_API_KEY environment variable instead.").define("anthropicApiKey", "");
        ANTHROPIC_MODEL = b.define("model", "claude-opus-5-5");
        ANTHROPIC_EFFORT = b.comment("low / medium / high: low keeps chat fast and cheap").define("effort", "low");
        ANTHROPIC_MAX_TOKENS = b.defineInRange("maxTokens", 4096, 256, 32000);
        ANTHROPIC_FALLBACKS = b.comment("If the model declines a message, let the API retry on a fallback model (server-side fallback beta)")
                .define("refusalFallbacks", true);
        ANTHROPIC_URL = b.define("url", "https://api.anthropic.com/v1/messages");
        b.pop();

        b.comment("Any OpenAI-compatible chat completions endpoint, e.g. a local Ollama or LM Studio (free, runs on your PC).",
                "Ollama: url = \"http://localhost:11434/v1/chat/completions\", model = \"llama3.1\"").push("openai_compatible");
        OPENAI_URL = b.define("openaiUrl", "");
        OPENAI_KEY = b.comment("Optional bearer key").define("openaiApiKey", "");
        OPENAI_MODEL = b.define("model", "llama3.1");
        OPENAI_MAX_TOKENS = b.defineInRange("maxTokens", 400, 32, 8000);
        b.pop();
        SPEC = b.build();
    }

    private AIConfig() {}

    public static String anthropicKey() {
        String k = ANTHROPIC_KEY.get().trim();
        if (k.isEmpty()) {
            String env = System.getenv("ANTHROPIC_API_KEY");
            k = env == null ? "" : env.trim();
        }
        return k;
    }

    /** The provider actually used right now. */
    public static Provider effective() {
        Provider p = PROVIDER.get();
        if (p != Provider.AUTO) {
            if (p == Provider.ANTHROPIC && anthropicKey().isEmpty()) return Provider.OFFLINE;
            if (p == Provider.OPENAI_COMPATIBLE && OPENAI_URL.get().isBlank()) return Provider.OFFLINE;
            return p;
        }
        if (!anthropicKey().isEmpty()) return Provider.ANTHROPIC;
        if (!OPENAI_URL.get().isBlank()) return Provider.OPENAI_COMPATIBLE;
        return Provider.OFFLINE;
    }
}
