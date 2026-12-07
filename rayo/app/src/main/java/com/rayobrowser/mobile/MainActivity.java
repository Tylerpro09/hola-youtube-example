package com.rayobrowser.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.net.http.SslError;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.SafeBrowsingResponse;
import android.webkit.SslErrorHandler;
import android.webkit.PermissionRequest;
import android.webkit.GeolocationPermissions;
import android.webkit.WebStorage;
import android.webkit.WebViewDatabase;
import android.webkit.URLUtil;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final String HOME = "about:blank";
    private static final int NAVY = Color.rgb(15,22,35);
    private static final int TEXT = Color.rgb(242,249,255);
    private static final String[] BLOCKED = {
        "doubleclick.net", "googlesyndication.com", "google-analytics.com",
        "taboola.com", "outbrain.com", "criteo.com", "adnxs.com"
    };
    private final ArrayList<WebView> tabs = new ArrayList<>();
    private WebView active;
    private EditText location;
    private FrameLayout page;
    private ProgressBar loading;
    private TextView tabCounter;
    private TextView securityBadge;
    private TextView status;
    private boolean blockTrackers = true;
    private long started;
    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(NAVY);
        getWindow().setNavigationBarColor(NAVY);
        WebView.setWebContentsDebuggingEnabled(false);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(NAVY);
        setContentView(root);
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(5),dp(3),dp(5),dp(3));
        root.addView(bar,new LinearLayout.LayoutParams(-1,dp(57)));
        textButton(bar,"‹",()->{if(active!=null&&active.canGoBack())active.goBack();});
        textButton(bar,"›",()->{if(active!=null&&active.canGoForward())active.goForward();});
        securityBadge = textButton(bar,"●",()->showSecurityInfo());
        securityBadge.setTextSize(13);
        securityBadge.setContentDescription("Detalles de seguridad de la página");
        location = new EditText(this);
        location.setSingleLine(true);
        location.setSelectAllOnFocus(true);
        location.setHint("Buscar o escribir URL");
        location.setTextSize(13);
        location.setTextColor(TEXT);
        location.setHintTextColor(0xff91a7b8);
        location.setPadding(dp(10),0,dp(10),0);
        location.setImeOptions(EditorInfo.IME_ACTION_GO);
        location.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        GradientDrawable round = new GradientDrawable();
        round.setColor(0xff273449);
        round.setCornerRadius(dp(17));
        location.setBackground(round);
        bar.addView(location,new LinearLayout.LayoutParams(0,dp(43),1));
        location.setOnEditorActionListener((v,id,event)->{
            if(id==EditorInfo.IME_ACTION_GO || (event!=null&&event.getKeyCode()==KeyEvent.KEYCODE_ENTER)){
                if(active!=null)active.loadUrl(resolve(location.getText().toString()));
                location.clearFocus();
                ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(location.getWindowToken(),0);
                return true;
            }
            return false;
        });
        tabCounter=textButton(bar,"1",()->showTabPicker());
        textButton(bar,"⋮",()->showMenu());
        loading = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        loading.setMax(100);
        loading.setVisibility(View.GONE);
        root.addView(loading,new LinearLayout.LayoutParams(-1,dp(3)));
        page = new FrameLayout(this);
        page.setBackgroundColor(Color.WHITE);
        root.addView(page,new LinearLayout.LayoutParams(-1,0,1));
        status = new TextView(this);
        status.setTextColor(0xffb0bdc9);
        status.setTextSize(11);
        status.setGravity(Gravity.CENTER);
        status.setText("Rayo Browser • Android WebView");
        root.addView(status,new LinearLayout.LayoutParams(-1,dp(21)));
        newTab(HOME);
    }

    private TextView textButton(LinearLayout bar,String text,Runnable action) {
        TextView b=new TextView(this);
        b.setText(text); b.setTextSize(22); b.setGravity(Gravity.CENTER); b.setTextColor(TEXT);
        bar.addView(b,new LinearLayout.LayoutParams(dp(37),dp(45)));
        b.setOnClickListener(v->action.run());
        return b;
    }
    private String resolve(String input) {
        String s=input.trim();
        if(s.length()==0)return HOME;
        if(s.startsWith("https://")||s.startsWith("http://"))return s;
        if(s.contains(" ")||!s.contains("."))
            return "https://www.google.com/search?q="+Uri.encode(s);
        return "https://"+s;
    }
    private void newTab(String url) {
        if(tabs.size()>=10){toast("Máximo 10 pestañas");return;}
        WebView web=new WebView(this);
        WebSettings settings=web.getSettings();
        settings.setJavaScriptEnabled(true);
        // Popup scripts cannot launch windows without an explicit browser action.
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setDomStorageEnabled(true);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setSafeBrowsingEnabled(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setGeolocationEnabled(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setSaveFormData(false);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest request){
                String scheme=request.getUrl().getScheme();
                if("https".equalsIgnoreCase(scheme)||"http".equalsIgnoreCase(scheme))return false;
                if("mailto".equalsIgnoreCase(scheme)||"tel".equalsIgnoreCase(scheme)){
                    if(!request.hasGesture())return true;
                    Uri externalUrl=request.getUrl();
                    new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Abrir otra aplicación")
                        .setMessage("Esta página quiere abrir una aplicación para: "+scheme+".")
                        .setNegativeButton("Cancelar",null)
                        .setPositiveButton("Abrir",(dialog,which)->{
                            try{startActivity(new Intent(Intent.ACTION_VIEW,externalUrl));}
                            catch(Exception ignored){toast("No hay app compatible");}
                        }).show();
                } else if(request.isForMainFrame() && request.hasGesture()){
                    toast("Enlace externo no admitido");
                }
                return true;
            }
            @Override public void onReceivedSslError(WebView w,SslErrorHandler handler,SslError error){
                // No proceed() option for broken HTTPS certificates.
                handler.cancel();
                if(w==active){
                    status.setText("Certificado HTTPS inválido: conexión cancelada");
                    toast("Página HTTPS bloqueada por certificado inválido");
                }
            }
            @Override public void onSafeBrowsingHit(WebView w,WebResourceRequest request,
                                                    int threatType,SafeBrowsingResponse response){
                // Never bypass Google's malware/phishing detection.
                response.backToSafety(false);
                if(w==active)toast("Sitio peligroso bloqueado por Safe Browsing");
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest request){
                if(!blockTrackers||request.isForMainFrame())return null;
                String host=request.getUrl().getHost();
                if(host!=null){
                    host=host.toLowerCase(Locale.ROOT);
                    for(String blocked:BLOCKED)if(host.equals(blocked)||host.endsWith("."+blocked))
                        return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
                }
                return null;
            }
            @Override public void onPageStarted(WebView w,String url,android.graphics.Bitmap icon){
                if(w==active){
                    started=SystemClock.elapsedRealtime();
                    if(!location.hasFocus())location.setText(url);
                    updateSecurityBadge(url);
                    loading.setVisibility(View.VISIBLE);
                }
            }
            @Override public void onPageFinished(WebView w,String url){
                if(w==active){
                    if(!location.hasFocus())location.setText(url);
                    updateSecurityBadge(url);
                    loading.setVisibility(View.GONE);
                    status.setText("Carga aproximada: "+(SystemClock.elapsedRealtime()-started)+" ms");
                }
            }
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public void onPermissionRequest(PermissionRequest request){
                // Deny camera, microphone and other website permissions by default.
                request.deny();
            }
            @Override public void onGeolocationPermissionsShowPrompt(String origin,
                    GeolocationPermissions.Callback callback){
                callback.invoke(origin,false,false);
            }
            @Override public void onProgressChanged(WebView w,int progress){
                if(w==active){loading.setProgress(progress);if(progress>=100)loading.setVisibility(View.GONE);}
            }
        });
        web.setDownloadListener((link,agent,disposition,mime,size)->{
            Uri target=Uri.parse(link);
            String scheme=target.getScheme();
            if(!"https".equalsIgnoreCase(scheme)&&!"http".equalsIgnoreCase(scheme)){
                toast("Descarga no admitida");return;
            }
            String name=URLUtil.guessFileName(link,disposition,mime);
            if(name==null||name.trim().isEmpty())name="descarga";
            final String safeName=name;
            final String host=target.getHost()==null?"desconocido":target.getHost();
            String lower=name.toLowerCase(Locale.ROOT);
            boolean executable=lower.endsWith(".apk")||lower.endsWith(".exe")||
                lower.endsWith(".msi")||lower.endsWith(".bat")||
                lower.endsWith(".cmd")||lower.endsWith(".ps1")||
                lower.endsWith(".jar")||lower.endsWith(".sh");
            boolean insecure="http".equalsIgnoreCase(scheme);
            String message="Archivo: "+safeName+"\\nServidor: "+host+
                (insecure?"\\nAdvertencia: transferencia HTTP sin cifrado.":"")+
                (executable?"\\nAdvertencia: archivo ejecutable.":"")+
                "\\nRayo no analiza archivos con antivirus.";
            new AlertDialog.Builder(MainActivity.this)
                .setTitle("Confirmar descarga")
                .setMessage(message)
                .setNegativeButton("Cancelar",null)
                .setPositiveButton("Descargar",(dialog,which)->{
                    try{
                        DownloadManager.Request req=new DownloadManager.Request(target);
                        req.setTitle(safeName);
                        req.setMimeType(mime);
                        req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,safeName);
                        req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                        if(agent!=null)req.addRequestHeader("User-Agent",agent);
                        String cookie=CookieManager.getInstance().getCookie(link);
                        if(cookie!=null)req.addRequestHeader("Cookie",cookie);
                        ((DownloadManager)getSystemService(Context.DOWNLOAD_SERVICE)).enqueue(req);
                        toast("Descargando "+safeName);
                    }catch(Exception exception){toast("No se pudo descargar");}
                }).show();
        });
        tabs.add(web);
        switchTab(web);
        web.loadUrl(url);
    }
    private void switchTab(WebView web){
        if(active!=null&&active!=web)active.onPause();
        page.removeAllViews();
        if(web.getParent() instanceof ViewGroup)((ViewGroup)web.getParent()).removeView(web);
        active=web;
        page.addView(web,new FrameLayout.LayoutParams(-1,-1));
        active.onResume();
        tabCounter.setText(String.valueOf(tabs.size()));
        if(active.getUrl()!=null)location.setText(active.getUrl());
        updateSecurityBadge(active.getUrl());
    }
    private void showTabPicker(){
        PopupMenu menu=new PopupMenu(this,tabCounter);
        for(int i=0;i<tabs.size();i++){
            WebView w=tabs.get(i);
            String title=w.getTitle();
            if(title==null||title.isEmpty())title="Pestaña "+(i+1);
            if(title.length()>26)title=title.substring(0,26)+"…";
            menu.getMenu().add(0,i,i,(w==active?"✓ ":"")+title);
        }
        menu.getMenu().add(1,99,99,"+ Nueva pestaña");
        menu.setOnMenuItemClickListener(item->{
            if(item.getGroupId()==1)newTab(HOME);
            else switchTab(tabs.get(item.getItemId()));
            return true;
        });
        menu.show();
    }
    private void showMenu(){
        View anchor=tabCounter;
        PopupMenu menu=new PopupMenu(this,anchor);
        menu.getMenu().add(0,1,1,"Nueva pestaña");
        menu.getMenu().add(0,2,2,"Recargar");
        menu.getMenu().add(0,3,3,"Compartir");
        menu.getMenu().add(0,4,4,blockTrackers?"Desactivar bloqueo":"Activar bloqueo");
        menu.getMenu().add(0,5,5,"Cerrar pestaña");
        menu.getMenu().add(0,6,6,"Inicio");
        menu.getMenu().add(0,7,7,"Borrar datos de navegación");
        menu.getMenu().add(0,8,8,"Privacidad y HTTP");
        menu.getMenu().add(0,9,9,"Seguridad de la conexión");
        menu.setOnMenuItemClickListener(item->{
            switch(item.getItemId()){
                case 1:newTab(HOME);break;
                case 2:active.reload();break;
                case 3:
                    Intent send=new Intent(Intent.ACTION_SEND);
                    send.setType("text/plain");
                    send.putExtra(Intent.EXTRA_TEXT,active.getUrl());
                    startActivity(Intent.createChooser(send,"Compartir página"));
                    break;
                case 4:blockTrackers=!blockTrackers;toast(blockTrackers?"Bloqueo activado":"Bloqueo desactivado");break;
                case 5:
                    if(tabs.size()>1){
                        WebView closing=active;
                        int index=tabs.indexOf(closing);
                        tabs.remove(closing);
                        switchTab(tabs.get(Math.max(0,index-1)));
                        closing.destroy();
                    }else active.loadUrl(HOME);
                    break;
                case 6:active.loadUrl(HOME);break;
                case 7:clearBrowsingData();break;
                case 8:showPrivacyInfo();break;
                case 9:showSecurityInfo();break;
            }
            return true;
        });
        menu.show();
    }
    private void updateSecurityBadge(String url){
        if(securityBadge==null)return;
        if(url!=null && url.toLowerCase(Locale.ROOT).startsWith("https://")){
            securityBadge.setText("TLS");
            securityBadge.setTextColor(0xff83efc2);
        }else if(url!=null && url.toLowerCase(Locale.ROOT).startsWith("http://")){
            securityBadge.setText("HTTP");
            securityBadge.setTextColor(0xffffcf79);
        }else{
            securityBadge.setText("●");
            securityBadge.setTextColor(TEXT);
        }
    }
    private void showSecurityInfo(){
        String url=active==null?null:active.getUrl();
        boolean https=url!=null&&url.toLowerCase(Locale.ROOT).startsWith("https://");
        boolean http=url!=null&&url.toLowerCase(Locale.ROOT).startsWith("http://");
        String message=https?
            "Esta conexión usa HTTPS. El cifrado no garantiza que el sitio sea confiable.":
            http?"Esta conexión HTTP no está cifrada. Rayo la permite, pero la red puede ver o modificar datos.":
            "Página local o sin conexión HTTP/HTTPS.";
        String site=url==null?"Sin página":url;
        new AlertDialog.Builder(this)
            .setTitle("Seguridad de la página")
            .setMessage(message+"\\n\\n"+site+"\\n\\nSafe Browsing permanece activo; los certificados HTTPS inválidos se rechazan.")
            .setPositiveButton("Cerrar",null).show();
    }
    private void showPrivacyInfo(){
        new AlertDialog.Builder(this)
            .setTitle("Privacidad de Rayo")
            .setMessage("HTTP y HTTPS están permitidos. HTTP no cifra el tráfico; " +
                "puede ser observado o modificado en la red. " +
                "Los recursos HTTP incrustados en páginas HTTPS se restringen.\n\n" +
                "Rayo bloquea algunos rastreadores y las cookies de terceros, " +
                "deniega permisos sensibles y no envía telemetría propia. " +
                "Los sitios, Android y el motor WebView pueden seguir observando datos. " +
                "Esto no garantiza anonimato absoluto.")
            .setPositiveButton("Entendido",null).show();
    }
    private void clearBrowsingData(){
        new AlertDialog.Builder(this)
            .setTitle("Borrar datos de navegación")
            .setMessage("Se cerrarán las páginas abiertas y se borrarán cookies, caché, " +
                "almacenamiento local e historial de las pestañas.")
            .setNegativeButton("Cancelar",null)
            .setPositiveButton("Borrar",(dialog,which)->{
                for(WebView web:tabs){
                    web.loadUrl("about:blank");
                    web.clearHistory();
                    web.clearFormData();
                    web.clearSslPreferences();
                    web.clearCache(true);
                }
                WebStorage.getInstance().deleteAllData();
                WebViewDatabase db=WebViewDatabase.getInstance(this);
                db.clearHttpAuthUsernamePassword();
                db.clearFormData();
                CookieManager.getInstance().removeAllCookies(value->{
                    CookieManager.getInstance().flush();
                    toast("Datos de navegación borrados");
                });
            }).show();
    }
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
    @Override public void onBackPressed(){
        if(active!=null&&active.canGoBack())active.goBack();
        else super.onBackPressed();
    }
    @Override protected void onDestroy(){
        for(WebView web:tabs)web.destroy();
        tabs.clear();
        super.onDestroy();
    }
}
