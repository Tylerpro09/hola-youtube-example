using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;
using System.Media;
using System.Drawing;
using System.Windows.Forms;
using System.IO;

namespace RayoBrowser;
internal static class Program {
    [STAThread] static void Main() {
        ApplicationConfiguration.Initialize();
        Application.Run(new Browser());
    }
}
sealed class Browser : Form {
    readonly TabControl tabs = new(){Dock=DockStyle.Fill};
    readonly TextBox url = new(){Dock=DockStyle.Fill,Font=new Font("Segoe UI",11)};
    readonly Label status = new(){Dock=DockStyle.Fill,ForeColor=Color.White,Text="Rayo"};
    readonly Button mute = new(){Text="Silenciar",Dock=DockStyle.Fill};
    readonly Button security = new(){Text="Conexión",Dock=DockStyle.Fill};
    readonly string profile = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"RayoBrowser","Profile");
    CoreWebView2Environment? env;
    bool sounds=false, trackers=true, creating=false, allMuted=false;
    static readonly string[] blocked={"doubleclick.net","googlesyndication.com","google-analytics.com","criteo.com","adnxs.com"};
    WebView2? Current => tabs.SelectedTab?.Controls.OfType<WebView2>().FirstOrDefault();
    public Browser(){
        Text="Rayo Browser PC"; Size=new Size(1280,800); MinimumSize=new Size(760,480);
        BackColor=Color.FromArgb(17,24,39); StartPosition=FormStartPosition.CenterScreen;
        var root=new TableLayoutPanel{Dock=DockStyle.Fill,ColumnCount=1,RowCount=3};
        root.RowStyles.Add(new RowStyle(SizeType.Absolute,44)); root.RowStyles.Add(new RowStyle(SizeType.Percent,100)); root.RowStyles.Add(new RowStyle(SizeType.Absolute,25));
        var bar=new TableLayoutPanel{Dock=DockStyle.Fill,ColumnCount=9,RowCount=1};
        foreach(var w in new[]{38,38,38})bar.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,w));
        bar.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,100));
        foreach(var w in new[]{80,76,38,38,45})bar.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,w));
        void Add(string text,int col,Action action){var b=new Button{Text=text,Dock=DockStyle.Fill};b.Click+=(_,_)=>{Cue();action();};bar.Controls.Add(b,col,0);}
        Add("‹",0,()=>{if(Current?.CoreWebView2?.CanGoBack==true)Current.CoreWebView2.GoBack();});
        Add("›",1,()=>{if(Current?.CoreWebView2?.CanGoForward==true)Current.CoreWebView2.GoForward();});
        Add("⟳",2,()=>Current?.CoreWebView2?.Reload());
        bar.Controls.Add(url,3,0);bar.Controls.Add(security,4,0);bar.Controls.Add(mute,5,0);
        Add("+",6,async()=>await NewTab());Add("×",7,async()=>await CloseTab());
        var menu=new ContextMenuStrip();
        var uiSounds=new ToolStripMenuItem("Sonidos de interfaz"){CheckOnClick=true};uiSounds.CheckedChanged+=(_,_)=>{sounds=uiSounds.Checked;Cue();};menu.Items.Add(uiSounds);
        var masterMute=new ToolStripMenuItem("Silenciar todas las pestañas"){CheckOnClick=true};masterMute.CheckedChanged+=(_,_)=>{allMuted=masterMute.Checked;foreach(TabPage p in tabs.TabPages){var v=p.Controls.OfType<WebView2>().FirstOrDefault();if(v?.CoreWebView2!=null)v.CoreWebView2.IsMuted=allMuted;}RefreshUi();};menu.Items.Add(masterMute);
        var filter=new ToolStripMenuItem("Bloqueo básico de rastreadores"){CheckOnClick=true,Checked=true};filter.CheckedChanged+=(_,_)=>trackers=filter.Checked;menu.Items.Add(filter);
        menu.Items.Add("Borrar datos de navegación",null,async(_,_)=>{if(MessageBox.Show("¿Borrar cookies, historial y caché del perfil?","Privacidad",MessageBoxButtons.YesNo)==DialogResult.Yes){try{if(Current?.CoreWebView2 is {} c)await c.Profile.ClearBrowsingDataAsync();status.Text="Datos borrados";}catch(Exception ex){status.Text=ex.Message;}}});
        menu.Items.Add("Inicio",null,(_,_)=>Navigate("about:blank"));
        var more=new Button{Text="⋮",Dock=DockStyle.Fill};more.Click+=(_,_)=>menu.Show(more,0,more.Height);bar.Controls.Add(more,8,0);
        mute.Click+=(_,_)=>{if(!allMuted&&Current?.CoreWebView2 is {} c)c.IsMuted=!c.IsMuted;RefreshUi();Cue();};
        security.Click+=(_,_)=>MessageBox.Show(this,(Current?.Source?.Scheme=="http"?"HTTP permitido, sin cifrado.":Current?.Source?.Scheme=="https"?"HTTPS: cifrado no equivale a sitio confiable.":"Página local.")+"\nLos certificados HTTPS inválidos se rechazan.","Seguridad");
        url.KeyDown+=(_,e)=>{if(e.KeyCode==Keys.Enter){e.SuppressKeyPress=true;Navigate(Resolve(url.Text));}};
        tabs.SelectedIndexChanged+=(_,_)=>RefreshUi();
        root.Controls.Add(bar,0,0);root.Controls.Add(tabs,0,1);root.Controls.Add(status,0,2);Controls.Add(root);
        Shown+=async(_,_)=>{try{env=await CoreWebView2Environment.CreateAsync(userDataFolder:profile);await NewTab();}catch(Exception ex){MessageBox.Show("No se pudo iniciar WebView2. Instala el runtime oficial de Microsoft.\n"+ex.Message,"Rayo");}};
    }
    void Cue(){if(sounds)SystemSounds.Asterisk.Play();}
    static bool Allowed(string s)=>s=="about:blank"||(Uri.TryCreate(s,UriKind.Absolute,out var u)&&(u.Scheme=="http"||u.Scheme=="https"));
    static string Resolve(string s){s=s.Trim();if(s.Length==0)return "about:blank";if(Allowed(s))return s;if(!s.Contains(' ')&&(s.Contains('.')||s.StartsWith("localhost"))&&Uri.TryCreate("https://"+s,UriKind.Absolute,out var u))return u.AbsoluteUri;return "https://www.google.com/search?q="+Uri.EscapeDataString(s);}
    void Navigate(string s){if(Allowed(s)&&Current?.CoreWebView2 is {} c)c.Navigate(s);}
    async Task NewTab(string start="about:blank"){
        if(env==null||creating||tabs.TabCount>=30)return;creating=true;
        var p=new TabPage("Nueva pestaña");var v=new WebView2{Dock=DockStyle.Fill};p.Controls.Add(v);tabs.TabPages.Add(p);tabs.SelectedTab=p;
        try{
            await v.EnsureCoreWebView2Async(env);var c=v.CoreWebView2;
            c.Settings.AreDevToolsEnabled=false;c.Settings.IsPasswordAutosaveEnabled=false;c.Settings.IsGeneralAutofillEnabled=false;c.Settings.IsWebMessageEnabled=false;c.Settings.AreHostObjectsAllowed=false;
            c.Profile.PreferredTrackingPreventionLevel=CoreWebView2TrackingPreventionLevel.Strict;
            c.IsMuted=allMuted;
            c.NavigationStarting+=(_,e)=>{if(!Allowed(e.Uri))e.Cancel=true;};
            c.ServerCertificateErrorDetected+=(_,e)=>{e.Action=CoreWebView2ServerCertificateErrorAction.Cancel;status.Text="Certificado no válido";};
            c.PermissionRequested+=(_,e)=>{e.State=CoreWebView2PermissionState.Deny;};
            c.NewWindowRequested+=(_,e)=>{e.Handled=true;if(e.IsUserInitiated&&Allowed(e.Uri)){var s=e.Uri;BeginInvoke(new Action(async()=>await NewTab(s)));}};
            c.AddWebResourceRequestedFilter("*",CoreWebView2WebResourceContext.All);
            c.WebResourceRequested+=(_,e)=>{if(trackers&&Uri.TryCreate(e.Request.Uri,UriKind.Absolute,out var u)&&blocked.Any(b=>u.Host.Equals(b,StringComparison.OrdinalIgnoreCase)||u.Host.EndsWith("."+b,StringComparison.OrdinalIgnoreCase)))e.Response=env.CreateWebResourceResponse(null,403,"Blocked","Content-Type: text/plain");};
            c.DownloadStarting+=(_,e)=>{var d=e.GetDeferral();try{var link=e.DownloadOperation.Uri;var name=Path.GetFileName(e.ResultFilePath);if(!Allowed(link)||MessageBox.Show(this,"Archivo: "+name+"\nOrigen: "+link+"\nRayo no incluye antivirus. ¿Descargar?","Descarga",MessageBoxButtons.YesNo,MessageBoxIcon.Warning)!=DialogResult.Yes)e.Cancel=true;}finally{d.Complete();}};
            c.DocumentTitleChanged+=(_,_)=>UpdateTab(p,c);
            c.IsDocumentPlayingAudioChanged+=(_,_)=>UpdateTab(p,c);
            c.IsMutedChanged+=(_,_)=>UpdateTab(p,c);
            c.SourceChanged+=(_,_)=>{if(Current==v)RefreshUi();};
            c.NavigationCompleted+=(_,e)=>{if(Current==v){RefreshUi();status.Text=e.IsSuccess?"Página cargada":"No se pudo cargar la página";}};
            c.ProcessFailed+=(_,_)=>{if(Current==v)status.Text="El proceso web falló. Recarga o abre otra pestaña.";};
            c.Navigate(start);UpdateTab(p,c);RefreshUi();
        }catch(Exception ex){status.Text=ex.Message;tabs.TabPages.Remove(p);p.Dispose();}finally{creating=false;}
    }
    void UpdateTab(TabPage p,CoreWebView2 c){string title=string.IsNullOrWhiteSpace(c.DocumentTitle)?"Nueva pestaña":c.DocumentTitle;if(title.Length>30)title=title[..30]+"…";p.Text=(c.IsMuted?"🔇 ":c.IsDocumentPlayingAudio?"🔊 ":"")+title;RefreshUi();}
    void RefreshUi(){var c=Current?.CoreWebView2;if(c==null)return;if(!url.Focused)url.Text=c.Source;security.Text=c.Source.StartsWith("https://")?"HTTPS":c.Source.StartsWith("http://")?"HTTP":"Local";mute.Text=c.IsMuted?"Activar":"Silenciar";mute.Enabled=!allMuted;}
    async Task CloseTab(){if(creating||tabs.SelectedTab==null)return;var p=tabs.SelectedTab;tabs.TabPages.Remove(p);p.Dispose();if(tabs.TabCount==0)await NewTab();}
}