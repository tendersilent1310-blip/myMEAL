package com.mymeal.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.webkit.*;
import java.io.*;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import java.nio.charset.StandardCharsets;
import org.json.*;

final class LiveUi {
    // A dedicated channel survives feature branch cleanup.
    private static final String URL_STRING="https://raw.githubusercontent.com/tendersilent1310-blip/myMEAL/mobile-live/app/src/main/assets/mobile-ui.json";
    private final MainActivity app;
    private final SharedPreferences cache;
    private JSONObject config;
    private boolean checking;

    LiveUi(MainActivity app) {
        this.app=app;
        cache=app.getSharedPreferences("mobile_ui",Context.MODE_PRIVATE);
        try { config=parse(cache.getString("document","")); }
        catch(Exception ignored){
            try(InputStream in=app.getAssets().open("mobile-ui.json")){ config=parse(read(in)); }
            catch(Exception e){throw new IllegalStateException(e);}
        }
    }

    String value(String key){return config.optString(key);}
    String tab(int i){return config.optJSONArray("tabs").optString(i);}
    String normalize(String text){return config.optJSONObject("aliases").optString(text,text);}

    private static String read(InputStream input) throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        byte[] buf=new byte[4096];
        int count;
        while((count=input.read(buf))!=-1){
            if(bytes.size()+count>262144)throw new IOException("UI too large");
            bytes.write(buf,0,count);
        }
        return bytes.toString("UTF-8");
    }

    private static JSONObject parse(String raw) throws JSONException {
        JSONObject obj=new JSONObject(raw);
        if(obj.getInt("schema")!=1 || obj.getJSONArray("tabs").length()!=4)throw new JSONException("schema");
        for(String key:new String[]{"version","brand","home","assistantHint"})
            if(obj.getString(key).trim().isEmpty())throw new JSONException(key);
        for(int i=0;i<4;i++)if(obj.getJSONArray("tabs").getString(i).trim().isEmpty())throw new JSONException("tab");
        obj.getJSONObject("aliases");
        return obj;
    }

    void refresh(){
        if(checking)return;
        checking=true;
        new Thread(()->{
            HttpsURLConnection connection=null;
            try{
                connection=(HttpsURLConnection)new URL(URL_STRING).openConnection();
                connection.setConnectTimeout(5000);connection.setReadTimeout(5000);
                connection.setInstanceFollowRedirects(false);
                connection.setUseCaches(false);
                if(connection.getResponseCode()!=200)return;
                String raw;
                try(InputStream in=connection.getInputStream()){raw=read(in);}
                JSONObject next=parse(raw);
                app.runOnUiThread(()->{
                    if(app.isDestroyed()||app.isFinishing()||next.toString().equals(config.toString()))return;
                    cache.edit().putString("document",raw).apply();
                    config=next;
                    if(app.tab==4)app.render();
                });
            }catch(Exception ignored){ /* The packaged or last validated interface remains available offline. */ }
            finally{
                if(connection!=null)connection.disconnect();
                app.runOnUiThread(()->checking=false);
            }
        },"meal-ui-refresh").start();
    }

    WebView home(){
        WebView view=new WebView(app);
        WebSettings settings=view.getSettings();
        settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);
        settings.setBlockNetworkLoads(true);settings.setJavaScriptEnabled(false);
        view.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest request){
                if(!request.isForMainFrame()||!request.hasGesture())return true;
                switch(request.getUrl().toString()){
                    case "mymeal:plan":app.tab=0;break;
                    case "mymeal:create":app.tab=1;break;
                    case "mymeal:history":app.tab=2;break;
                    case "mymeal:settings":app.tab=3;break;
                    default:return true;
                }
                app.currentScroll=null;app.render();return true;
            }
        });
        double[] sums=new double[4];
        for(int m=0;m<4;m++){double[] meal=app.sums(m);for(int j=0;j<4;j++)sums[j]+=meal[j];}
        String html=value("home").replace("{{date}}",app.day.toString())
                .replace("{{goal}}",String.valueOf(Math.round(app.db.getFloat("goal_k",2000))));
        String[] keys={"kcal","protein","carbs","fat"};
        for(int i=0;i<4;i++)html=html.replace("{{"+keys[i]+"}}",app.fmt(sums[i]));
        String head="<!doctype html><html lang='ko'><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><meta http-equiv='Content-Security-Policy' content=\"default-src 'none'; style-src 'unsafe-inline'; form-action 'none'; base-uri 'none'\">";
        view.loadDataWithBaseURL("https://mymeal.invalid/",head+html+"</html>","text/html","utf-8",null);
        return view;
    }
}
