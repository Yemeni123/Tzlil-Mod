"""Check the decoded 22.45 API before rebuilding."""
from pathlib import Path
import re

def read(name):
    return next(Path('decoded').glob('smali*/'+name+'.smali')).read_text()

def method(name, signature):
    block = re.search(r'(?ms)^\.method public[^\n]* '+re.escape(signature)+r'\n.*?^\.end method',read(name))
    assert block, (name, signature)
    return block.group()

for sig in ['A()J','k0()J','E0(J)V','D0(J)V','W0()V','v0(I)V','f0(I)V','Q(II)V']:
    method('H4/x2', sig)
assert '->X0()I' in method('H4/x2','m0()V')
assert '->V0()I' in method('H4/x2','U()V')
assert '->p(Z)V' in method('D2/e','f()V')
for sig in ['J0()Lc2/H;','Q0()I','U0(I)Lc2/H;','O()Z']:
    method('D2/e',sig)
for sig in ['Y()I','c()I','h0(Lc2/W;)V','M0(Lc2/W;)V','o0()Lc2/h0;']:
    method('j2/z',sig)
assert ' z(ILc2/H;)V' in read('c2/W')
engine=method('j2/F','handleMessage(Landroid/os/Message;)Z')
case=engine.split('.packed-switch 0x1\n')[1].splitlines()[22].strip()
assert '->U(Z)V' in engine.split(case+'\n',1)[1].split(':pswitch_',1)[0]
panel=Path('patch2245/PlayerPanel.java').read_text()
controls=panel.split('static void transport')[1].split('public static void install')[0]
assert 'LAYOUT_DIRECTION_LTR' in panel.split('LinearLayout row(')[1].split('}')[0]
assert re.findall(r'button\(a,r,"([^"]+)",\(\)->(.*?)\)\)',controls)==[
    ('|◀','action("m0"'),('−10','seek("D0",-10000'),('▶','action("W0"'),
    ('+10','seek("D0",10000'),('▶|','action("U"')]

assert '->m1()Z' in read('H4/E0').split(':pswitch_b')[1]
assert 'ACTION_USER_PRESENT' in panel and 'isKeyguardLocked()' in panel
assert 'requestDismissKeyguard' not in panel

lock=Path('patch2245/LockPanel.java').read_text()
assert 'נגן צף' not in lock+panel
assert 'showExternal(' not in lock
assert 'tzlil-overlay-launch' not in panel
assert 'LH4/z2;->q:LH4/L;' in read('H4/z2')
assert 'LH4/x2;->J0:Lm5/J;' in read('H4/x2')
assert 'LH4/N1;-><init>' in read('I4/jc')
assert '->j(Landroid/content/Intent;)Z' in method('com/tzlil/player/ui/OpenWithActivity','onNewIntent(Landroid/content/Intent;)V')
auth=lock.split("void offerUnlock(")[1].split("void options(")[0]
assert auth.count("requestDismissKeyguard(")==1
assert all(check in auth.split("key.requestDismissKeyguard")[0] for check in
           ['getBoolean("system_auth",false)', 'key.isDeviceLocked()', 'key.isDeviceSecure()',
            'key.isKeyguardLocked()', 'requestedThisWake=true', 'a.hasWindowFocus()', 'power.isInteractive()'])
assert 'disableKeyguard' not in lock+panel
method('j2/z','E()Z')
assert '->lockScreen:Z' in method('F4/c3','m1()Z')
method('com/tzlil/player/playback/PlaybackService','k()LF4/b2;')
