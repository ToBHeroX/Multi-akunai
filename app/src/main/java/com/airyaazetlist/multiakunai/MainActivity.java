package com.airyaazetlist.multiakunai;

import android.Manifest;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Multiakun AI — tampilan & pergerakan gaya WhatsApp.
 * Pola ditiru (amati–tiru–modifikasi) dari WhatsApp-clone-compose
 * (GetStream, Apache-2.0): daftar chat, tab, tombol +, bubble chat;
 * mesin grup multi-AI dari talkio (MIT); akun BYOK dari aplikasi chat AI
 * open source. Kode ditulis sendiri untuk repo ini (MIT).
 * dibuat oleh @airyaazetlist
 */
public class MainActivity extends AppCompatActivity {
    static final int WA_DARK = 0xFF075E54, WA_TEAL = 0xFF128C7E, WA_GREEN = 0xFF25D366;
    static final int WA_BG = 0xFFECE5DD, BUBBLE_OUT = 0xFFDCF8C6;
    static final int TEXT = 0xFF111B21, SUB = 0xFF667781;

    Store store;
    final ExecutorService io = Executors.newSingleThreadExecutor();
    FrameLayout root;
    int tab = 0;               // 0 chat, 1 grup, 2 email
    String openChatId = null;  // akun id / "g:<grup id>"
    boolean sending = false;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new Store(this);
        root = new FrameLayout(this);
        setContentView(root);
        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
        if (!store.root.optBoolean("welcomed")) showWelcome();
        else showHome();
    }

    // ---------- util tampilan ----------
    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    TextView tv(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    LinearLayout col() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); return l; }

    GradientDrawable round(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp((int) radiusDp));
        return g;
    }

    TextView avatar(String name, int sizeDp) {
        TextView a = tv(name == null || name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT),
                sizeDp * 0.42f, Color.WHITE, true);
        a.setGravity(Gravity.CENTER);
        int[] colors = {WA_TEAL, 0xFF6A1B9A, 0xFFAD1457, 0xFF1565C0, 0xFFEF6C00, 0xFF2E7D32};
        int c = colors[Math.abs((name == null ? "" : name).hashCode()) % colors.length];
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL); g.setColor(c);
        a.setBackground(g);
        a.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return a;
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    String time(long ts) {
        if (ts == 0) return "";
        return new SimpleDateFormat("HH.mm", Locale.getDefault()).format(new Date(ts));
    }

    // ---------- layar sambutan (pertama pakai, kosong) ----------
    void showWelcome() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.WHITE);
        LinearLayout l = col();
        l.setPadding(dp(28), dp(48), dp(28), dp(28));
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView logo = avatar("M", 96);
        logo.setText("💬"); logo.setTextSize(44);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(96), dp(96));
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        logo.setLayoutParams(lp);
        l.addView(logo);
        TextView title = tv("Multiakun AI", 28, WA_DARK, true);
        title.setGravity(Gravity.CENTER); title.setPadding(0, dp(18), 0, dp(6));
        l.addView(title);
        TextView sub = tv("Semua akun AI + email dalam satu aplikasi", 15, SUB, false);
        sub.setGravity(Gravity.CENTER);
        l.addView(sub);
        String[] feats = {
            "👥  Bebas tambah akun AI berapa saja",
            "💬  Grup chat — semua AI gabung & saling lihat",
            "✉️  Email terdaftar + tempmail untuk kode verifikasi",
            "☁️  Backup GitHub — ganti HP, riwayat kembali",
        };
        for (String f : feats) {
            TextView t = tv(f, 15, TEXT, false);
            t.setPadding(dp(8), dp(14), dp(8), 0);
            l.addView(t);
        }
        MaterialButton start = new MaterialButton(this);
        start.setText("Mulai");
        start.setBackgroundTintList(android.content.res.ColorStateList.valueOf(WA_GREEN));
        start.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        bp.setMargins(0, dp(36), 0, dp(12));
        start.setLayoutParams(bp);
        start.setOnClickListener(v -> {
            store.put("welcomed", true);
            showHome();
            dialogAddAccount();
        });
        l.addView(start);
        TextView skip = tv("Lewati, lihat daftar chat dulu", 14, WA_TEAL, false);
        skip.setGravity(Gravity.CENTER);
        skip.setPadding(0, dp(8), 0, dp(24));
        skip.setOnClickListener(v -> { store.put("welcomed", true); showHome(); });
        l.addView(skip);
        TextView wm = tv("dibuat oleh @airyaazetlist", 12, SUB, false);
        wm.setGravity(Gravity.CENTER);
        l.addView(wm);
        sv.addView(l);
        root.removeAllViews(); root.addView(sv);
    }

    // ---------- layar utama ----------
    RecyclerView listView;
    List<JSONObject> listItems = new ArrayList<>();
    List<String> listKinds = new ArrayList<>(); // account|group|email|tempmail
    String query = "";

    void showHome() {
        openChatId = null;
        LinearLayout l = col();
        l.setBackgroundColor(Color.WHITE);

        MaterialToolbar bar = new MaterialToolbar(this);
        bar.setTitle("Multiakun AI");
        bar.setTitleTextColor(Color.WHITE);
        bar.setBackgroundColor(WA_DARK);
        bar.inflateMenu(R.menu.main_menu);
        bar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.menu_search) { dialogSearch(); return true; }
            if (item.getItemId() == R.id.menu_settings) { showSettings(); return true; }
            if (item.getItemId() == R.id.menu_backup) { dialogGithub(); return true; }
            return false;
        });
        l.addView(bar);

        TabLayout tabs = new TabLayout(this);
        tabs.setBackgroundColor(WA_DARK);
        tabs.setTabTextColors(0xFFB9D8D2, Color.WHITE);
        tabs.setSelectedTabIndicatorColor(Color.WHITE);
        tabs.addTab(tabs.newTab().setText("CHAT"));
        tabs.addTab(tabs.newTab().setText("GRUP"));
        tabs.addTab(tabs.newTab().setText("EMAIL"));
        TabLayout.Tab sel = tabs.getTabAt(tab);
        if (sel != null) sel.select();
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            public void onTabSelected(TabLayout.Tab t) { tab = t.getPosition(); refreshList(); }
            public void onTabUnselected(TabLayout.Tab t) {}
            public void onTabReselected(TabLayout.Tab t) {}
        });
        l.addView(tabs);

        FrameLayout body = new FrameLayout(this);
        body.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        listView = new RecyclerView(this);
        listView.setLayoutManager(new LinearLayoutManager(this));
        listView.setAdapter(new ListAdapter());
        body.addView(listView);

        FloatingActionButton fab = new FloatingActionButton(this);
        fab.setImageResource(android.R.drawable.ic_input_add);
        fab.setBackgroundTintList(android.content.res.ColorStateList.valueOf(WA_GREEN));
        fab.setColorFilter(Color.WHITE);
        FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(dp(56), dp(56));
        fp.gravity = Gravity.BOTTOM | Gravity.END;
        fp.setMargins(0, 0, dp(16), dp(16));
        fab.setLayoutParams(fp);
        fab.setOnClickListener(v -> dialogPickAdd());
        body.addView(fab);
        l.addView(body);

        root.removeAllViews(); root.addView(l);
        refreshList();
    }

    void refreshList() {
        listItems.clear(); listKinds.clear();
        String q = query.toLowerCase(Locale.ROOT);
        if (tab == 0) {
            JSONArray a = store.accounts();
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                if (!q.isEmpty() && !o.optString("name").toLowerCase(Locale.ROOT).contains(q)) continue;
                listItems.add(o); listKinds.add("account");
            }
        } else if (tab == 1) {
            JSONArray g = store.groups();
            for (int i = 0; i < g.length(); i++) {
                JSONObject o = g.optJSONObject(i);
                if (o == null) continue;
                if (!q.isEmpty() && !o.optString("name").toLowerCase(Locale.ROOT).contains(q)) continue;
                listItems.add(o); listKinds.add("group");
            }
        } else {
            JSONObject tm = store.tempmail();
            if (tm.has("address")) { listItems.add(tm); listKinds.add("tempmail"); }
            JSONArray e = store.emails();
            for (int i = 0; i < e.length(); i++) {
                JSONObject o = e.optJSONObject(i);
                if (o == null) continue;
                listItems.add(o); listKinds.add("email");
            }
        }
        if (listView != null && listView.getAdapter() != null)
            listView.getAdapter().notifyDataSetChanged();
    }

    class ListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @NonNull public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int vt) {
            LinearLayout r = row();
            r.setPadding(dp(14), dp(10), dp(14), dp(10));
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setLayoutParams(new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return new RecyclerView.ViewHolder(r) {};
        }
        public int getItemCount() {
            return listItems.isEmpty() ? 1 : listItems.size();
        }
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
            LinearLayout r = (LinearLayout) h.itemView;
            r.removeAllViews();
            r.setOnClickListener(null); r.setOnLongClickListener(null);
            if (listItems.isEmpty()) {
                String msg = tab == 0 ? "Belum ada chat\nTekan tombol + untuk tambah akun AI"
                        : tab == 1 ? "Belum ada grup\nTekan tombol + untuk bikin grup semua AI"
                        : "Belum ada email\nTekan tombol + untuk tambah email / tempmail";
                TextView t = tv(msg, 15, SUB, false);
                t.setGravity(Gravity.CENTER);
                t.setPadding(dp(24), dp(80), dp(24), dp(24));
                t.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                r.addView(t);
                return;
            }
            JSONObject o = listItems.get(pos);
            String kind = listKinds.get(pos);
            String name, sub, chatId = null;
            if ("account".equals(kind)) {
                name = o.optString("name");
                chatId = o.optString("id");
                sub = Net.preset(o.optString("provider")).label + " · " + store.lastPreview(chatId);
            } else if ("group".equals(kind)) {
                name = o.optString("name");
                chatId = "g:" + o.optString("id");
                sub = store.memberIds(o).size() + " akun AI · " + store.lastPreview(chatId);
            } else if ("tempmail".equals(kind)) {
                name = "Tempmail";
                sub = o.optString("address");
            } else {
                name = o.optString("label", o.optString("address"));
                sub = o.optString("address");
            }
            r.addView(avatar(name, 50));
            LinearLayout mid = col();
            mid.setPadding(dp(12), 0, dp(8), 0);
            mid.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            mid.addView(tv(name, 16, TEXT, false));
            TextView s = tv(sub, 13, SUB, false);
            s.setMaxLines(1); s.setEllipsize(android.text.TextUtils.TruncateAt.END);
            mid.addView(s);
            r.addView(mid);
            if (chatId != null) r.addView(tv(time(store.lastTs(chatId)), 12, SUB, false));

            final String cid = chatId;
            r.setOnClickListener(v -> {
                if ("account".equals(kind) || "group".equals(kind)) showChat(cid);
                else if ("tempmail".equals(kind)) showTempmail();
                else toast("Email terdaftar: " + o.optString("address") +
                        "\nKode verifikasi masuk ke inbox email itu / tempmail di aplikasi ini.");
            });
            r.setOnLongClickListener(v -> {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle(name)
                        .setItems(new String[]{"Edit", "Hapus"}, (d, w) -> {
                            if (w == 0) {
                                if ("account".equals(kind)) dialogEditAccount(o);
                                else toast("Edit tersedia untuk akun AI.");
                            } else confirmDelete(kind, o);
                        }).show();
                return true;
            });
        }
    }

    void confirmDelete(String kind, JSONObject o) {
        new AlertDialog.Builder(this)
                .setTitle("Hapus?")
                .setMessage(o.optString("name", o.optString("address")))
                .setPositiveButton("Hapus", (d, w) -> {
                    String key = "account".equals(kind) ? "accounts"
                            : "group".equals(kind) ? "groups" : "emails";
                    JSONArray arr = store.root.optJSONArray(key);
                    if (arr != null) for (int i = 0; i < arr.length(); i++) {
                        JSONObject x = arr.optJSONObject(i);
                        if (x != null && x.optString("id").equals(o.optString("id"))) { arr.remove(i); break; }
                    }
                    if ("tempmail".equals(kind)) store.put("tempmail", new JSONObject());
                    store.save(); refreshList();
                })
                .setNegativeButton("Batal", null).show();
    }

    void dialogSearch() {
        EditText et = new EditText(this);
        et.setHint("Cari chat / grup…");
        et.setText(query);
        new AlertDialog.Builder(this).setTitle("Pencarian").setView(et)
                .setPositiveButton("Cari", (d, w) -> { query = et.getText().toString().trim(); refreshList(); })
                .setNegativeButton("Reset", (d, w) -> { query = ""; refreshList(); })
                .show();
    }

    // ---------- tombol + gaya WA ----------
    void dialogPickAdd() {
        String[] items = {"👥  Grup baru", "🤖  Akun AI baru", "🧩  Provider bebas",
                "✉️  Email baru", "⏱️  Tempmail"};
        new AlertDialog.Builder(this)
                .setTitle("Pilih akun · " + store.accounts().length() + " akun AI · " +
                        store.emails().length() + " email terdaftar")
                .setItems(items, (d, w) -> {
                    if (w == 0) dialogAddGroup();
                    else if (w == 1) dialogAddAccount();
                    else if (w == 2) dialogAddAccountPreset("custom");
                    else if (w == 3) dialogAddEmail();
                    else createTempmail();
                }).show();
    }

    // ---------- tambah akun / grup / email ----------
    TextInputLayout field(LinearLayout parent, String hint, String value, boolean password) {
        TextInputLayout til = new TextInputLayout(this);
        til.setHint(hint);
        TextInputEditText et = new TextInputEditText(this);
        et.setText(value == null ? "" : value);
        if (password) et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        til.addView(et);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(dp(20), dp(6), dp(20), 0);
        til.setLayoutParams(p);
        parent.addView(til);
        return til;
    }
    String val(TextInputLayout til) {
        EditText et = til.getEditText();
        return et == null ? "" : et.getText().toString().trim();
    }

    void dialogAddAccount() { dialogAddAccountPreset(null); }

    void dialogAddAccountPreset(String forcePreset) {
        LinearLayout l = col();
        Spinner sp = new Spinner(this);
        List<String> labels = new ArrayList<>();
        for (Net.Preset p : Net.PRESETS) labels.add(p.label);
        sp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels));
        if (forcePreset != null)
            for (int i = 0; i < Net.PRESETS.length; i++)
                if (Net.PRESETS[i].id.equals(forcePreset)) sp.setSelection(i);
        LinearLayout.LayoutParams spP = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        spP.setMargins(dp(20), dp(10), dp(20), 0);
        sp.setLayoutParams(spP);
        l.addView(sp);
        TextInputLayout name = field(l, "Nama akun (mis. Alice)", "", false);
        TextInputLayout email = field(l, "Email / username akun", "", false);
        TextInputLayout base = field(l, "Alamat API (kosongkan = bawaan provider)", "", false);
        TextInputLayout model = field(l, "Model (kosongkan = bawaan)", "", false);
        TextInputLayout key = field(l, "Kunci akses resmi (API key)", "", true);
        TextInputLayout persona = field(l, "Kepribadian (opsional)", "", false);
        TextView note = tv("Login / bikin akun baru tetap di situs resmi provider, verifikasi email oleh kamu sendiri. " +
                "Di sini akun dihubungkan dengan kunci akses resmi — tanpa cookie. Kunci tersimpan terenkripsi, tidak ditampilkan lagi.",
                12, SUB, false);
        note.setPadding(dp(20), dp(12), dp(20), dp(4));
        l.addView(note);
        ScrollView sv = new ScrollView(this); sv.addView(l);
        new AlertDialog.Builder(this).setTitle("Akun AI baru").setView(sv)
                .setPositiveButton("Hubungkan akun", (d, w) -> {
                    Net.Preset p = Net.PRESETS[sp.getSelectedItemPosition()];
                    try {
                        JSONObject a = new JSONObject();
                        a.put("id", Store.newId());
                        a.put("name", val(name).isEmpty() ? p.label : val(name));
                        a.put("provider", p.id);
                        a.put("kind", p.kind);
                        a.put("email", val(email));
                        a.put("baseUrl", val(base).isEmpty() ? p.baseUrl : val(base));
                        a.put("model", val(model).isEmpty() ? p.model : val(model));
                        a.put("persona", val(persona));
                        a.put("key", Crypto.encrypt(val(key)));
                        JSONArray arr = store.accounts(); arr.put(a);
                        store.put("accounts", arr);
                        tab = 0; showHome();
                        toast("Akun " + a.optString("name") + " terhubung 💙");
                    } catch (Exception e) { toast("Gagal: " + e.getMessage()); }
                })
                .setNegativeButton("Batal", null).show();
    }

    void dialogEditAccount(JSONObject a) {
        LinearLayout l = col();
        TextInputLayout name = field(l, "Nama akun", a.optString("name"), false);
        TextInputLayout base = field(l, "Alamat API", a.optString("baseUrl"), false);
        TextInputLayout model = field(l, "Model", a.optString("model"), false);
        TextInputLayout key = field(l, "Kunci akses baru (kosongkan = tetap)", "", true);
        TextInputLayout persona = field(l, "Kepribadian", a.optString("persona"), false);
        ScrollView sv = new ScrollView(this); sv.addView(l);
        new AlertDialog.Builder(this).setTitle("Edit akun").setView(sv)
                .setPositiveButton("Simpan", (d, w) -> {
                    try {
                        a.put("name", val(name)); a.put("baseUrl", val(base));
                        a.put("model", val(model)); a.put("persona", val(persona));
                        if (!val(key).isEmpty()) a.put("key", Crypto.encrypt(val(key)));
                        store.save(); refreshList();
                    } catch (Exception ignored) {}
                })
                .setNegativeButton("Batal", null).show();
    }

    void dialogAddGroup() {
        JSONArray acc = store.accounts();
        if (acc.length() == 0) { toast("Tambah akun AI dulu ya, baru bikin grup."); return; }
        String[] names = new String[acc.length()];
        boolean[] checked = new boolean[acc.length()];
        for (int i = 0; i < acc.length(); i++) {
            JSONObject a = acc.optJSONObject(i);
            names[i] = a.optString("name") + " (" + Net.preset(a.optString("provider")).label + ")";
            checked[i] = true;
        }
        EditText nameEt = new EditText(this);
        nameEt.setHint("Nama grup (mis. Kantor AI)");
        LinearLayout l = col(); l.addView(nameEt);
        new AlertDialog.Builder(this).setTitle("Grup baru — semua AI gabung")
                .setView(l)
                .setMultiChoiceItems(names, checked, (d, w, c) -> checked[w] = c)
                .setPositiveButton("Buat grup", (d, w) -> {
                    try {
                        JSONObject g = new JSONObject();
                        g.put("id", Store.newId());
                        String n = nameEt.getText().toString().trim();
                        g.put("name", n.isEmpty() ? "Grup AI" : n);
                        JSONArray members = new JSONArray();
                        for (int i = 0; i < acc.length(); i++)
                            if (checked[i]) members.put(acc.optJSONObject(i).optString("id"));
                        if (members.length() == 0) { toast("Pilih minimal satu akun."); return; }
                        g.put("members", members);
                        JSONArray arr = store.groups(); arr.put(g);
                        store.put("groups", arr);
                        tab = 1; showHome();
                    } catch (Exception e) { toast("Gagal: " + e.getMessage()); }
                })
                .setNegativeButton("Batal", null).show();
    }

    void dialogAddEmail() {
        LinearLayout l = col();
        Spinner sp = new Spinner(this);
        sp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Gmail / Google", "Yahoo Mail", "Lainnya"}));
        l.addView(sp);
        TextInputLayout addr = field(l, "Alamat email", "", false);
        TextInputLayout label = field(l, "Label (opsional)", "", false);
        new AlertDialog.Builder(this).setTitle("Email baru").setView(l)
                .setPositiveButton("Simpan", (d, w) -> {
                    if (val(addr).isEmpty()) { toast("Isi alamat emailnya."); return; }
                    try {
                        JSONObject e = new JSONObject();
                        e.put("id", Store.newId());
                        e.put("address", val(addr));
                        e.put("label", val(label).isEmpty() ? val(addr) : val(label));
                        e.put("provider", sp.getSelectedItem().toString());
                        JSONArray arr = store.emails(); arr.put(e);
                        store.put("emails", arr);
                        tab = 2; showHome();
                    } catch (Exception ex) { toast("Gagal: " + ex.getMessage()); }
                })
                .setNegativeButton("Batal", null).show();
    }

    // ---------- tempmail ----------
    void createTempmail() {
        toast("Membuat tempmail…");
        io.execute(() -> {
            try {
                JSONObject tm = Net.tempmailCreate();
                store.put("tempmail", tm);
                runOnUiThread(() -> { tab = 2; showHome(); showTempmail(); });
            } catch (Exception e) {
                runOnUiThread(() -> toast("Tempmail gagal: " + e.getMessage()));
            }
        });
    }

    void showTempmail() {
        JSONObject tm = store.tempmail();
        if (!tm.has("address")) { createTempmail(); return; }
        LinearLayout l = col();
        l.setBackgroundColor(Color.WHITE);
        MaterialToolbar bar = new MaterialToolbar(this);
        bar.setTitle("Tempmail");
        bar.setSubtitle(tm.optString("address"));
        bar.setTitleTextColor(Color.WHITE); bar.setSubtitleTextColor(0xFFB9D8D2);
        bar.setBackgroundColor(WA_DARK);
        bar.setNavigationIcon(android.R.drawable.ic_menu_revert);
        bar.setNavigationOnClickListener(v -> showHome());
        l.addView(bar);
        LinearLayout actions = row();
        actions.setPadding(dp(12), dp(10), dp(12), dp(4));
        MaterialButton copy = new MaterialButton(this);
        copy.setText("Salin alamat");
        copy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("tempmail", tm.optString("address")));
            toast("Alamat tersalin");
        });
        MaterialButton refresh = new MaterialButton(this);
        refresh.setText("Muat ulang");
        refresh.setOnClickListener(v -> showTempmail());
        MaterialButton change = new MaterialButton(this);
        change.setText("Ganti alamat");
        change.setOnClickListener(v -> createTempmail());
        actions.addView(copy); actions.addView(refresh); actions.addView(change);
        l.addView(actions);
        TextView note = tv("Email masuk otomatis di sini — cocok untuk kode verifikasi. " +
                "Sebagian provider menolak tempmail untuk daftar akun; jangan pakai untuk akun penting/pemulihan.",
                12, SUB, false);
        note.setPadding(dp(16), dp(4), dp(16), dp(8));
        l.addView(note);
        ScrollView sv = new ScrollView(this);
        LinearLayout inbox = col();
        inbox.setPadding(dp(16), 0, dp(16), dp(24));
        inbox.addView(tv("Memuat kotak masuk…", 14, SUB, false));
        sv.addView(inbox);
        sv.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        l.addView(sv);
        root.removeAllViews(); root.addView(l);

        io.execute(() -> {
            try {
                String token = Crypto.decrypt(tm.optString("token"));
                JSONArray msgs;
                try { msgs = Net.tempmailInbox(token); }
                catch (Exception e) {
                    token = Net.tempmailToken(tm.optString("address"),
                            Crypto.decrypt(tm.optString("password")));
                    tm.put("token", Crypto.encrypt(token)); store.save();
                    msgs = Net.tempmailInbox(token);
                }
                final String tk = token;
                final JSONArray list = msgs;
                runOnUiThread(() -> {
                    inbox.removeAllViews();
                    if (list.length() == 0) {
                        inbox.addView(tv("Belum ada email masuk.", 14, SUB, false));
                        return;
                    }
                    for (int i = 0; i < list.length(); i++) {
                        JSONObject m = list.optJSONObject(i);
                        if (m == null) continue;
                        JSONObject from = m.optJSONObject("from");
                        TextView t = tv("✉️ " + (from == null ? "" : from.optString("address")) +
                                "\n" + m.optString("subject") + "\n" + m.optString("intro"),
                                14, TEXT, false);
                        t.setPadding(dp(12), dp(10), dp(12), dp(10));
                        t.setBackground(round(0xFFF0F2F5, 10));
                        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        p.setMargins(0, 0, 0, dp(8));
                        t.setLayoutParams(p);
                        final String id = m.optString("id");
                        t.setOnClickListener(v -> io.execute(() -> {
                            try {
                                JSONObject full = Net.tempmailRead(tk, id);
                                String body = full.optString("text");
                                if (body.isEmpty()) body = full.optString("intro");
                                final String b = body;
                                runOnUiThread(() -> new AlertDialog.Builder(this)
                                        .setTitle(full.optString("subject"))
                                        .setMessage(b)
                                        .setPositiveButton("Tutup", null).show());
                            } catch (Exception e) {
                                runOnUiThread(() -> toast("Gagal baca: " + e.getMessage()));
                            }
                        }));
                        inbox.addView(t);
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    inbox.removeAllViews();
                    inbox.addView(tv("Gagal memuat: " + e.getMessage(), 14, 0xFFB71C1C, false));
                });
            }
        });
    }

    // ---------- layar chat ----------
    RecyclerView chatView;
    EditText input;

    void showChat(String chatId) {
        openChatId = chatId;
        boolean isGroup = chatId.startsWith("g:");
        JSONObject group = isGroup ? store.groupById(chatId.substring(2)) : null;
        JSONObject account = isGroup ? null : store.accountById(chatId);
        if (isGroup && group == null) { showHome(); return; }
        if (!isGroup && account == null) { showHome(); return; }
        String title = isGroup ? group.optString("name") : account.optString("name");
        String subtitle = isGroup
                ? store.memberIds(group).size() + " akun AI · saling lihat"
                : Net.preset(account.optString("provider")).label + " · " + account.optString("model");

        LinearLayout l = col();
        l.setBackgroundColor(WA_BG);
        MaterialToolbar bar = new MaterialToolbar(this);
        bar.setTitle(title);
        bar.setSubtitle(subtitle);
        bar.setTitleTextColor(Color.WHITE); bar.setSubtitleTextColor(0xFFB9D8D2);
        bar.setBackgroundColor(WA_DARK);
        bar.setNavigationIcon(android.R.drawable.ic_menu_revert);
        bar.setNavigationOnClickListener(v -> showHome());
        l.addView(bar);

        chatView = new RecyclerView(this);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        chatView.setLayoutManager(lm);
        chatView.setAdapter(new ChatAdapter(chatId, isGroup));
        chatView.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        chatView.setPadding(dp(8), dp(8), dp(8), dp(8));
        l.addView(chatView);

        LinearLayout composer = row();
        composer.setGravity(Gravity.CENTER_VERTICAL);
        composer.setPadding(dp(8), dp(6), dp(8), dp(8));
        ImageButton attach = new ImageButton(this);
        attach.setImageResource(android.R.drawable.ic_menu_add);
        attach.setBackgroundColor(Color.TRANSPARENT);
        attach.setColorFilter(SUB);
        attach.setOnClickListener(v -> dialogAttach());
        composer.addView(attach);
        input = new EditText(this);
        input.setHint(isGroup ? "Pesan ke grup… (@nama untuk memanggil satu AI)" : "Ketik pesan…");
        input.setBackground(round(Color.WHITE, 24));
        input.setPadding(dp(16), dp(10), dp(16), dp(10));
        input.setMaxLines(4);
        input.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        composer.addView(input);
        FloatingActionButton send = new FloatingActionButton(this);
        send.setImageResource(android.R.drawable.ic_menu_send);
        send.setBackgroundTintList(android.content.res.ColorStateList.valueOf(WA_TEAL));
        send.setColorFilter(Color.WHITE);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(48), dp(48));
        sp.setMargins(dp(6), 0, 0, 0);
        send.setLayoutParams(sp);
        send.setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty() || sending) return;
            input.setText("");
            sendMessage(chatId, text);
        });
        composer.addView(send);
        l.addView(composer);

        root.removeAllViews(); root.addView(l);
        scrollChatEnd();
    }

    void scrollChatEnd() {
        if (chatView != null && chatView.getAdapter() != null && chatView.getAdapter().getItemCount() > 0)
            chatView.scrollToPosition(chatView.getAdapter().getItemCount() - 1);
    }

    void refreshChat() {
        if (chatView != null && chatView.getAdapter() != null) {
            chatView.getAdapter().notifyDataSetChanged();
            scrollChatEnd();
        }
    }

    class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        final String chatId; final boolean isGroup;
        ChatAdapter(String chatId, boolean isGroup) { this.chatId = chatId; this.isGroup = isGroup; }
        public int getItemCount() { return store.history(chatId).length(); }
        @NonNull public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int vt) {
            LinearLayout wrap = col();
            wrap.setLayoutParams(new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            wrap.setPadding(dp(4), dp(3), dp(4), dp(3));
            return new RecyclerView.ViewHolder(wrap) {};
        }
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
            LinearLayout wrap = (LinearLayout) h.itemView;
            wrap.removeAllViews();
            JSONObject m = store.history(chatId).optJSONObject(pos);
            if (m == null) return;
            boolean mine = "me".equals(m.optString("from"));
            LinearLayout bubble = col();
            bubble.setPadding(dp(10), dp(7), dp(10), dp(5));
            bubble.setBackground(round(mine ? BUBBLE_OUT : Color.WHITE, 10));
            if (isGroup && !mine) {
                int[] colors = {WA_TEAL, 0xFF6A1B9A, 0xFFAD1457, 0xFF1565C0, 0xFFEF6C00};
                int c = colors[Math.abs(m.optString("name").hashCode()) % colors.length];
                bubble.addView(tv(m.optString("name"), 12, c, true));
            }
            TextView body = tv(m.optString("text"), 15, TEXT, false);
            body.setTextIsSelectable(true);
            bubble.addView(body);
            TextView meta = tv(time(m.optLong("ts")) + (mine ? "  ✓✓" : ""), 10, SUB, false);
            meta.setGravity(Gravity.END);
            bubble.addView(meta);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bp.gravity = mine ? Gravity.END : Gravity.START;
            bp.setMargins(mine ? dp(56) : 0, 0, mine ? 0 : dp(56), 0);
            bubble.setLayoutParams(bp);
            wrap.addView(bubble);
        }
    }

    void dialogAttach() {
        String[] items = {"🖼️  Galeri / gambar", "📄  Dokumen (teks)", "📷  Kamera", "🎵  Audio",
                "📍  Lokasi", "👤  Kontak"};
        new AlertDialog.Builder(this).setTitle("Kirim file").setItems(items, (d, w) -> {
            if (w == 0 || w == 1) {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType(w == 0 ? "image/*" : "*/*");
                startActivityForResult(i, 42);
            } else {
                toast("Fitur " + items[w].substring(3) + " menyusul — galeri & dokumen sudah bisa.");
            }
        }).show();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != 42 || res != RESULT_OK || data == null || data.getData() == null || openChatId == null)
            return;
        Uri uri = data.getData();
        String chatId = openChatId;
        io.execute(() -> {
            String content;
            try {
                StringBuilder sb = new StringBuilder();
                try (InputStream in = getContentResolver().openInputStream(uri);
                     BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    char[] buf = new char[4096]; int n, total = 0;
                    while ((n = r.read(buf)) > 0 && total < 100000) { sb.append(buf, 0, n); total += n; }
                }
                content = sb.toString();
                if (content.contains("\u0000")) throw new Exception("biner");
            } catch (Exception e) {
                runOnUiThread(() -> toast("File itu bukan teks/gambar yang bisa dibaca AI di versi ini."));
                return;
            }
            runOnUiThread(() -> sendMessage(chatId, "📎 Lampiran:\n" + content));
        });
    }

    // ---------- kirim & balasan AI ----------
    void sendMessage(String chatId, String text) {
        store.addMessage(chatId, "me", "Saya", text);
        refreshChat();
        sending = true;
        io.execute(() -> {
            try {
                if (chatId.startsWith("g:")) {
                    JSONObject group = store.groupById(chatId.substring(2));
                    List<String> members = store.memberIds(group);
                    // @nama memanggil satu AI; tanpa @ semua membalas bergiliran
                    List<String> targets = new ArrayList<>();
                    for (String id : members) {
                        JSONObject a = store.accountById(id);
                        if (a != null && text.toLowerCase(Locale.ROOT)
                                .contains("@" + a.optString("name").toLowerCase(Locale.ROOT)))
                            targets.add(id);
                    }
                    if (targets.isEmpty()) targets = members;
                    for (String id : targets) replyFrom(chatId, id);
                } else {
                    replyFrom(chatId, chatId);
                }
            } catch (Exception e) {
                store.addMessage(chatId, "system", "Multiakun AI", "⚠️ " + e.getMessage());
            } finally {
                sending = false;
                runOnUiThread(this::refreshChat);
            }
        });
    }

    void replyFrom(String chatId, String accountId) {
        JSONObject a = store.accountById(accountId);
        if (a == null) return;
        try {
            String key = Crypto.decrypt(a.optString("key"));
            List<String[]> history = Net.toHistory(store.history(chatId), accountId);
            String reply = Net.chat(a, key, history);
            if (reply.isEmpty()) reply = "(balasan kosong dari provider)";
            store.addMessage(chatId, accountId, a.optString("name"), reply);
            notifyReply(a.optString("name"), reply);
        } catch (Exception e) {
            store.addMessage(chatId, accountId, a.optString("name"), "⚠️ " + e.getMessage());
        }
        runOnUiThread(this::refreshChat);
    }

    void notifyReply(String name, String text) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm == null) return;
            android.app.Notification n = new NotificationCompat.Builder(this, App.CHANNEL)
                    .setSmallIcon(android.R.drawable.ic_dialog_email)
                    .setContentTitle(name)
                    .setContentText(text.length() > 120 ? text.substring(0, 120) + "…" : text)
                    .setAutoCancel(true)
                    .build();
            nm.notify((int) (System.currentTimeMillis() % 100000), n);
        } catch (Exception ignored) {}
    }

    // ---------- backup GitHub ----------
    void dialogGithub() {
        JSONObject gh = store.github();
        LinearLayout l = col();
        TextInputLayout repo = field(l, "Repo privat (pemilik/nama-repo)", gh.optString("repo"), false);
        TextInputLayout token = field(l, "Token GitHub (kosongkan = tetap)", "", true);
        TextView note = tv("Yang di-backup: riwayat chat & grup, daftar email, daftar akun AI (nama & provider). " +
                "Kata sandi & kunci akses TIDAK ikut. Ganti HP: login GitHub di sini, pulihkan, lalu login ulang tiap akun AI — " +
                "kode verifikasi masuk ke tab EMAIL di aplikasi ini." +
                (gh.has("last") ? "\nBackup terakhir: " + new Date(gh.optLong("last")) : ""),
                12, SUB, false);
        note.setPadding(dp(20), dp(12), dp(20), dp(4));
        l.addView(note);
        new AlertDialog.Builder(this).setTitle("Backup GitHub").setView(l)
                .setPositiveButton("Backup sekarang", (d, w) -> githubAction(repo, token, true))
                .setNeutralButton("Pulihkan", (d, w) -> githubAction(repo, token, false))
                .setNegativeButton("Tutup", null).show();
    }

    void githubAction(TextInputLayout repoF, TextInputLayout tokenF, boolean backup) {
        JSONObject gh = store.github();
        String repo = val(repoF);
        String token = val(tokenF);
        if (token.isEmpty()) token = Crypto.decrypt(gh.optString("token"));
        if (repo.isEmpty() || token.isEmpty()) {
            toast("Isi repo (pemilik/nama) dan token GitHub dulu.");
            return;
        }
        final String tk = token;
        toast(backup ? "Membackup…" : "Memulihkan…");
        io.execute(() -> {
            try {
                if (backup) {
                    Net.githubBackup(tk, repo, store.backupJson());
                    JSONObject g = store.github();
                    g.put("repo", repo);
                    g.put("token", Crypto.encrypt(tk));
                    g.put("last", System.currentTimeMillis());
                    store.put("github", g);
                    runOnUiThread(() -> toast("Backup ke GitHub selesai 💙"));
                } else {
                    JSONObject data = Net.githubRestore(tk, repo);
                    store.restoreFrom(data);
                    JSONObject g = store.github();
                    g.put("repo", repo);
                    g.put("token", Crypto.encrypt(tk));
                    store.put("github", g);
                    runOnUiThread(() -> { showHome(); toast("Riwayat pulih — tinggal login ulang akun AI 💙"); });
                }
            } catch (Exception e) {
                runOnUiThread(() -> toast("GitHub gagal: " + e.getMessage()));
            }
        });
    }

    // ---------- pengaturan ----------
    void showSettings() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.WHITE);
        LinearLayout l = col();
        MaterialToolbar bar = new MaterialToolbar(this);
        bar.setTitle("Pengaturan");
        bar.setTitleTextColor(Color.WHITE);
        bar.setBackgroundColor(WA_DARK);
        bar.setNavigationIcon(android.R.drawable.ic_menu_revert);
        bar.setNavigationOnClickListener(v -> showHome());
        l.addView(bar);

        LinearLayout profile = row();
        profile.setGravity(Gravity.CENTER_VERTICAL);
        profile.setPadding(dp(16), dp(16), dp(16), dp(16));
        profile.addView(avatar("S", 56));
        LinearLayout pm = col();
        pm.setPadding(dp(14), 0, 0, 0);
        pm.addView(tv("Surya", 18, TEXT, false));
        pm.addView(tv("@airyaazetlist · " + store.accounts().length() + " akun AI · " +
                store.emails().length() + " email", 13, SUB, false));
        profile.addView(pm);
        l.addView(profile);

        String[][] rows = {
            {"🔑", "Akun", "Kelola akun AI & kunci akses"},
            {"🔒", "Privasi", "Kunci terenkripsi di HP ini"},
            {"🔔", "Notifikasi", "Bunyi saat AI membalas"},
            {"💬", "Chat", "Riwayat & pencarian"},
            {"🗄️", "Penyimpanan & data", "Riwayat tersimpan lokal"},
            {"☁️", "Backup GitHub", "Riwayat kembali saat ganti HP"},
            {"🌐", "Bahasa aplikasi", "Bahasa Indonesia"},
            {"❓", "Bantuan", "Cara hubungkan akun AI"},
        };
        for (String[] r : rows) {
            LinearLayout item = row();
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(18), dp(13), dp(18), dp(13));
            item.addView(tv(r[0], 20, WA_TEAL, false));
            LinearLayout mid = col();
            mid.setPadding(dp(16), 0, 0, 0);
            mid.addView(tv(r[1], 16, TEXT, false));
            mid.addView(tv(r[2], 13, SUB, false));
            item.addView(mid);
            item.setOnClickListener(v -> {
                if (r[1].contains("Backup")) dialogGithub();
                else if (r[1].equals("Akun")) { tab = 0; showHome(); }
                else if (r[1].equals("Bantuan"))
                    new AlertDialog.Builder(this).setTitle("Bantuan")
                            .setMessage("1) Tekan tombol + → Akun AI baru\n" +
                                    "2) Pilih provider, isi nama & kunci akses resmi dari situs provider\n" +
                                    "3) Chat seperti WhatsApp; bikin grup agar semua AI diskusi bareng\n" +
                                    "4) Kode verifikasi bisa masuk lewat tab EMAIL / tempmail\n" +
                                    "5) Backup GitHub agar riwayat aman saat ganti HP")
                            .setPositiveButton("Mengerti", null).show();
                else toast(r[1] + ": " + r[2]);
            });
            l.addView(item);
        }

        TextView metaTitle = tv("dari Meta", 12, SUB, false);
        metaTitle.setGravity(Gravity.CENTER);
        metaTitle.setPadding(0, dp(28), 0, dp(10));
        l.addView(metaTitle);
        LinearLayout meta = row();
        meta.setGravity(Gravity.CENTER);
        String[][] apps = {{"f", "#1877F2"}, {"◎", "#E1306C"}, {"💬", "#25D366"},
                {"⚡", "#0084FF"}, {"@", "#111111"}};
        String[] names = {"Facebook", "Instagram", "WhatsApp", "Messenger", "Threads"};
        for (int i = 0; i < apps.length; i++) {
            TextView icon = tv(apps[i][0], 18, Color.WHITE, true);
            icon.setGravity(Gravity.CENTER);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(Color.parseColor(apps[i][1]));
            icon.setBackground(g);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(44), dp(44));
            p.setMargins(dp(8), 0, dp(8), 0);
            icon.setLayoutParams(p);
            final String n = names[i];
            icon.setOnClickListener(v -> toast(n));
            meta.addView(icon);
        }
        l.addView(meta);

        TextView wm = tv("💬 Multiakun AI v1.0\n\ndibuat oleh @airyaazetlist", 13, SUB, false);
        wm.setGravity(Gravity.CENTER);
        wm.setPadding(0, dp(28), 0, dp(36));
        l.addView(wm);
        sv.addView(l);
        root.removeAllViews(); root.addView(sv);
    }

    @Override public void onBackPressed() {
        if (openChatId != null) showHome();
        else super.onBackPressed();
    }
}
