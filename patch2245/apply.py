from pathlib import Path
import re, os
base=Path('decoded')
lock=next(base.glob('smali*/com/tzlil/player/ui/LockScreenActivity.smali'))
s=lock.read_text()
n='invoke-static {p0, p1}, Le/g;->a(Ld/m;Lo0/d;)V'
assert s.count(n)==1
lock.write_text(s.replace(n,n+'\n    invoke-static {p0}, Lcom/tzlil/patch/PlayerPanel;->install(Landroid/app/Activity;)V'))
svc=next(base.glob('smali*/com/tzlil/player/playback/PlaybackService.smali'))
s=svc.read_text()
for method,hook in [('onCreate','attach'),('onDestroy','detach')]:
    pattern=r'(?m)^\.method [^\n]* '+method+r'\(\)V\n.*?^\.end method'
    def insert(m):
        block=m.group()
        assert 'return-void' in block
        return block.replace('    return-void','    invoke-static {p0}, Lcom/tzlil/patch/PlayerPanel;->'+hook+'(Landroid/app/Service;)V\n    return-void')
    s,count=re.subn(pattern,insert,s,flags=re.S)
    assert count==1,method
# Task removal must not invoke the explicit stop command (closeOnSwipeAway).
# Preserve the original stopSelf path for paused sessions.
start=s.index(' onTaskRemoved(Landroid/content/Intent;)V')
end=s.index('.end method',start)
block=s[start:end]
a=block.index('    invoke-virtual {p0}, Lcom/tzlil/player/playback/PlaybackService;->k()LF4/b2;')
b=block.index('    :cond_0',a)
assert '->d0(Z)V' in block[:a] and '->e()V' in block[a:b] and '->E()Z' in block[b:]
s=s[:start]+block[:a]+block[b:]+s[end:]
svc.write_text(s)
manifest=base/'AndroidManifest.xml'
s=manifest.read_text().replace('</queries>', '''
        <intent><action android:name="android.intent.action.OPEN_DOCUMENT_TREE"/></intent>
        <intent><action android:name="com.estrongs.action.PICK_DIRECTORY"/></intent>
        <intent><action android:name="android.intent.action.GET_CONTENT"/><data android:mimeType="vnd.android.document/directory"/></intent>
        <intent><action android:name="android.intent.action.GET_CONTENT"/><data android:mimeType="resource/folder"/></intent>
        <intent><action android:name="org.openintents.action.PICK_DIRECTORY"/></intent>
        <intent><action android:name="android.intent.action.GET_CONTENT"/><data android:mimeType="inode/directory"/></intent>
    </queries>''')
if 'android.permission.SYSTEM_ALERT_WINDOW' not in s:
    s=s.replace('<application','<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW"/>\n    <application',1)
# Separate Android identity; retain original fully qualified Java classes.
old='com.tzlil.player'
new='com.tzlil.player.plus'
for suffix in ['.reports','.androidx-startup','.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION','.lock']:
    s=s.replace(old+suffix,new+suffix)
s=s.replace('android:label="@string/app_name"','android:label="צליל פלוס"')
manifest.write_text(s)
for p in base.glob('smali*/**/*.smali'):
    t=p.read_text()
    u=t
    for suffix in ['.reports','.androidx-startup','.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION','.lock']:
        u=u.replace('"'+old+suffix+'"','"'+new+suffix+'"')
    # Rewrite exact application ID constants, not Java class descriptors.
    u=u.replace('"'+old+'"','"'+new+'"')
    if u!=t: p.write_text(u)
y=base/'apktool.yml'
t=y.read_text()
if re.search(r'(?m)^  renameManifestPackage:',t):
    t=re.sub(r'(?m)^  renameManifestPackage:.*$', '  renameManifestPackage: '+new,t)
elif re.search(r'(?m)^packageInfo:[ \t]*$',t):
    t=re.sub(r'(?m)^packageInfo:[ \t]*$', 'packageInfo:\n  renameManifestPackage: '+new,t)
else:
    raise RuntimeError('Missing packageInfo in apktool.yml')
# Maintain Android update order without editing the original release.
code = int(os.environ['PLUS_VERSION_CODE'])
assert 160 < code <= 2100000000
t, count = re.subn(r'(?m)^  versionCode: 160$', f'  versionCode: {code}', t)
assert count == 1
y.write_text(t)

def patch(name, before, after):
    path=next(base.glob('smali*/'+name+'.smali'))
    text=path.read_text()
    assert text.count(before)==1, name
    path.write_text(text.replace(before,after))

boundary='iput-boolean v14, v11, Lj2/F;->P:Z'
patch('j2/F',boundary,boundary+'\n    invoke-static {v11}, Lcom/tzlil/patch/PlayerPanel;->pausedAtEnd(Ljava/lang/Object;)V')
picker='Lcom/tzlil/patch/TreeGrant;->'
intent='Landroid/content/Intent;'
start='const-string v0, "android.intent.action.OPEN_DOCUMENT_TREE"'
path=next(base.glob('smali*/h/b.smali'))
text=path.read_text()
i=text.index(start)
i=text.index('-><init>(Ljava/lang/String;)V',i)
i=text.index('\n',i)
text=text[:i]+'\n    invoke-static {p1}, '+picker+'prepare('+intent+')V'+text[i:]
i=text.index(':pswitch_5',text.index('.method public final I('))
j=text.index(':pswitch_6',i)
get='invoke-virtual {p1}, '+intent+'->getData()Landroid/net/Uri;'
assert text[i:j].count(get)==1
path.write_text(text[:i]+text[i:j].replace(get,'invoke-static {p1}, '+picker+'result('+intent+')Landroid/net/Uri;')+text[j:])
# Only guard writable destinations. Library scanning keeps its read-only contract.
for name,condition in [('I4/Ag',5),('I4/b4',4)]:
    guard='if-eqz p1, :cond_'+str(condition)
    patch(name,guard,guard+'\n    invoke-static {v4, p1}, '+picker+
          'destination(Landroid/content/Context;Landroid/net/Uri;)Landroid/net/Uri;\n    move-result-object p1\n    '+guard)

icon=base/'res/drawable/ic_launcher_fg.xml'
assert 'M62,30v30.6' in icon.read_text()
for name in ('ic_launcher_fg.xml','ic_launcher_bg.xml'):
    icon.with_name(name).write_bytes((Path(__file__).parent/'res/drawable'/name).read_bytes())

# The service already checks the user's lock-screen preference and playback
# before entering the Android 10+ notification path. Keep that fallback.
entry=':cond_12\n    const-class v0, Landroid/app/NotificationManager;'
patch('H4/E0',entry,':cond_12\n    invoke-static {v4, p1}, Lcom/tzlil/patch/PlayerPanel;->prepareLock(Landroid/app/Service;Landroid/content/Intent;)V\n    const-class v0, Landroid/app/NotificationManager;')

# Returning to the library ends external floating mode.
resume='invoke-super {p0}, Landroid/app/Activity;->onResume()V'
patch('com/tzlil/player/ui/MainActivity',resume,resume+'\n    invoke-static {p0}, Lcom/tzlil/patch/PlayerPanel;->mainResumed(Landroid/app/Activity;)V')

# Both initial and singleTask deliveries use j(). Wait for the native resolver's
# track, not merely for an arbitrary item that may already be playing.
outside='Lcom/tzlil/patch/ExternalAudio;->'
read_uri='invoke-virtual {p1}, Landroid/content/Intent;->getData()Landroid/net/Uri;'
patch('com/tzlil/player/ui/OpenWithActivity',read_uri,
    'invoke-static {p0, p1}, '+outside+'received(Landroid/app/Activity;Landroid/content/Intent;)V\n    '+read_uri)
created='invoke-direct {v1, v0, p1, v2}, LH4/N1;-><init>(LH4/x2;LF4/j3;LP4/d;)V'
patch('I4/jc',created,created+'''
    iget-object v2, p0, LI4/jc;->r:Lcom/tzlil/player/ui/OpenWithActivity;
    iget-object v3, p0, LI4/jc;->s:Landroid/net/Uri;
    invoke-static {v2, v3, p1}, Lcom/tzlil/patch/ExternalAudio;->resolved(Landroid/app/Activity;Landroid/net/Uri;Ljava/lang/Object;)V
    const/4 v2, 0x0''')

# Match the original tzlil.FAV session command and controller coroutine.
assert 'LH4/t2;-><init>(LH4/x2;LF4/j3;LP4/d;)V' in next(base.glob('smali*/g3/y0.smali')).read_text()
svc.write_text(svc.read_text()+'''
.method public plusFavorite()V
    .locals 5
    invoke-virtual {p0}, Lcom/tzlil/player/playback/PlaybackService;->h()LH4/x2;
    move-result-object v0
    iget-object v1, v0, LH4/x2;->u:Lm5/J;
    invoke-virtual {v1}, Lm5/J;->getValue()Ljava/lang/Object;
    move-result-object v1
    check-cast v1, LH4/z2;
    iget-object v1, v1, LH4/z2;->a:LF4/j3;
    if-eqz v1, :done
    new-instance v2, LH4/t2;
    const/4 v3, 0x0
    invoke-direct {v2, v0, v1, v3}, LH4/t2;-><init>(LH4/x2;LF4/j3;LP4/d;)V
    iget-object v0, v0, LH4/x2;->f:Lp5/c;
    const/4 v4, 0x3
    invoke-static {v0, v3, v3, v2, v4}, Lj5/A;->t(Lj5/y;LP4/g;Lj5/z;LY4/e;I)Lj5/q0;
    :done
    return-void
.end method
''')

# Never compose the stock popup before deciding how to handle this delivery.
host=next(base.glob('smali*/com/tzlil/player/ui/OpenWithActivity.smali'))
s=host.read_text()
i=s.index('    new-instance p1, LI4/ic;',s.index(' onCreate('))
j=s.index('    return-void',i)
popup=s[i:j]
assert 'Le/g;->a(' in popup and '    :' not in popup
route='    invoke-static {p0}, '+outside+'route(Landroid/app/Activity;)V\n'
s=s[:i]+route+s[j:]
j=s.index('    return-void',s.index(' onNewIntent('))
s=s[:j]+route+s[j:]
host.write_text(s+'\n.method public plusPopup()V\n    .locals 4\n'+popup.replace('p1','v3')+'    return-void\n.end method\n')

# Both tab layouts share this pager. Capture the actual filtered, ordered list.
patch('I/b','# instance fields','# instance fields\n.field public plusTabs:Ljava/util/List;')
anchor='iput-object p1, p0, LI4/mf;->m:Ljava/util/List;'
patch('I4/mf',anchor,anchor+'\n    iput-object p1, p2, LI/b;->plusTabs:Ljava/util/List;')
pager=next(base.glob('smali*/I/b.smali'))
pager.write_text(pager.read_text()+'''
.method public plusReselect(LI4/m1;I)V
    .locals 2
    iget-object v0, p0, LI/b;->plusTabs:Ljava/util/List;
    if-eqz v0, :done
    sget-object v1, LF4/w3;->p:LF4/w3;
    invoke-interface {v0, v1}, Ljava/util/List;->indexOf(Ljava/lang/Object;)I
    move-result v0
    if-ltz v0, :done
    if-ne v0, p2, :done
    const/4 v0, 0x0
    invoke-virtual {p1, v0}, LI4/m1;->i0(Ljava/lang/String;)V
    :done
    return-void
.end method
''')
anchor='iget-object v0, p0, LI4/nf;->n:LI4/m1;'
patch('I4/nf',anchor,'move-object v3, v0\n    '+anchor+'\n    invoke-virtual {v3, v0, v2}, LI/b;->plusReselect(LI4/m1;I)V')
anchor='iget-object v0, v0, LI4/m1;->q:Lg0/e0;'
patch('F4/y2',anchor,'invoke-virtual {v2, v0, v3}, LI/b;->plusReselect(LI4/m1;I)V\n    '+anchor)

# Keep exact path and URI matches. A basename alone may identify a different file.
resolver=next(base.glob('smali*/I4/V2.smali'))
s=resolver.read_text()
i=s.index('.method public static final Q1(')
j=s.index('.end method',i)
part=s[i:j]
assert part.count('    :cond_a\n')==part.count('    :cond_11\n')==1
part=part.replace('    :cond_a\n','''    :cond_a
    invoke-static {v3, v4}, Lcom/tzlil/patch/ExternalAudio;->directEligible(Landroid/content/Context;Landroid/net/Uri;)Z
    move-result v10
    if-nez v10, :cond_d
''').replace('    :cond_11\n','''    :cond_11
    invoke-static {v3, v4, v1}, Lcom/tzlil/patch/ExternalAudio;->outsideLibrary(Landroid/content/Context;Landroid/net/Uri;Ljava/lang/String;)Z
    move-result v10
    if-eqz v10, :plus_original
    const/4 v10, 0x0
    return-object v10
    :plus_original
''')
resolver.write_text(s[:i]+part+s[j:])
anchor='check-cast p1, LF4/j3;'
patch('I4/jc',anchor,anchor+'''
    if-nez p1, :plus_library
    sget-object p1, LL4/o;->a:LL4/o;
    return-object p1
    :plus_library''')
s=manifest.read_text()
assert 'android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK' in s
# Android supplies the tint. Cut the disk out so the plus stays visible.
note,bars,disk,plus=re.findall(r'android:pathData="([^"]+)"',icon.read_text())
icon.with_name("plus_qs.xml").write_text(f"""<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="58" android:viewportHeight="58">
<group android:translateX="-24" android:translateY="-27">
<path android:fillColor="#FFFFFFFF" android:fillType="evenOdd" android:pathData="{note}{disk}"/>
<path android:fillColor="#FFFFFFFF" android:pathData="{bars}{plus}"/>
</group></vector>""")
aliases=base/'res/values/drawables.xml'
old='name="media3_notification_small_icon">@drawable/media3_icon_circular_play'
assert aliases.read_text().count(old)==1
aliases.write_text(aliases.read_text().replace(old,'name="media3_notification_small_icon">@drawable/plus_qs'))
launcher='<action android:name="android.intent.action.MAIN"/>'
assert launcher in s
s=s.replace(launcher,'<action android:name="android.service.quicksettings.action.QS_TILE_PREFERENCES"/><category android:name="android.intent.category.DEFAULT"/></intent-filter><intent-filter>'+launcher,1)
s=s.replace('</application>', """<service android:name="com.tzlil.patch.PlayerTile" android:exported="true" android:permission="android.permission.BIND_QUICK_SETTINGS_TILE" android:icon="@drawable/plus_qs" android:label="צליל פלוס">
<intent-filter><action android:name="android.service.quicksettings.action.QS_TILE"/></intent-filter>
</service></application>""")
manifest.write_text(s.replace('</application>' ,'<service android:name="com.tzlil.patch.FilePlayback" android:exported="false" android:foregroundServiceType="mediaPlayback"/></application>'))

# Make the existing USER_PRESENT / SCREEN_ON receiver honor the same switch.
patch('H4/E0','invoke-virtual {p1}, LF4/c3;->n1()Z',
      'invoke-static {v4}, Lcom/tzlil/patch/PlayerPanel;->unlockEnabled(Ljava/lang/Object;)Z')

# Horizontal tab paging only. Keep the original drag, velocity decay and
# accessibility settings. Settle sooner and omit Android edge stretch.
factory=next(base.glob('smali*/h4/a.smali'))
source=factory.read_text()
signature='r(LI/b;Lg0/s;I)LA/h;'
start=source.index('.method public static '+signature)
method=source[start:source.index('.end method',start)+len('.end method')]
assert method.count('const/high16 v4, 0x43c80000')==1
factory.write_text(source+'\n'+method.replace('static r(', 'static plusTabs(').replace(
    'const/high16 v4, 0x43c80000','const v4, 0x441c4000')+'\n')
call='invoke-static {v15, v14, v4}, Lh4/a;->'+signature
patch('M4/E',call,call.replace('->r(', '->plusTabs('))
pager=next(base.glob('smali*/M4/E.smali')).read_text()
start=pager.index('.method public static final a(LI/b;')
end=pager.index('.end method',start)
edge=re.search(r'invoke-static/range \{p15 \.\. p15\}, Lx/A0;->a\(Lg0/s;\)Lx/t;[\s.\w]*?move-result-object v18',pager[start:end])
assert edge
patch('M4/E',edge[0],edge[0]+'\n    const/16 v18, 0x0')

# Replace only the copy/move dialog. v19 holds the original selection callback.
patch('I4/ga','invoke-static/range {v3 .. v9}, LI4/ga;->j(Ljava/lang/String;LY4/a;LY4/e;Lo0/d;Lg0/s;II)V',
      '''move-object/from16 v5, v19
    invoke-static {v5, v4}, Lcom/tzlil/patch/FolderPicker;->open(Ljava/lang/Object;Ljava/lang/Object;)V''')
activityResult='.method public final onActivityResult(IILandroid/content/Intent;)V\n    .locals 1'
patch('d/m',activityResult,activityResult+'''
    invoke-static {p0, p1, p2, p3}, Lcom/tzlil/patch/FolderPicker;->result(Landroid/app/Activity;IILandroid/content/Intent;)Z
    move-result v0
    if-eqz v0, :plus_other_result
    return-void
    :plus_other_result''')

# Same-volume card copies use the existing worker with the selected collection.
patch('I4/X','invoke-virtual {v4, v5, v9}, Landroid/content/ContentResolver;->insert(Landroid/net/Uri;Landroid/content/ContentValues;)Landroid/net/Uri;',
      'invoke-static {v4, v5, v9}, Lcom/tzlil/patch/FolderPicker;->insert(Landroid/content/ContentResolver;Landroid/net/Uri;Landroid/content/ContentValues;)Landroid/net/Uri;')
# Add two native menu rows alongside the folder-only rename action.
menu=next(base.glob('smali*/I4/r7.smali'))
text=menu.read_text()
start=text.index('const-string v16, "renameFolder"')
pos=text.index('\n',text.index('invoke-static/range {v12 .. v22}, LI4/r7;->h(',start))
text=text[:pos]+'''
    invoke-static {v0, v5}, LI4/r7;->plusFolders(LI4/r7;Lg0/s;)V'''+text[pos:]
text+="""
.method private static plusFolders(LI4/r7;Lg0/s;)V
    .locals 5
    const/4 v3, 0x0
    invoke-static {}, LT3/e;->z()LF0/f;
    move-result-object v0
    const-string v1, "העתקת התיקייה כולה…"
    invoke-static {p0, v3}, Lcom/tzlil/patch/WholeFolder;->action(Ljava/lang/Object;Z)Ljava/lang/Object;
    move-result-object v2
    check-cast v2, LY4/a;
    invoke-static {v0, v1, v2, p1, v3}, LI4/ga;->i(LF0/f;Ljava/lang/String;LY4/a;Lg0/s;I)V
    invoke-static {}, LM4/J;->v()LF0/f;
    move-result-object v0
    const-string v1, "העברת התיקייה כולה…"
    const/4 v4, 0x1
    invoke-static {p0, v4}, Lcom/tzlil/patch/WholeFolder;->action(Ljava/lang/Object;Z)Ljava/lang/Object;
    move-result-object v2
    check-cast v2, LY4/a;
    invoke-static {v0, v1, v2, p1, v3}, LI4/ga;->i(LF0/f;Ljava/lang/String;LY4/a;Lg0/s;I)V
    return-void
.end method
"""
menu.write_text(text)

for name in ('xml/plus_queue_info.xml','layout/plus_queue.xml','layout/plus_song.xml'):
    (base/'res'/name).write_bytes((Path(__file__).parent/'res'/name).read_bytes())
manifest.write_text(manifest.read_text().replace('</application>', '''
<receiver android:name="com.tzlil.patch.QueueWidget" android:exported="false" android:label="צליל פלוס · תור השמעה">
<intent-filter><action android:name="android.appwidget.action.APPWIDGET_UPDATE"/></intent-filter>
<meta-data android:name="android.appwidget.provider" android:resource="@xml/plus_queue_info"/>
</receiver>
<service android:name="com.tzlil.patch.QueueRows" android:permission="android.permission.BIND_REMOTEVIEWS" android:exported="false"/>
<activity android:name="com.tzlil.patch.QueueWidget$Add" android:exported="false" android:theme="@android:style/Theme.NoDisplay"/>
<activity android:name="com.tzlil.patch.QueueSettings" android:exported="true" android:excludeFromRecents="true" android:theme="@android:style/Theme.Material.NoActionBar">
<intent-filter><action android:name="android.appwidget.action.APPWIDGET_CONFIGURE"/></intent-filter>
</activity>
</application>'''))

# Keep native queue construction, changing only the initial position of a
# single item matched to a pending OpenWithActivity playback.
start_item='invoke-virtual {v3, v4, v2, v6, v7}, Lj2/z;->m(Ljava/util/List;IJ)V'
patch('H4/L0',start_item,'''invoke-static {v4, v2, v6, v7}, Lcom/tzlil/patch/ExternalAudio;->initial(Ljava/util/List;IJ)J
    move-result-wide v6
    '''+start_item)

# Add a native settings row to g_lib after library and lyrics.
catalog='sput-object v3, LI4/ni;->a:Ljava/util/List;'
patch('I4/ni',catalog,'''invoke-static {v3}, LI4/ni;->plusDestination(Ljava/util/List;)Ljava/util/List;
    move-result-object v3
    '''+catalog)
ni=next(base.glob('smali*/I4/ni.smali'))
ni.write_text(ni.read_text()+'''
.method private static plusDestination(Ljava/util/List;)Ljava/util/List;
    .locals 5
    new-instance v0, Ljava/util/ArrayList;
    invoke-direct {v0, p0}, Ljava/util/ArrayList;-><init>(Ljava/util/Collection;)V
    new-instance v1, LL4/m;
    const-string v2, "plus_destination"
    const-string v3, "יעד להעתקה ולהעברה"
    const-string v4, "בחירת תיקייה בסייר Android או דרך סיירים אחרים"
    invoke-direct {v1, v2, v3, v4}, LL4/m;-><init>(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V
    invoke-virtual {v0, v1}, Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z
    return-object v0
.end method
''')
patch('I4/ni','filled-new-array {v0, v5}, [Ljava/lang/String;', '''const-string v13, "plus_destination"
    filled-new-array {v0, v5, v13}, [Ljava/lang/String;''')
click=':pswitch_2\n    new-instance v0, LI4/Rf;'
patch('I4/I6',click,''' :pswitch_2
    invoke-static {v5}, Lcom/tzlil/patch/Destination;->openSetting(Ljava/lang/String;)Z
    move-result v0
    if-eqz v0, :plus_native_setting
    return-object v3
    :plus_native_setting
    new-instance v0, LI4/Rf;''')

# Only the exit snapshot entry point is guarded. Keep the native DB writer,
# queue editing and explicit clear paths unchanged.
controller=next(base.glob('smali*/H4/x2.smali'))
s=controller.read_text()
a=s.index('.method public final d0(Z)V')
b=s.index('.end method',a)
old=s[a:b]
assert 'persist-queue' in old and 'LH4/G;-><init>' in old and '->N0()LH4/g1;' in old
s=s[:a]+'''.method public final d0(Z)V
    .locals 4
    :try_start
    invoke-virtual {p0}, LH4/x2;->N0()LH4/g1;
    move-result-object v1
    if-eqz v1, :done
    iget-object v0, v1, LH4/g1;->d:Ljava/lang/Object;
    check-cast v0, Ljava/util/List;
    iget v2, v1, LH4/g1;->a:I
    iget-object v3, p0, LH4/x2;->q:Lj2/z;
    invoke-virtual {v3}, LD2/e;->Q0()I
    move-result v3
    invoke-static {v0, v2, v3}, Lcom/tzlil/patch/QueueSave;->valid(Ljava/util/List;II)Z
    move-result v0
    if-eqz v0, :done
    :try_end
    .catch Ljava/lang/RuntimeException; {:try_start .. :try_end} :done
    iget-object v0, p0, LH4/x2;->m0:Lj5/q0;
    if-eqz v0, :save
    const/4 v2, 0x0
    invoke-virtual {v0, v2}, Lj5/j0;->a(Ljava/util/concurrent/CancellationException;)V
    :save
    new-instance v2, LH4/G;
    const/4 v3, 0x7
    invoke-direct {v2, p0, v3, v1}, LH4/G;-><init>(Ljava/lang/Object;ILjava/lang/Object;)V
    invoke-static {v2, p1}, Lcom/tzlil/patch/QueueSave;->submit(Ljava/lang/Runnable;Z)V
    :done
    return-void
'''+s[b:]
controller.write_text(s)
