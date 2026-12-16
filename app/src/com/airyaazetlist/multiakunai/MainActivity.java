package com.airyaazetlist.multiakunai;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import android.widget.Toast;
public class MainActivity extends Activity {
  WebView web; ValueCallback<Uri[]> fileCb;
  protected void onCreate(Bundle b){ super.onCreate(b);
    if(Build.VERSION.SDK_INT>=33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
    web=new WebView(this); setContentView(web);
    WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
    s.setAllowFileAccess(true); s.setMediaPlaybackRequiresUserGesture(false);
    web.addJavascriptInterface(new Bridge(),"Android");
    web.setWebChromeClient(new WebChromeClient(){
      public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){
        fileCb=cb; Intent i=p.createIntent(); i.addCategory(Intent.CATEGORY_OPENABLE);
        try{ startActivityForResult(i,42);}catch(Exception e){ fileCb=null; return false;} return true; }
    });
    web.setWebViewClient(new WebViewClient(){
      public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
        String u=r.getUrl().toString();
        if(u.startsWith("file:///android_asset/")) return false;
        try{ startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u))); }catch(Exception e){}
        return true; }
    });
    web.loadUrl("file:///android_asset/index.html");
  }
  protected void onActivityResult(int req,int res,Intent d){ super.onActivityResult(req,res,d);
    if(req==42&&fileCb!=null){ fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res,d)); fileCb=null; } }
  public void onBackPressed(){ if(web.canGoBack()) web.goBack(); else super.onBackPressed(); }
  public class Bridge{
    @JavascriptInterface public void notify(String title,String text){
      NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
      if(Build.VERSION.SDK_INT>=26) nm.createNotificationChannel(new NotificationChannel("chat","Chat AI",NotificationManager.IMPORTANCE_DEFAULT));
      Notification.Builder nb=Build.VERSION.SDK_INT>=26?new Notification.Builder(MainActivity.this,"chat"):new Notification.Builder(MainActivity.this);
      nb.setSmallIcon(android.R.drawable.ic_dialog_email).setContentTitle(title).setContentText(text).setAutoCancel(true);
      nm.notify((int)(System.currentTimeMillis()%100000),nb.build());
    }
    @JavascriptInterface public void toast(String t){ runOnUiThread(()->Toast.makeText(MainActivity.this,t,Toast.LENGTH_SHORT).show()); }
  }
}
