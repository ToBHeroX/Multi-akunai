package com.airyaazetlist.multiakunai;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Multiakun AI — native Android, tampilan gaya WhatsApp. dibuat oleh @airyaazetlist */
public class MainActivity extends Activity {
  static final int GREEN=0xFF075E54, GREEN2=0xFF128C7E, ACCENT=0xFF25D366, BG=0xFFECE5DD, WHITE=0xFFFFFFFF, GREY=0xFF667781;
  Data data; String screen="home"; int tab=0; String curChat=null; boolean curGroup=false; String attachText=null, attachName=null;
  static final String[][] PRESETS={
    {"Muse","Anthropic","https://api.anthropic.com/v1","claude-sonnet-4-5"},
    {"Gemini","Google","https://generativelanguage.googleapis.com/v1beta/openai","gemini-2.0-flash"},
    {"ChatGPT","OpenAI","https://api.openai.com/v1","gpt-4o-mini"},
    {"DeepSeek","DeepSeek","https://api.deepseek.com/v1","deepseek-chat"},
    {"Provider bebas","Custom","",""},
  };

  protected void onCreate(Bundle b){
    super.onCreate(b); data=new Data(this);
    if(Build.VERSION.SDK_INT>=33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
    if(!data.settings().optBoolean("welcomed")) showWelcome(); else showHome();
  }
  public void onBackPressed(){
    if(screen.equals("chat")||screen.equals("form")||screen.equals("settings")||screen.equals("tempmail")) showHome();
    else super.onBackPressed();
  }
  int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density); }
  TextView tv(String s,int size,int color,boolean bold){
    TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
    if(bold) t.setTypeface(Typeface.DEFAULT_BOLD); return t;
  }
  LinearLayout col(){ LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
  LinearLayout row(){ LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
  GradientDrawable round(int color,int radius){ GradientDrawable g=new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(radius)); return g; }
  Button btn(String s,int bg,int fg){
    Button b=new Button(this); b.setText(s); b.setTextColor(fg); b.setBackground(round(bg,24));
    b.setPadding(dp(18),dp(10),dp(18),dp(10)); b.setAllCaps(false); return b;
  }
  EditText input(String hint,boolean password){
    EditText e=new EditText(this); e.setHint(hint); e.setTextSize(15);
    e.setBackground(round(WHITE,10)); e.setPadding(dp(14),dp(12),dp(14),dp(12));
    if(password) e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,dp(6),0,dp(6)); e.setLayoutParams(p);
    return e;
  }
  void toast(String s){ Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
  void notifyUser(String title,String text){
    try{
      NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
      if(Build.VERSION.SDK_INT>=26) nm.createNotificationChannel(new NotificationChannel("chat","Chat AI",NotificationManager.IMPORTANCE_DEFAULT));
      Notification.Builder nb=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"chat"):new Notification.Builder(this);
      nb.setSmallIcon(android.R.drawable.ic_dialog_email).setContentTitle(title).setContentText(text).setAutoCancel(true);
      nm.notify((int)(System.currentTimeMillis()%100000),nb.build());
    }catch(Exception ignored){}
  }
  LinearLayout header(String title,String sub){
    LinearLayout h=col(); h.setBackgroundColor(GREEN); h.setPadding(dp(16),dp(14),dp(16),dp(10));
    h.addView(tv(title,19,WHITE,true));
    if(sub!=null) h.addView(tv(sub,12,0xFFCFE8E2,false));
    return h;
  }
  ScrollView scroll(View v){ ScrollView s=new ScrollView(this); s.addView(v); s.setBackgroundColor(0xFFF0F2F5); return s; }

  // ---------- Sambutan / pertama pakai ----------
  void showWelcome(){
    screen="welcome";
    LinearLayout root=col(); root.setBackgroundColor(GREEN); root.setGravity(Gravity.CENTER);
    root.setPadding(dp(32),dp(32),dp(32),dp(32));
    TextView logo=tv("◉",72,WHITE,true); logo.setGravity(Gravity.CENTER); root.addView(logo);
    TextView name=tv("Multiakun AI",30,WHITE,true); name.setGravity(Gravity.CENTER); root.addView(name);
    TextView tag=tv("Semua akun AI + email dalam satu aplikasi\nBebas tambah akun • Grup semua AI • Tempmail • Backup GitHub",14,0xFFCFE8E2,false);
    tag.setGravity(Gravity.CENTER); tag.setPadding(0,dp(12),0,dp(24)); root.addView(tag);
    Button start=btn("Mulai",ACCENT,0xFF06351F); start.setTextSize(17);
    start.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
      try{ data.settings().put("welcomed",true); }catch(Exception ignored){} data.save(); showHome();
    }});
    root.addView(start);
    TextView wm=tv("dibuat oleh @airyaazetlist",12,0xFFCFE8E2,false); wm.setGravity(Gravity.CENTER); wm.setPadding(0,dp(28),0,0);
    root.addView(wm);
    setContentView(root);
  }

  // ---------- Beranda: daftar chat / grup / email ----------
  void showHome(){
    screen="home";
    LinearLayout root=col(); root.setBackgroundColor(WHITE);
    LinearLayout h=row(); h.setBackgroundColor(GREEN); h.setPadding(dp(16),dp(14),dp(8),dp(6));
    TextView title=tv("Multiakun AI",19,WHITE,true);
    h.addView(title,new LinearLayout.LayoutParams(0,-2,1));
    TextView gear=tv("⚙",20,WHITE,false); gear.setPadding(dp(12),0,dp(12),0);
    gear.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ showSettings(); }});
    h.addView(gear); root.addView(h);
    LinearLayout tabs=row(); tabs.setBackgroundColor(GREEN);
    String[] names={"CHAT","GRUP","EMAIL"};
    for(int i=0;i<3;i++){
      final int idx=i;
      TextView t=tv(names[i],13,tab==i?WHITE:0xFF9FC6BD,tab==i); t.setGravity(Gravity.CENTER); t.setPadding(0,dp(10),0,dp(10));
      if(tab==i) t.setBackgroundColor(GREEN2);
      t.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ tab=idx; showHome(); }});
      tabs.addView(t,new LinearLayout.LayoutParams(0,-2,1));
    }
    root.addView(tabs);
    final EditText search=input("Cari…",false);
    LinearLayout searchWrap=col(); searchWrap.setPadding(dp(12),dp(6),dp(12),0); searchWrap.addView(search);
    root.addView(searchWrap);
    final LinearLayout list=col();
    root.addView(scroll(list),new LinearLayout.LayoutParams(-1,0,1));
    fillList(list,"");
    search.addTextChangedListener(new TextWatcher(){
      public void beforeTextChanged(CharSequence s,int a,int b,int c){}
      public void onTextChanged(CharSequence s,int a,int b,int c){ fillList(list,s.toString().toLowerCase()); }
      public void afterTextChanged(Editable s){}
    });
    Button fab=btn("＋",ACCENT,WHITE); fab.setTextSize(22);
    LinearLayout fabWrap=row(); fabWrap.setGravity(Gravity.END); fabWrap.setPadding(0,0,dp(16),dp(16));
    fab.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ showAddMenu(); }});
    fabWrap.addView(fab); root.addView(fabWrap);
    setContentView(root);
  }
  String lastPreview(String chatId){
    JSONArray m=data.messages(chatId);
    if(m.length()==0) return "Belum ada pesan";
    JSONObject o=m.optJSONObject(m.length()-1);
    String t=o.optString("text").replace("\n"," ");
    return t.length()>42?t.substring(0,42)+"…":t;
  }
  View chatRow(final String id,final String name,String sub,final boolean isGroup){
    LinearLayout r=row(); r.setPadding(dp(16),dp(12),dp(16),dp(12));
    TextView av=tv(name.isEmpty()?"?":name.substring(0,1).toUpperCase(),18,WHITE,true);
    av.setGravity(Gravity.CENTER); av.setBackground(round(isGroup?GREEN2:0xFF6A8CAF,24));
    r.addView(av,new LinearLayout.LayoutParams(dp(48),dp(48)));
    LinearLayout mid=col(); mid.setPadding(dp(14),0,0,0);
    mid.addView(tv(name,16,0xFF111B21,true));
    mid.addView(tv(sub,13,GREY,false));
    r.addView(mid,new LinearLayout.LayoutParams(0,-2,1));
    r.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ openChat(id,isGroup); }});
    r.setOnLongClickListener(new View.OnLongClickListener(){ public boolean onLongClick(View v){
      new AlertDialog.Builder(MainActivity.this).setTitle(name)
        .setItems(new String[]{"Hapus"},new DialogInterface.OnClickListener(){ public void onClick(DialogInterface d,int w){
          data.remove(isGroup?data.groups():data.accounts(),id); showHome();
        }}).show(); return true;
    }});
    return r;
  }
  void fillList(LinearLayout list,String q){
    list.removeAllViews();
    if(tab==0){
      JSONArray a=data.accounts();
      if(a.length()==0) list.addView(emptyNote("Belum ada akun AI\nTekan tombol ＋ untuk tambah akun pertama"));
      for(int i=0;i<a.length();i++){ JSONObject o=a.optJSONObject(i);
        if(!q.isEmpty()&&!o.optString("name").toLowerCase().contains(q)) continue;
        list.addView(chatRow(o.optString("id"),o.optString("name"),o.optString("provider")+" • "+lastPreview(o.optString("id")),false));
      }
    }else if(tab==1){
      JSONArray g=data.groups();
      if(g.length()==0) list.addView(emptyNote("Belum ada grup\nTekan ＋ lalu Grup baru, semua AI bisa gabung"));
      for(int i=0;i<g.length();i++){ JSONObject o=g.optJSONObject(i);
        if(!q.isEmpty()&&!o.optString("name").toLowerCase().contains(q)) continue;
        list.addView(chatRow(o.optString("id"),o.optString("name"),o.optJSONArray("members").length()+" akun AI • "+lastPreview(o.optString("id")),true));
      }
    }else{
      JSONArray e=data.emails();
      JSONObject tm=data.tempmail();
      if(tm.has("address")) list.addView(chatRow("__tempmail","Tempmail",tm.optString("address"),false));
      if(e.length()==0&&!tm.has("address")) list.addView(emptyNote("Belum ada email\nTekan ＋ untuk tambah email / tempmail"));
      for(int i=0;i<e.length();i++){ JSONObject o=e.optJSONObject(i);
        if(!q.isEmpty()&&!o.optString("address").toLowerCase().contains(q)) continue;
        list.addView(chatRow(o.optString("id"),o.optString("address"),o.optString("provider"),false));
      }
      // klik email/tempmail ditangani khusus
      for(int i=0;i<list.getChildCount();i++){
        final View child=list.getChildAt(i);
        child.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ showTempmail(); }});
      }
    }
  }
  View emptyNote(String s){
    TextView t=tv(s,14,GREY,false); t.setGravity(Gravity.CENTER); t.setPadding(dp(24),dp(48),dp(24),dp(24)); return t;
  }

  // ---------- Tambah (tombol + gaya WA) ----------
  void showAddMenu(){
    final String[] items={"Grup baru","Akun AI baru","Provider bebas","Email baru","Tempmail baru"};
    new AlertDialog.Builder(this).setTitle("Pilih akun").setItems(items,new DialogInterface.OnClickListener(){
      public void onClick(DialogInterface d,int w){
        if(w==0) showGroupForm();
        else if(w==1) showPresetPicker();
        else if(w==2) showAccountForm(PRESETS[4]);
        else if(w==3) showEmailForm();
        else createTempmail();
      }}).show();
  }
  void showPresetPicker(){
    String[] names=new String[PRESETS.length];
    for(int i=0;i<PRESETS.length;i++) names[i]=PRESETS[i][0]+" ("+PRESETS[i][1]+")";
    new AlertDialog.Builder(this).setTitle("Tambah akun AI").setItems(names,new DialogInterface.OnClickListener(){
      public void onClick(DialogInterface d,int w){ showAccountForm(PRESETS[w]); }}).show();
  }
  void showAccountForm(final String[] preset){
    screen="form";
    LinearLayout root=col(); root.addView(header("Akun AI baru",preset[0]+" • "+preset[1]));
    LinearLayout body=col(); body.setPadding(dp(16),dp(10),dp(16),dp(16));
    final EditText name=input("Nama akun (mis. Alice)",false); name.setText(preset[0].equals("Provider bebas")?"":preset[0]);
    final EditText provider=input("Provider",false); provider.setText(preset[1]);
    final EditText base=input("Alamat API (https://…/v1)",false); base.setText(preset[2]);
    final EditText model=input("Model",false); model.setText(preset[3]);
    final EditText key=input("Kunci akses / API key",true);
    final EditText persona=input("Kepribadian (boleh kosong)",false);
    body.addView(name); body.addView(provider); body.addView(base); body.addView(model); body.addView(key); body.addView(persona);
    body.addView(tv("Kunci akses tersimpan terenkripsi di HP ini dan tidak ikut backup. Belum punya akun? Daftar di situs resmi provider, verifikasi email olehmu sendiri, lalu tempel kunci aksesnya di sini.",12,GREY,false));
    Button save=btn("Hubungkan akun",GREEN2,WHITE);
    save.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
      if(name.getText().toString().trim().isEmpty()||base.getText().toString().trim().isEmpty()||model.getText().toString().trim().isEmpty()){
        toast("Nama, alamat API, dan model wajib diisi"); return; }
      try{
        JSONObject o=new JSONObject();
        o.put("id",Data.newId()); o.put("name",name.getText().toString().trim());
        o.put("provider",provider.getText().toString().trim());
        o.put("baseUrl",base.getText().toString().trim());
        o.put("model",model.getText().toString().trim());
        o.put("apiKey",data.encrypt(key.getText().toString().trim()));
        o.put("persona",persona.getText().toString().trim());
        data.accounts().put(o); data.save(); tab=0; showHome(); toast("Akun terhubung");
      }catch(Exception e){ toast("Gagal: "+e.getMessage()); }
    }});
    body.addView(save);
    root.addView(scroll(body)); setContentView(root);
  }
  void showGroupForm(){
    if(data.accounts().length()==0){ toast("Tambah akun AI dulu ya"); return; }
    screen="form";
    LinearLayout root=col(); root.addView(header("Grup baru","Semua AI gabung, saling lihat, diskusi"));
    LinearLayout body=col(); body.setPadding(dp(16),dp(10),dp(16),dp(16));
    final EditText name=input("Nama grup (mis. Kantor AI)",false); body.addView(name);
    final boolean[] checked=new boolean[data.accounts().length()];
    for(int i=0;i<data.accounts().length();i++){
      JSONObject o=data.accounts().optJSONObject(i); final int idx=i; checked[i]=true;
      CheckBox cb=new CheckBox(this); cb.setText(o.optString("name")+" ("+o.optString("provider")+")"); cb.setChecked(true); cb.setTextSize(15);
      cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){
        public void onCheckedChanged(CompoundButton b,boolean c){ checked[idx]=c; }});
      body.addView(cb);
    }
    Button save=btn("Buat grup",GREEN2,WHITE);
    save.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
      try{
        JSONArray members=new JSONArray();
        for(int i=0;i<checked.length;i++) if(checked[i]) members.put(data.accounts().optJSONObject(i).optString("id"));
        if(members.length()==0){ toast("Pilih minimal satu akun"); return; }
        JSONObject g=new JSONObject();
        g.put("id",Data.newId());
        g.put("name",name.getText().toString().trim().isEmpty()?"Grup AI":name.getText().toString().trim());
        g.put("members",members); data.groups().put(g); data.save(); tab=1; showHome();
      }catch(Exception e){ toast("Gagal: "+e.getMessage()); }
    }});
    body.addView(save); root.addView(scroll(body)); setContentView(root);
  }
  void showEmailForm(){
    screen="form";
    LinearLayout root=col(); root.addView(header("Email baru","Google, Yahoo, atau lainnya"));
    LinearLayout body=col(); body.setPadding(dp(16),dp(10),dp(16),dp(16));
    final EditText addr=input("Alamat email",false);
    final EditText prov=input("Provider (Gmail/Yahoo/lainnya)",false);
    body.addView(addr); body.addView(prov);
    body.addView(tv("Login Google/Yahoo tetap lewat halaman resmi mereka. Alamat ini dicatat di aplikasi untuk menerima kode verifikasi lewat tempmail/inbox yang terhubung.",12,GREY,false));
    Button save=btn("Simpan email",GREEN2,WHITE);
    save.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
      if(!addr.getText().toString().contains("@")){ toast("Alamat email tidak valid"); return; }
      try{
        JSONObject o=new JSONObject(); o.put("id",Data.newId());
        o.put("address",addr.getText().toString().trim()); o.put("provider",prov.getText().toString().trim());
        data.emails().put(o); data.save(); tab=2; showHome();
      }catch(Exception e){ toast("Gagal: "+e.getMessage()); }
    }});
    body.addView(save); root.addView(scroll(body)); setContentView(root);
  }

  // ---------- Ruang chat ----------
  String nameOf(String id){
    JSONObject a=data.find(data.accounts(),id); if(a!=null) return a.optString("name");
    return id;
  }
  void openChat(final String id,final boolean isGroup){
    screen="chat"; curChat=id; curGroup=isGroup;
    JSONObject obj=isGroup?data.find(data.groups(),id):data.find(data.accounts(),id);
    if(obj==null){ showHome(); return; }
    LinearLayout root=col(); root.setBackgroundColor(BG);
    LinearLayout h=row(); h.setBackgroundColor(GREEN); h.setPadding(dp(8),dp(12),dp(16),dp(12));
    TextView back=tv("←",20,WHITE,false); back.setPadding(dp(8),0,dp(12),0);
    back.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ showHome(); }});
    h.addView(back);
    LinearLayout titles=col();
    titles.addView(tv(obj.optString("name"),17,WHITE,true));
    titles.addView(tv(isGroup?obj.optJSONArray("members").length()+" akun AI":obj.optString("provider")+" • "+obj.optString("model"),12,0xFFCFE8E2,false));
    h.addView(titles,new LinearLayout.LayoutParams(0,-2,1));
    root.addView(h);
    final LinearLayout msgs=col(); msgs.setPadding(dp(10),dp(10),dp(10),dp(10));
    final ScrollView sv=scroll(msgs); sv.setBackgroundColor(BG);
    root.addView(sv,new LinearLayout.LayoutParams(-1,0,1));
    fillMessages(msgs,id); scrollBottom(sv);
    LinearLayout bar=row(); bar.setPadding(dp(8),dp(6),dp(8),dp(8)); bar.setBackgroundColor(BG);
    final EditText box=input("Ketik pesan…",false);
    TextView clip=tv("📎",20,GREY,false); clip.setPadding(dp(6),0,dp(6),0);
    clip.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
      Intent i=new Intent(Intent.ACTION_GET_CONTENT); i.setType("*/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
      try{ startActivityForResult(i,42); }catch(Exception e){ toast("Tidak ada pengelola file"); }
    }});
    Button send=btn("➤",GREEN2,WHITE);
    bar.addView(clip); bar.addView(box,new LinearLayout.LayoutParams(0,-2,1)); bar.addView(send);
    root.addView(bar);
    send.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
      String text=box.getText().toString().trim();
      if(attachText!=null){ text=(text.isEmpty()?"":text+"\n")+"[Lampiran "+attachName+"]\n"+attachText; attachText=null; attachName=null; }
      if(text.isEmpty()) return;
      box.setText("");
      data.addMessage(id,"me",text); fillMessages(msgs,id); scrollBottom(sv);
      replyAll(id,isGroup,msgs,sv);
    }});
    setContentView(root);
  }
  void scrollBottom(final ScrollView sv){ sv.post(new Runnable(){ public void run(){ sv.fullScroll(View.FOCUS_DOWN); }}); }
  void fillMessages(LinearLayout msgs,String chatId){
    msgs.removeAllViews();
    JSONArray m=data.messages(chatId);
    SimpleDateFormat fmt=new SimpleDateFormat("HH:mm",Locale.getDefault());
    for(int i=0;i<m.length();i++){
      JSONObject o=m.optJSONObject(i); boolean mine=o.optString("from").equals("me");
      LinearLayout wrap=row(); wrap.setGravity(mine?Gravity.END:Gravity.START);
      LinearLayout bubble=col(); bubble.setPadding(dp(12),dp(8),dp(12),dp(6));
      bubble.setBackground(round(mine?0xFFDCF8C6:WHITE,10));
      if(!mine&&curGroup) bubble.addView(tv(nameOf(o.optString("from")),12,GREEN2,true));
      bubble.addView(tv(o.optString("text"),15,0xFF111B21,false));
      TextView time=tv(fmt.format(new Date(o.optLong("time")))+(mine?" ✓✓":""),10,GREY,false);
      time.setGravity(Gravity.END); bubble.addView(time);
      LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);
      p.setMargins(mine?dp(48):0,dp(3),mine?0:dp(48),dp(3));
      wrap.addView(bubble,p); msgs.addView(wrap);
    }
  }
  void replyAll(final String chatId,final boolean isGroup,final LinearLayout msgs,final ScrollView sv){
    final List<JSONObject> targets=new ArrayList<JSONObject>();
    if(isGroup){
      JSONObject g=data.find(data.groups(),chatId);
      JSONArray mem=g.optJSONArray("members");
      for(int i=0;i<mem.length();i++){ JSONObject a=data.find(data.accounts(),mem.optString(i)); if(a!=null) targets.add(a); }
    }else{
      JSONObject a=data.find(data.accounts(),chatId); if(a!=null) targets.add(a);
    }
    Net.bg(new Runnable(){ public void run(){
      for(final JSONObject acc:targets){
        try{
          String ctx=isGroup?"Ini grup chat. Akun AI lain juga membaca dan membalas di utas yang sama; tanggapi mereka bila relevan, tetap dengan kepribadianmu.":null;
          String reply=Net.chat(data,acc,data.messages(chatId),ctx);
          data.addMessage(chatId,acc.optString("id"),reply);
          runOnUiThread(new Runnable(){ public void run(){
            if(screen.equals("chat")&&chatId.equals(curChat)){ fillMessages(msgs,chatId); scrollBottom(sv); }
            else notifyUser(acc.optString("name"),"Balasan baru di Multiakun AI");
          }});
        }catch(final Exception e){
          runOnUiThread(new Runnable(){ public void run(){ toast(acc.optString("name")+": "+e.getMessage()); }});
        }
      }
    }});
  }
  protected void onActivityResult(int req,int res,Intent d){
    super.onActivityResult(req,res,d);
    if(req==42&&res==RESULT_OK&&d!=null&&d.getData()!=null){
      try{
        Uri uri=d.getData(); attachName=uri.getLastPathSegment();
        InputStream is=getContentResolver().openInputStream(uri);
        ByteArrayOutputStream bos=new ByteArrayOutputStream(); byte[] buf=new byte[8192]; int n;
        while((n=is.read(buf))>0&&bos.size()<200000) bos.write(buf,0,n);
        is.close();
        attachText=new String(bos.toByteArray(),"UTF-8");
        toast("Lampiran siap dikirim: "+attachName);
      }catch(Exception e){ toast("Gagal baca file: "+e.getMessage()); }
    }
  }

  // ---------- Tempmail ----------
  void createTempmail(){
    toast("Membuat tempmail…");
    Net.bg(new Runnable(){ public void run(){
      try{
        final JSONObject tm=Net.tempmailCreate();
        runOnUiThread(new Runnable(){ public void run(){
          try{ data.root.put("tempmail",tm); }catch(Exception ignored){} data.save(); tab=2; showTempmail();
        }});
      }catch(final Exception e){ runOnUiThread(new Runnable(){ public void run(){ toast("Tempmail gagal: "+e.getMessage()); }}); }
    }});
  }
  void showTempmail(){
    screen="tempmail";
    final JSONObject tm=data.tempmail();
    LinearLayout root=col(); root.addView(header("Email & Tempmail",tm.has("address")?tm.optString("address"):"Belum ada tempmail"));
    final LinearLayout body=col(); body.setPadding(dp(16),dp(10),dp(16),dp(16));
    if(!tm.has("address")){
      Button b=btn("Buat tempmail",GREEN2,WHITE);
      b.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ createTempmail(); }});
      body.addView(b);
    }else{
      body.addView(tv("Alamat tempmail (ketuk untuk salin):",13,GREY,false));
      TextView addr=tv(tm.optString("address"),16,GREEN,true); addr.setPadding(0,dp(6),0,dp(12));
      addr.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
        android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("tempmail",tm.optString("address"))); toast("Disalin");
      }});
      body.addView(addr);
      Button refresh=btn("Muat ulang kotak masuk",GREEN2,WHITE);
      final LinearLayout inbox=col();
      refresh.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ loadInbox(inbox,tm); }});
      body.addView(refresh); body.addView(inbox); loadInbox(inbox,tm);
      body.addView(tv("Sebagian provider menolak tempmail untuk daftar akun. Jangan pakai untuk akun penting/pemulihan.",12,GREY,false));
    }
    root.addView(scroll(body)); setContentView(root);
  }
  void loadInbox(final LinearLayout inbox,final JSONObject tm){
    inbox.removeAllViews(); inbox.addView(tv("Memuat…",14,GREY,false));
    Net.bg(new Runnable(){ public void run(){
      try{
        final JSONArray mails=Net.tempmailInbox(tm.optString("token"));
        runOnUiThread(new Runnable(){ public void run(){
          inbox.removeAllViews();
          if(mails.length()==0) inbox.addView(emptyNote("Kotak masuk kosong"));
          for(int i=0;i<mails.length();i++){
            final JSONObject m=mails.optJSONObject(i);
            LinearLayout r=col(); r.setPadding(dp(12),dp(10),dp(12),dp(10)); r.setBackground(round(WHITE,10));
            JSONObject from=m.optJSONObject("from");
            r.addView(tv(from==null?"":from.optString("address"),14,0xFF111B21,true));
            r.addView(tv(m.optString("subject"),13,GREY,false));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,dp(4),0,dp(4)); r.setLayoutParams(p);
            r.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ readMail(tm,m.optString("id")); }});
            inbox.addView(r);
          }
        }});
      }catch(final Exception e){ runOnUiThread(new Runnable(){ public void run(){
        inbox.removeAllViews(); inbox.addView(tv("Gagal: "+e.getMessage(),13,0xFFB00020,false));
      }}); }
    }});
  }
  void readMail(final JSONObject tm,final String id){
    Net.bg(new Runnable(){ public void run(){
      try{
        final JSONObject m=Net.tempmailRead(tm.optString("token"),id);
        runOnUiThread(new Runnable(){ public void run(){
          String text=m.optString("text");
          if(text.isEmpty()){ JSONArray html=m.optJSONArray("html"); if(html!=null&&html.length()>0) text=html.optString(0).replaceAll("<[^>]+>"," "); }
          new AlertDialog.Builder(MainActivity.this).setTitle(m.optString("subject"))
            .setMessage(text.length()>4000?text.substring(0,4000):text)
            .setPositiveButton("Tutup",null).show();
        }});
      }catch(final Exception e){ runOnUiThread(new Runnable(){ public void run(){ toast("Gagal: "+e.getMessage()); }}); }
    }});
  }

  // ---------- Pengaturan + backup GitHub ----------
  void showSettings(){
    screen="settings";
    LinearLayout root=col(); root.addView(header("Pengaturan","Multiakun AI"));
    LinearLayout body=col(); body.setPadding(dp(16),dp(10),dp(16),dp(16));
    body.addView(tv("Backup GitHub",16,0xFF111B21,true));
    body.addView(tv("Riwayat chat, grup, daftar email & akun di-backup ke repo privatmu. Kata sandi/kunci akses tidak ikut. Ganti HP: login GitHub, pulihkan, lalu login ulang tiap akun.",12,GREY,false));
    final EditText token=input("Token GitHub",true); token.setText(data.decrypt(data.settings().optString("ghToken")));
    final EditText repo=input("Repo (pemilik/nama-repo)",false); repo.setText(data.settings().optString("ghRepo"));
    body.addView(token); body.addView(repo);
    LinearLayout btns=row();
    Button backup=btn("Backup sekarang",GREEN2,WHITE);
    Button restore=btn("Pulihkan",WHITE,GREEN);
    btns.addView(backup); btns.addView(restore); body.addView(btns);
    backup.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
      saveGh(token,repo);
      Net.bg(new Runnable(){ public void run(){
        try{
          JSONObject copy=new JSONObject(data.root.toString());
          JSONArray acc=copy.optJSONArray("accounts");
          for(int i=0;i<acc.length();i++) acc.optJSONObject(i).remove("apiKey");
          copy.optJSONObject("settings").remove("ghToken");
          copy.remove("tempmail");
          Net.githubBackup(token.getText().toString().trim(),repo.getText().toString().trim(),"multiakunai-backup.json",copy.toString());
          runOnUiThread(new Runnable(){ public void run(){ toast("Backup berhasil"); }});
        }catch(final Exception e){ runOnUiThread(new Runnable(){ public void run(){ toast("Backup gagal: "+e.getMessage()); }}); }
      }});
    }});
    restore.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
      saveGh(token,repo);
      Net.bg(new Runnable(){ public void run(){
        try{
          String content=Net.githubRestore(token.getText().toString().trim(),repo.getText().toString().trim(),"multiakunai-backup.json");
          final JSONObject restored=new JSONObject(content);
          runOnUiThread(new Runnable(){ public void run(){
            // pertahankan kunci lokal yang sudah ada
            JSONArray old=data.accounts(), neu=restored.optJSONArray("accounts");
            if(neu!=null) for(int i=0;i<neu.length();i++){
              JSONObject o=data.find(old,neu.optJSONObject(i).optString("id"));
              if(o!=null) try{ neu.optJSONObject(i).put("apiKey",o.optString("apiKey")); }catch(Exception ignored){}
            }
            data.root=restored; data.save(); toast("Riwayat dipulihkan"); showHome();
          }});
        }catch(final Exception e){ runOnUiThread(new Runnable(){ public void run(){ toast("Pulih gagal: "+e.getMessage()); }}); }
      }});
    }});
    body.addView(tv("\nKeluarga Meta",16,0xFF111B21,true));
    LinearLayout meta=row();
    String[][] apps={{"Facebook","https://facebook.com"},{"Instagram","https://instagram.com"},{"WhatsApp","https://whatsapp.com"},{"Messenger","https://messenger.com"},{"Threads","https://threads.net"}};
    for(final String[] a:apps){
      TextView t=tv(a[0],12,GREEN2,true); t.setPadding(dp(6),dp(8),dp(6),dp(8));
      t.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
        try{ startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(a[1]))); }catch(Exception ignored){}
      }});
      meta.addView(t);
    }
    body.addView(meta);
    TextView wm=tv("\nMultiakun AI v2.0\ndibuat oleh @airyaazetlist",13,GREY,false); wm.setGravity(Gravity.CENTER);
    body.addView(wm);
    root.addView(scroll(body)); setContentView(root);
  }
  void saveGh(EditText token,EditText repo){
    try{
      data.settings().put("ghToken",data.encrypt(token.getText().toString().trim()));
      data.settings().put("ghRepo",repo.getText().toString().trim());
    }catch(Exception ignored){}
    data.save();
  }
}
