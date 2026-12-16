package com.airyaazetlist.multiakunai;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Penyimpanan lokal Multiakun AI (satu berkas JSON di penyimpanan privat).
 * Akun AI, grup, riwayat chat, email, tempmail, dan pengaturan backup.
 * Kunci akses & token disimpan terenkripsi (lihat Crypto), tidak pernah
 * ikut di-backup ke GitHub.
 */
public final class Store {
    public JSONObject root;
    private final File file;

    public Store(Context ctx) {
        file = new File(ctx.getFilesDir(), "multiakun.json");
        root = load();
    }

    private JSONObject load() {
        try {
            if (file.exists()) {
                String s = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
                if (!s.trim().isEmpty()) return new JSONObject(s);
            }
        } catch (Exception ignored) {}
        return fresh();
    }

    public static JSONObject fresh() {
        JSONObject r = new JSONObject();
        try {
            r.put("accounts", new JSONArray());
            r.put("groups", new JSONArray());
            r.put("messages", new JSONObject());
            r.put("emails", new JSONArray());
            r.put("tempmail", new JSONObject());
            r.put("github", new JSONObject());
            r.put("welcomed", false);
        } catch (Exception ignored) {}
        return r;
    }

    public synchronized void save() {
        try { Files.write(file.toPath(), root.toString().getBytes(StandardCharsets.UTF_8)); }
        catch (Exception ignored) {}
    }

    public JSONArray accounts() { return root.optJSONArray("accounts") == null ? new JSONArray() : root.optJSONArray("accounts"); }
    public JSONArray groups() { return root.optJSONArray("groups") == null ? new JSONArray() : root.optJSONArray("groups"); }
    public JSONArray emails() { return root.optJSONArray("emails") == null ? new JSONArray() : root.optJSONArray("emails"); }
    public JSONObject messages() { JSONObject m = root.optJSONObject("messages"); return m == null ? new JSONObject() : m; }
    public JSONObject tempmail() { JSONObject t = root.optJSONObject("tempmail"); return t == null ? new JSONObject() : t; }
    public JSONObject github() { JSONObject g = root.optJSONObject("github"); return g == null ? new JSONObject() : g; }

    public void put(String k, Object v) { try { root.put(k, v); } catch (Exception ignored) {} save(); }

    public JSONObject accountById(String id) {
        JSONArray a = accounts();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && id.equals(o.optString("id"))) return o;
        }
        return null;
    }

    public JSONObject groupById(String id) {
        JSONArray g = groups();
        for (int i = 0; i < g.length(); i++) {
            JSONObject o = g.optJSONObject(i);
            if (o != null && id.equals(o.optString("id"))) return o;
        }
        return null;
    }

    public JSONArray history(String chatId) {
        JSONArray h = messages().optJSONArray(chatId);
        return h == null ? new JSONArray() : h;
    }

    public synchronized void addMessage(String chatId, String from, String name, String text) {
        try {
            JSONObject all = messages();
            JSONArray h = all.optJSONArray(chatId);
            if (h == null) h = new JSONArray();
            JSONObject m = new JSONObject();
            m.put("from", from); m.put("name", name); m.put("text", text);
            m.put("ts", System.currentTimeMillis());
            h.put(m);
            // batasi riwayat agar ringan
            while (h.length() > 500) h.remove(0);
            all.put(chatId, h);
            root.put("messages", all);
            save();
        } catch (Exception ignored) {}
    }

    public String lastPreview(String chatId) {
        JSONArray h = history(chatId);
        if (h.length() == 0) return "Belum ada pesan";
        JSONObject m = h.optJSONObject(h.length() - 1);
        if (m == null) return "";
        String t = m.optString("text").replace('\n', ' ');
        return t.length() > 60 ? t.substring(0, 60) + "…" : t;
    }

    public long lastTs(String chatId) {
        JSONArray h = history(chatId);
        if (h.length() == 0) return 0;
        JSONObject m = h.optJSONObject(h.length() - 1);
        return m == null ? 0 : m.optLong("ts");
    }

    public static String newId() { return UUID.randomUUID().toString().substring(0, 8); }

    public List<String> memberIds(JSONObject group) {
        List<String> out = new ArrayList<>();
        JSONArray m = group.optJSONArray("members");
        if (m != null) for (int i = 0; i < m.length(); i++) out.add(m.optString(i));
        return out;
    }

    /** Salinan untuk backup GitHub: tanpa kunci akses, token, dan sandi tempmail. */
    public JSONObject backupJson() {
        try {
            JSONObject copy = new JSONObject(root.toString());
            JSONArray acc = copy.optJSONArray("accounts");
            if (acc != null) for (int i = 0; i < acc.length(); i++) {
                JSONObject a = acc.optJSONObject(i);
                if (a != null) a.remove("key");
            }
            JSONObject gh = copy.optJSONObject("github");
            if (gh != null) gh.remove("token");
            JSONObject tm = copy.optJSONObject("tempmail");
            if (tm != null) { tm.remove("password"); tm.remove("token"); }
            return copy;
        } catch (Exception e) { return new JSONObject(); }
    }

    /** Pulih dari backup: data lokal rahasia (kunci/token) dipertahankan. */
    public synchronized void restoreFrom(JSONObject backup) {
        try {
            JSONObject oldGh = github(), oldTm = tempmail();
            JSONArray oldAcc = accounts();
            root = backup;
            // kembalikan kunci akun yang id-nya sama
            JSONArray acc = accounts();
            for (int i = 0; i < acc.length(); i++) {
                JSONObject a = acc.optJSONObject(i);
                if (a == null) continue;
                for (int j = 0; j < oldAcc.length(); j++) {
                    JSONObject o = oldAcc.optJSONObject(j);
                    if (o != null && a.optString("id").equals(o.optString("id")) && o.has("key"))
                        a.put("key", o.optString("key"));
                }
            }
            JSONObject gh = github();
            if (oldGh.has("token")) gh.put("token", oldGh.optString("token"));
            root.put("github", gh);
            if (oldTm.length() > 0) root.put("tempmail", oldTm);
            save();
        } catch (Exception ignored) {}
    }
}
