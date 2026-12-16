package com.airyaazetlist.multiakunai;
import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import org.json.*;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

/** Penyimpanan lokal JSON + enkripsi kunci akses dengan Android Keystore. */
public class Data {
  private final SharedPreferences prefs;
  public JSONObject root;
  public Data(Context c){
    prefs=c.getSharedPreferences("multiakunai",Context.MODE_PRIVATE);
    try{ root=new JSONObject(prefs.getString("data","{}")); }catch(Exception e){ root=new JSONObject(); }
    ensure();
  }
  private void ensure(){
    try{
      if(!root.has("accounts")) root.put("accounts",new JSONArray());
      if(!root.has("groups")) root.put("groups",new JSONArray());
      if(!root.has("emails")) root.put("emails",new JSONArray());
      if(!root.has("messages")) root.put("messages",new JSONObject());
      if(!root.has("settings")) root.put("settings",new JSONObject());
      if(!root.has("tempmail")) root.put("tempmail",new JSONObject());
    }catch(Exception ignored){}
  }
  public void save(){ prefs.edit().putString("data",root.toString()).apply(); }
  public JSONArray accounts(){ return root.optJSONArray("accounts"); }
  public JSONArray groups(){ return root.optJSONArray("groups"); }
  public JSONArray emails(){ return root.optJSONArray("emails"); }
  public JSONObject settings(){ return root.optJSONObject("settings"); }
  public JSONObject tempmail(){ return root.optJSONObject("tempmail"); }
  public JSONArray messages(String chatId){
    JSONObject m=root.optJSONObject("messages");
    JSONArray a=m.optJSONArray(chatId);
    if(a==null){ a=new JSONArray(); try{m.put(chatId,a);}catch(Exception ignored){} }
    return a;
  }
  public void addMessage(String chatId,String from,String text){
    try{
      JSONObject o=new JSONObject();
      o.put("from",from); o.put("text",text); o.put("time",System.currentTimeMillis());
      messages(chatId).put(o); save();
    }catch(Exception ignored){}
  }
  public JSONObject find(JSONArray arr,String id){
    for(int i=0;i<arr.length();i++){ JSONObject o=arr.optJSONObject(i); if(o!=null&&id.equals(o.optString("id"))) return o; }
    return null;
  }
  public void remove(JSONArray arr,String id){
    for(int i=0;i<arr.length();i++){ JSONObject o=arr.optJSONObject(i); if(o!=null&&id.equals(o.optString("id"))){ arr.remove(i); break; } }
    save();
  }
  public static String newId(){ return Long.toHexString(System.currentTimeMillis())+Integer.toHexString((int)(Math.random()*0xffffff)); }

  // ---- Enkripsi API key / token (Android Keystore, AES-GCM) ----
  private SecretKey key() throws Exception {
    KeyStore ks=KeyStore.getInstance("AndroidKeyStore"); ks.load(null);
    if(ks.containsAlias("multiakunai")) return ((KeyStore.SecretKeyEntry)ks.getEntry("multiakunai",null)).getSecretKey();
    KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
    g.init(new KeyGenParameterSpec.Builder("multiakunai",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
      .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
    return g.generateKey();
  }
  public String encrypt(String plain){
    if(plain==null||plain.isEmpty()) return "";
    try{
      Cipher c=Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE,key());
      byte[] iv=c.getIV(); byte[] ct=c.doFinal(plain.getBytes("UTF-8"));
      byte[] out=new byte[iv.length+ct.length]; System.arraycopy(iv,0,out,0,iv.length); System.arraycopy(ct,0,out,iv.length,ct.length);
      return "enc:"+Base64.encodeToString(out,Base64.NO_WRAP);
    }catch(Exception e){ return ""; }
  }
  public String decrypt(String stored){
    if(stored==null||stored.isEmpty()) return "";
    if(!stored.startsWith("enc:")) return stored;
    try{
      byte[] all=Base64.decode(stored.substring(4),Base64.NO_WRAP);
      byte[] iv=new byte[12]; System.arraycopy(all,0,iv,0,12);
      Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
      c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,iv));
      return new String(c.doFinal(all,12,all.length-12),"UTF-8");
    }catch(Exception e){ return ""; }
  }
}
