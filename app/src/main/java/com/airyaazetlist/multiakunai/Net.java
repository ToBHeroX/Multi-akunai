package com.airyaazetlist.multiakunai;

import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Jaringan Multiakun AI.
 * Pola BYOK (bawa kunci sendiri) ditiru dari aplikasi chat AI open source:
 * tiap akun = preset provider + model + API key resmi + kepribadian.
 * Tanpa impor cookie, tanpa protokol hasil reverse-engineering.
 */
public final class Net {
    public static class Preset {
        public final String id, label, baseUrl, model, kind;
        Preset(String id, String label, String baseUrl, String model, String kind) {
            this.id = id; this.label = label; this.baseUrl = baseUrl; this.model = model; this.kind = kind;
        }
    }

    public static final Preset[] PRESETS = {
        new Preset("claude", "Muse", "https://api.anthropic.com", "claude-sonnet-4-5", "anthropic"),
        new Preset("gemini", "Gemini", "https://generativelanguage.googleapis.com", "gemini-2.5-flash", "gemini"),
        new Preset("chatgpt", "ChatGPT", "https://api.openai.com/v1", "gpt-4o-mini", "openai"),
        new Preset("deepseek", "DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat", "openai"),
        new Preset("google", "Google (Gemini)", "https://generativelanguage.googleapis.com", "gemini-2.5-flash", "gemini"),
        new Preset("yahoo", "Yahoo / Lainnya", "", "", "openai"),
        new Preset("custom", "Provider bebas", "", "", "openai"),
    };

    public static Preset preset(String id) {
        for (Preset p : PRESETS) if (p.id.equals(id)) return p;
        return PRESETS[PRESETS.length - 1];
    }

    // ---------- HTTP dasar ----------
    public static String http(String method, String url, JSONObject body, String[][] headers) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(30000);
        c.setReadTimeout(120000);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("Accept", "application/json");
        if (headers != null) for (String[] h : headers) c.setRequestProperty(h[0], h[1]);
        if (body != null && !"GET".equals(method)) {
            c.setDoOutput(true);
            try (OutputStream os = c.getOutputStream()) {
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
        }
        int code = c.getResponseCode();
        InputStream in = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (in != null) try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line; while ((line = r.readLine()) != null) sb.append(line);
        }
        if (code < 200 || code >= 300)
            throw new Exception("HTTP " + code + ": " + trim(sb.toString(), 300));
        return sb.toString();
    }

    private static String trim(String s, int n) { return s.length() > n ? s.substring(0, n) + "…" : s; }

    // ---------- Chat AI ----------
    /** Riwayat: daftar {role: user|assistant, text}. Mengembalikan balasan teks. */
    public static String chat(JSONObject account, String apiKey, List<String[]> history) throws Exception {
        String kind = account.optString("kind", "openai");
        String base = account.optString("baseUrl").replaceAll("/+$", "");
        String model = account.optString("model");
        String persona = account.optString("persona");
        if (apiKey == null || apiKey.isEmpty())
            throw new Exception("Kunci akses akun ini kosong. Edit akun lalu isi kunci akses resminya.");
        if (base.isEmpty()) throw new Exception("Alamat API akun ini kosong.");
        if (model.isEmpty()) throw new Exception("Model akun ini kosong.");

        if ("anthropic".equals(kind)) {
            JSONObject body = new JSONObject();
            body.put("model", model);
            body.put("max_tokens", 2048);
            if (!persona.isEmpty()) body.put("system", persona);
            JSONArray msgs = new JSONArray();
            for (String[] h : history) {
                if (msgs.length() == 0 && "assistant".equals(h[0])) continue;
                JSONObject m = new JSONObject();
                m.put("role", h[0]); m.put("content", h[1]);
                msgs.put(m);
            }
            body.put("messages", msgs);
            String resp = http("POST", base + "/v1/messages", body, new String[][]{
                {"x-api-key", apiKey}, {"anthropic-version", "2023-06-01"}});
            JSONArray content = new JSONObject(resp).optJSONArray("content");
            StringBuilder out = new StringBuilder();
            if (content != null) for (int i = 0; i < content.length(); i++) {
                JSONObject b = content.optJSONObject(i);
                if (b != null && "text".equals(b.optString("type"))) out.append(b.optString("text"));
            }
            return out.toString().trim();
        }

        if ("gemini".equals(kind)) {
            JSONObject body = new JSONObject();
            if (!persona.isEmpty()) {
                JSONObject sys = new JSONObject();
                sys.put("parts", new JSONArray().put(new JSONObject().put("text", persona)));
                body.put("systemInstruction", sys);
            }
            JSONArray contents = new JSONArray();
            for (String[] h : history) {
                JSONObject c = new JSONObject();
                c.put("role", "assistant".equals(h[0]) ? "model" : "user");
                c.put("parts", new JSONArray().put(new JSONObject().put("text", h[1])));
                contents.put(c);
            }
            body.put("contents", contents);
            String url = base + "/v1beta/models/" + model + ":generateContent?key=" + apiKey;
            String resp = http("POST", url, body, null);
            JSONArray cand = new JSONObject(resp).optJSONArray("candidates");
            StringBuilder out = new StringBuilder();
            if (cand != null && cand.length() > 0) {
                JSONObject content = cand.optJSONObject(0).optJSONObject("content");
                JSONArray parts = content == null ? null : content.optJSONArray("parts");
                if (parts != null) for (int i = 0; i < parts.length(); i++)
                    out.append(parts.optJSONObject(i).optString("text"));
            }
            return out.toString().trim();
        }

        // OpenAI-compatible (ChatGPT, DeepSeek, provider bebas)
        JSONObject body = new JSONObject();
        body.put("model", model);
        JSONArray msgs = new JSONArray();
        if (!persona.isEmpty()) {
            JSONObject s = new JSONObject(); s.put("role", "system"); s.put("content", persona);
            msgs.put(s);
        }
        for (String[] h : history) {
            JSONObject m = new JSONObject(); m.put("role", h[0]); m.put("content", h[1]);
            msgs.put(m);
        }
        body.put("messages", msgs);
        String resp = http("POST", base + "/chat/completions", body,
                new String[][]{{"Authorization", "Bearer " + apiKey}});
        JSONArray choices = new JSONObject(resp).optJSONArray("choices");
        if (choices != null && choices.length() > 0) {
            JSONObject msg = choices.optJSONObject(0).optJSONObject("message");
            if (msg != null) return msg.optString("content").trim();
        }
        throw new Exception("Balasan provider kosong.");
    }

    // ---------- Tempmail (mail.tm) ----------
    public static JSONObject tempmailCreate() throws Exception {
        String domains = http("GET", "https://api.mail.tm/domains", null, null);
        JSONArray member = new JSONObject(domains).optJSONArray("hydra:member");
        if (member == null || member.length() == 0) throw new Exception("Domain tempmail tidak tersedia.");
        String domain = member.optJSONObject(0).optString("domain");
        String user = "multiakun" + System.currentTimeMillis() % 100000000;
        String address = user + "@" + domain;
        String password = "Ma" + System.nanoTime() + "x9";
        JSONObject acc = new JSONObject();
        acc.put("address", address); acc.put("password", password);
        http("POST", "https://api.mail.tm/accounts", acc, null);
        String token = tempmailToken(address, password);
        JSONObject out = new JSONObject();
        out.put("address", address);
        out.put("password", Crypto.encrypt(password));
        out.put("token", Crypto.encrypt(token));
        out.put("created", System.currentTimeMillis());
        return out;
    }

    public static String tempmailToken(String address, String password) throws Exception {
        JSONObject body = new JSONObject();
        body.put("address", address); body.put("password", password);
        String resp = http("POST", "https://api.mail.tm/token", body, null);
        return new JSONObject(resp).optString("token");
    }

    public static JSONArray tempmailInbox(String token) throws Exception {
        String resp = http("GET", "https://api.mail.tm/messages", null,
                new String[][]{{"Authorization", "Bearer " + token}});
        JSONArray member = new JSONObject(resp).optJSONArray("hydra:member");
        return member == null ? new JSONArray() : member;
    }

    public static JSONObject tempmailRead(String token, String id) throws Exception {
        String resp = http("GET", "https://api.mail.tm/messages/" + id, null,
                new String[][]{{"Authorization", "Bearer " + token}});
        return new JSONObject(resp);
    }

    // ---------- Backup GitHub ----------
    private static String[][] ghHeaders(String token) {
        return new String[][]{{"Authorization", "Bearer " + token},
            {"Accept", "application/vnd.github+json"}, {"X-GitHub-Api-Version", "2022-11-28"}};
    }

    public static void githubBackup(String token, String ownerRepo, JSONObject data) throws Exception {
        String url = "https://api.github.com/repos/" + ownerRepo + "/contents/multiakun-backup.json";
        String sha = null;
        try {
            String cur = http("GET", url, null, ghHeaders(token));
            sha = new JSONObject(cur).optString("sha", null);
        } catch (Exception ignored) {}
        JSONObject body = new JSONObject();
        body.put("message", "Backup Multiakun AI");
        body.put("content", Base64.encodeToString(
                data.toString(2).getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP));
        if (sha != null && !sha.isEmpty()) body.put("sha", sha);
        http("PUT", url, body, ghHeaders(token));
    }

    public static JSONObject githubRestore(String token, String ownerRepo) throws Exception {
        String url = "https://api.github.com/repos/" + ownerRepo + "/contents/multiakun-backup.json";
        String resp = http("GET", url, null, ghHeaders(token));
        String content = new JSONObject(resp).optString("content").replaceAll("\\s", "");
        String json = new String(Base64.decode(content, Base64.DEFAULT), StandardCharsets.UTF_8);
        return new JSONObject(json);
    }

    public static List<String[]> toHistory(JSONArray msgs, String selfAccountId) {
        List<String[]> out = new ArrayList<>();
        int start = Math.max(0, msgs.length() - 30);
        for (int i = start; i < msgs.length(); i++) {
            JSONObject m = msgs.optJSONObject(i);
            if (m == null) continue;
            String from = m.optString("from");
            String name = m.optString("name");
            String text = m.optString("text");
            if ("me".equals(from)) out.add(new String[]{"user", text});
            else if (from.equals(selfAccountId)) out.add(new String[]{"assistant", text});
            else out.add(new String[]{"user", "[" + name + "] " + text});
        }
        return out;
    }
}
