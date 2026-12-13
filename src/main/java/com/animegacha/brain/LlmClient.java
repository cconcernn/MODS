package com.animegacha.brain;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Minimal HTTP client for the two supported chat backends. Requests run on a small daemon pool, never on the server
 * thread. Uses {@link HttpURLConnection} (java.base) so it works under Forge's module layer without extra modules.
 */
public final class LlmClient {
    private static final Logger LOG = LoggerFactory.getLogger("AnimeGacha/Brain");
    private static final AtomicInteger THREADS = new AtomicInteger();
    private static final ExecutorService POOL = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "AnimeGacha-Brain-" + THREADS.incrementAndGet());
        t.setDaemon(true);
        return t;
    });
    public static final String ANTHROPIC_VERSION = "2026-10-21";
    public static final String FALLBACK_BETA = "server-side-fallback-2026-07-01";

    private LlmClient() {}

    /** One previous message: role is "user" or "assistant". */
    public record Turn(String role, String text) {}

    /** reply == null means the request failed; error then says why (never contains the key). */
    public record Result(String reply, CompanionAction action, String error) {
        static Result fail(String why) {
            return new Result(null, CompanionAction.NONE, why);
        }
    }

    public static CompletableFuture<Result> ask(AIConfig.Provider provider, String system, List<Turn> history) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return provider == AIConfig.Provider.ANTHROPIC ? anthropic(system, history) : openai(system, history);
            } catch (IOException e) {
                return Result.fail(e.getClass().getSimpleName() + ": " + e.getMessage());
            } catch (RuntimeException e) {
                LOG.warn("Chat brain request failed", e);
                return Result.fail(e.getClass().getSimpleName());
            }
        }, POOL);
    }

    // ------------------------------------------------------------------ Anthropic Messages API

    static JsonObject anthropicBody(String system, List<Turn> history) {
        JsonObject body = new JsonObject();
        body.addProperty("model", AIConfig.ANTHROPIC_MODEL.get());
        body.addProperty("max_tokens", AIConfig.ANTHROPIC_MAX_TOKENS.get());
        body.addProperty("system", system);
        body.add("messages", messages(history, false, null));
        JsonObject output = new JsonObject();
        String effort = AIConfig.ANTHROPIC_EFFORT.get().trim();
        if (!effort.isEmpty()) output.addProperty("effort", effort);
        JsonObject format = new JsonObject();
        format.addProperty("type", "json_schema");
        format.add("schema", replySchema());
        output.add("format", format);
        body.add("output_config", output);
        if (AIConfig.ANTHROPIC_FALLBACKS.get()) body.addProperty("fallbacks", "default");
        return body;
    }

    private static Result anthropic(String system, List<Turn> history) throws IOException {
        HttpURLConnection c = open(AIConfig.ANTHROPIC_URL.get());
        c.setRequestProperty("x-api-key", AIConfig.anthropicKey());
        c.setRequestProperty("anthropic-version", ANTHROPIC_VERSION);
        if (AIConfig.ANTHROPIC_FALLBACKS.get()) c.setRequestProperty("anthropic-beta", FALLBACK_BETA);
        Response r = send(c, anthropicBody(system, history));
        if (r.code != 200) return Result.fail("HTTP " + r.code + " " + errorMessage(r.body));
        JsonObject o = JsonParser.parseString(r.body).getAsJsonObject();
        String stop = o.has("stop_reason") && !o.get("stop_reason").isJsonNull() ? o.get("stop_reason").getAsString() : "";
        if ("refusal".equals(stop)) return Result.fail("refusal");
        StringBuilder text = new StringBuilder();
        if (o.has("content")) {
            for (JsonElement el : o.getAsJsonArray("content")) {
                JsonObject block = el.getAsJsonObject();
                if ("text".equals(str(block, "type"))) text.append(str(block, "text"));
            }
        }
        if ("max_tokens".equals(stop) && text.length() == 0) return Result.fail("max_tokens");
        return parseReply(text.toString());
    }

    // ------------------------------------------------------------------ OpenAI-compatible chat completions

    static JsonObject openaiBody(String system, List<Turn> history) {
        JsonObject body = new JsonObject();
        body.addProperty("model", AIConfig.OPENAI_MODEL.get());
        body.addProperty("max_tokens", AIConfig.OPENAI_MAX_TOKENS.get());
        body.add("messages", messages(history, true, system));
        body.addProperty("stream", false);
        return body;
    }

    private static Result openai(String system, List<Turn> history) throws IOException {
        HttpURLConnection c = open(AIConfig.OPENAI_URL.get());
        String key = AIConfig.OPENAI_KEY.get().trim();
        if (!key.isEmpty()) c.setRequestProperty("Authorization", "Bearer " + key);
        Response r = send(c, openaiBody(system, history));
        if (r.code != 200) return Result.fail("HTTP " + r.code + " " + errorMessage(r.body));
        JsonObject o = JsonParser.parseString(r.body).getAsJsonObject();
        JsonArray choices = o.getAsJsonArray("choices");
        if (choices == null || choices.isEmpty()) return Result.fail("no choices");
        JsonObject msg = choices.get(0).getAsJsonObject().getAsJsonObject("message");
        return parseReply(msg == null ? "" : str(msg, "content"));
    }

    // ------------------------------------------------------------------ shared

    private static JsonArray messages(List<Turn> history, boolean withSystem, String system) {
        JsonArray arr = new JsonArray();
        if (withSystem) {
            JsonObject s = new JsonObject();
            s.addProperty("role", "system");
            s.addProperty("content", system);
            arr.add(s);
        }
        for (Turn t : history) {
            JsonObject m = new JsonObject();
            m.addProperty("role", t.role());
            m.addProperty("content", t.text());
            arr.add(m);
        }
        return arr;
    }

    static JsonObject replySchema() {
        JsonObject schema = new JsonObject();
        schema.addProperty("type", "object");
        JsonObject props = new JsonObject();
        JsonObject reply = new JsonObject();
        reply.addProperty("type", "string");
        reply.addProperty("description", "What the character says, in character");
        props.add("reply", reply);
        JsonObject action = new JsonObject();
        action.addProperty("type", "string");
        JsonArray ids = new JsonArray();
        for (CompanionAction a : CompanionAction.values()) ids.add(a.id);
        action.add("enum", ids);
        props.add("action", action);
        schema.add("properties", props);
        JsonArray req = new JsonArray();
        req.add("reply");
        req.add("action");
        schema.add("required", req);
        schema.addProperty("additionalProperties", false);
        return schema;
    }

    /** Accepts strict JSON, JSON wrapped in prose/code fences, or plain text (then no action). */
    public static Result parseReply(String raw) {
        String s = raw == null ? "" : raw.replaceAll("(?s)<think>.*?</think>", "").trim();
        int a = s.indexOf('{'), b = s.lastIndexOf('}');
        if (a >= 0 && b > a) {
            try {
                JsonObject o = JsonParser.parseString(s.substring(a, b + 1)).getAsJsonObject();
                String reply = str(o, "reply").trim();
                CompanionAction act = CompanionAction.byId(str(o, "action"));
                if (!reply.isEmpty() || act != CompanionAction.NONE) return new Result(clean(reply), act, null);
            } catch (RuntimeException ignored) {
                // not JSON after all: fall through to plain text
            }
        }
        s = s.replaceAll("(?s)```.*?```", "").trim();
        if (s.isEmpty()) return Result.fail("empty reply");
        return new Result(clean(s), CompanionAction.NONE, null);
    }

    /** Chat-safe text: single line-ish, no formatting codes, bounded length. */
    static String clean(String s) {
        String t = s.replace('§', ' ').replaceAll("[\\r\\n]+", " ").replaceAll("\\s{2,}", " ").trim();
        return t.length() > 400 ? t.substring(0, 397) + "..." : t;
    }

    private record Response(int code, String body) {}

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        int timeout = AIConfig.TIMEOUT_SECONDS.get() * 1000;
        c.setConnectTimeout(Math.min(timeout, 15000));
        c.setReadTimeout(timeout);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("Accept", "application/json");
        c.setRequestProperty("User-Agent", "AnimeGachaAscension");
        return c;
    }

    private static Response send(HttpURLConnection c, JsonObject body) throws IOException {
        byte[] out = body.toString().getBytes(StandardCharsets.UTF_8);
        c.setFixedLengthStreamingMode(out.length);
        try (OutputStream os = c.getOutputStream()) {
            os.write(out);
        }
        int code = c.getResponseCode();
        InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        String text = "";
        if (in != null) {
            try (in) {
                ByteArrayOutputStream buf = new ByteArrayOutputStream();
                byte[] tmp = new byte[8192];
                int n;
                while ((n = in.read(tmp)) > 0 && buf.size() < 4_000_000) buf.write(tmp, 0, n);
                text = buf.toString(StandardCharsets.UTF_8);
            }
        }
        c.disconnect();
        return new Response(code, text);
    }

    private static String errorMessage(String body) {
        try {
            JsonObject o = JsonParser.parseString(body).getAsJsonObject();
            if (o.has("error")) {
                JsonElement e = o.get("error");
                if (e.isJsonObject()) return str(e.getAsJsonObject(), "message");
                return e.getAsString();
            }
        } catch (RuntimeException ignored) {
        }
        return body.length() > 200 ? body.substring(0, 200) : body;
    }

    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? "" : e.isJsonPrimitive() ? e.getAsString() : e.toString();
    }
}
