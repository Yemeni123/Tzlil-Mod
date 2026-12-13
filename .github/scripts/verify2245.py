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
for name in ('ic_launcher_fg.xml','ic_launcher_bg.xml'):
    expected=ET.parse(Path(__file__).resolve().parents[2]/'patch2245/res/drawable'/name)
    actual=ET.parse(Path('final-res/res/drawable')/name)
    for element in expected.findall("path"):
        color="{http://schemas.android.com/apk/res/android}fillColor"
        element.set(color,element.get(color).lower())
    assert [p.attrib for p in expected.findall('path')]==[p.attrib for p in actual.findall('path')],name
print('Verified archive, native libraries, assets, hooks, version, providers and icon')
