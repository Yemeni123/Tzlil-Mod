from pathlib import Path
import zipfile,xml.etree.ElementTree as ET
apk=next(Path('final').glob('*.apk'))
with zipfile.ZipFile(apk) as z,zipfile.ZipFile('original.apk') as base:
    assert not z.testzip()
    for n in base.namelist():
        if n.startswith(('lib/','assets/')):
            assert z.getinfo(n).CRC==base.getinfo(n).CRC,n
            if n.startswith('lib/'): assert z.getinfo(n).compress_type==0
    files=[z.read(n) for n in z.namelist() if n.endswith('.dex')]
    for name in [b'Lcom/tzlil/patch/PlayerPanel;',b'Lcom/tzlil/patch/TreeGrant;',b'pausedAtEnd',b'prepareLock',b'mainResumed',b'Lcom/tzlil/patch/ExternalAudio;',b'plusFavorite']:
        assert sum(name in f for f in files)>=2,name
    assert any(b'Lcom/tzlil/patch/FloatingPlayer;' in f for f in files)
    assert any(b'Lcom/tzlil/patch/LockPanel;' in f for f in files)
    assert not any(b'tzlil-overlay-launch' in f for f in files)
root=ET.parse('final-res/AndroidManifest.xml')
assert "package: name='com.tzlil.player.plus'" in Path('badging.txt').read_text()
authorities={p.get('{http://schemas.android.com/apk/res/android}authorities') for p in root.findall('.//provider')}
assert authorities=={'com.tzlil.player.plus.reports','com.tzlil.player.plus.androidx-startup'}
assert 'versionName: 22.45' in Path('final-res/apktool.yml').read_text()
def paths(which):
    return [p.attrib for p in ET.parse(which+'-res/res/drawable/ic_launcher_fg.xml').findall('path')]
expected=paths('original')
key='{http://schemas.android.com/apk/res/android}pathData'
expected[0][key]=expected[0][key].replace('M62,30v30.6','M62,33V60.6').replace(
    'V42h10V30H62z','V44Q68,42 70,42H75Q78,42 78,39V33Q78,30 75,30H65Q62,30 62,33Z')
assert expected==paths('final')[:-1]
assert paths('final')[-1][key]=='M68.5,63h5v5.5H79v5h-5.5V79h-5v-5.5H63v-5h5.5Z'
assert 'ffffc444' in str(paths('final')[-1])
print('Verified archive, native libraries, assets, hooks, version, providers and icon')
