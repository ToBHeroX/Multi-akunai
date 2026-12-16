package com.airyaazetlist.multiakunai;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;

/** Klien jaringan: API AI OpenAI-compatible, tempmail mail.tm, backup GitHub. */
public class Net {
  public interface Cb { void ok(String s); void err(String s); }
  public static void bg(final Runnable r){ new Thread(r).start(); }

  public static String http(String method,String url,Map<String,String> headers,String body) throws Exception {
    HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
    c.setRequestMethod(method); c.setConnectTimeout(30000); c.setReadTimeout(120000);
    c.setRequestProperty("User-Agent","MultiakunAI/2.0 (Android)");
    if(headers!=null) for(Map.Entry<String,String> e:headers.entrySet()) c.setRequestProperty(e.getKey(),e.getValue());
    if(body!=null){
      c.setDoOutput(true);
      if(c.getRequestProperty("Content-Type")==null) c.setRequestProperty("Content-Type","application/json");
      OutputStream os=c.getOutputStream(); os.write(body.getBytes("UTF-8")); os.close();
    }
    int code=c.getResponseCode();
    InputStream is=code>=400?c.getErrorStream():c.getInputStream();
    StringBuilder sb=new StringBuilder();
    if(is!=null){ BufferedReader br=new BufferedReader(new InputStreamReader(is,"UTF-8")); String l; while((l=br.readLine())!=null) sb.append(l); }
    if(code>=400) throw new Exception("HTTP "+code+": "+sb.toString());
    return sb.toString();
  }
  private static Map<String,String> h(String k,String v){ Map<String,String> m=new HashMap<String,String>(); if(k!=null)m.put(k,v); return m; }

  /** Kirim riwayat ke satu akun AI (endpoint OpenAI-compatible), balas teksnya. */
  public static String chat(Data data,JSONObject account,JSONArray history,String groupContext) throws Exception {
    String base=account.optString("baseUrl").replaceAll("/+$","");
    String key=data.decrypt(account.optString("apiKey"));
    if(key.isEmpty()) throw new Exception("Kunci akses akun "+account.optString("name")+" belum diisi");
    JSONArray msgs=new JSONArray();
    String persona=account.optString("persona");
    String sys="Kamu adalah "+account.optString("name")+" ("+account.optString("provider")+"). "
      +(persona.isEmpty()?"Jawab dengan kepribadianmu sendiri, bahasa Indonesia kasual.":persona)
      +(groupContext==null?"":"\n"+groupContext);
    msgs.put(new JSONObject().put("role","system").put("content",sys));
    int start=Math.max(0,history.length()-30);
    for(int i=start;i<history.length();i++){
      JSONObject m=history.optJSONObject(i); if(m==null) continue;
      String from=m.optString("from");
      if(from.equals("me")) msgs.put(new JSONObject().put("role","user").put("content",m.optString("text")));
      else if(from.equals(account.optString("id"))) msgs.put(new JSONObject().put("role","assistant").put("content",m.optString("text")));
      else msgs.put(new JSONObject().put("role","user").put("content","["+from+"]: "+m.optString("text")));
    }
    JSONObject body=new JSONObject();
    body.put("model",account.optString("model")); body.put("messages",msgs);
    Map<String,String> hd=h("Authorization","Bearer "+key);
    // Header tambahan Anthropic bila endpoint Claude
    if(base.contains("anthropic.com")){ hd.put("x-api-key",key); hd.put("anthropic-version","2023-06-01"); }
    String resp=http("POST",base+"/chat/completions",hd,body.toString());
    JSONObject r=new JSONObject(resp);
    JSONArray ch=r.optJSONArray("choices");
    if(ch==null||ch.length()==0) throw new Exception("Balasan kosong dari provider");
    JSONObject msg=ch.optJSONObject(0).optJSONObject("message");
    String text=msg==null?"":msg.optString("content");
    if(text.isEmpty()) throw new Exception("Balasan kosong dari provider");
    return text.trim();
  }

  // ---- Tempmail (mail.tm) ----
  public static JSONObject tempmailCreate() throws Exception {
    String dom=new JSONObject(http("GET","https://api.mail.tm/domains",null,null))
      .optJSONArray("hydra:member").optJSONObject(0).optString("domain");
    String addr="user"+System.currentTimeMillis()%100000000+"@"+dom;
    String pass="Mk"+Data.newId()+"!9";
    JSONObject b=new JSONObject().put("address",addr).put("password",pass);
    http("POST","https://api.mail.tm/accounts",null,b.toString());
    JSONObject tok=new JSONObject(http("POST","https://api.mail.tm/token",null,b.toString()));
    JSONObject out=new JSONObject();
    out.put("address",addr); out.put("password",pass); out.put("token",tok.optString("token"));
    return out;
  }
  public static JSONArray tempmailInbox(String token) throws Exception {
    JSONObject r=new JSONObject(http("GET","https://api.mail.tm/messages",h("Authorization","Bearer "+token),null));
    JSONArray a=r.optJSONArray("hydra:member"); return a==null?new JSONArray():a;
  }
  public static JSONObject tempmailRead(String token,String id) throws Exception {
    return new JSONObject(http("GET","https://api.mail.tm/messages/"+id,h("Authorization","Bearer "+token),null));
  }

  // ---- Backup GitHub (Contents API, repo privat milik user) ----
  private static Map<String,String> gh(String token){
    Map<String,String> m=h("Authorization","Bearer "+token);
    m.put("Accept","application/vnd.github+json"); return m;
  }
  public static void githubBackup(String token,String repo,String path,String content) throws Exception {
    String url="https://api.github.com/repos/"+repo+"/contents/"+path;
    String sha=null;
    try{ sha=new JSONObject(http("GET",url,gh(token),null)).optString("sha",null); }catch(Exception ignored){}
    JSONObject b=new JSONObject();
    b.put("message","Backup Multiakun AI");
    b.put("content",android.util.Base64.encodeToString(content.getBytes("UTF-8"),android.util.Base64.NO_WRAP));
    if(sha!=null&&!sha.isEmpty()) b.put("sha",sha);
    http("PUT",url,gh(token),b.toString());
  }
  public static String githubRestore(String token,String repo,String path) throws Exception {
    JSONObject r=new JSONObject(http("GET","https://api.github.com/repos/"+repo+"/contents/"+path,gh(token),null));
    String b64=r.optString("content").replaceAll("\\s","");
    return new String(android.util.Base64.decode(b64,android.util.Base64.DEFAULT),"UTF-8");
  }
}
