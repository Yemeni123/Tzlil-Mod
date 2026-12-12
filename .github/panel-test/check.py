import re, subprocess, time, xml.etree.ElementTree as ET

def shell(*args):
    return subprocess.check_output(['adb','shell',*map(str,args)]).decode()

def screen(name):
    time.sleep(1)
    shell('uiautomator','dump','/sdcard/view.xml')
    root = ET.fromstring(shell('cat','/sdcard/view.xml'))
    with open(name+'.png','wb') as out:
        subprocess.run(['adb','exec-out','screencap','-p'],stdout=out,check=True)
    result={}
    for item in root.iter('node'):
        label=item.get('text') or item.get('content-desc')
        if not label: continue
        box=list(map(int,re.findall(r'-?\d+',item.get('bounds'))))
        print(label,box)
        result[label]=box
    return result

def tap(box):
    l,t,r,b=box
    assert 0<=l<r<=480 and 0<=t<b<=854
    shell('input','tap',(l+r)//2,(t+b)//2)

main=screen('panel')
assert 'שיר לדוגמה' in main
assert main['|◀'][0]<main['−10'][0]<main['Ⅱ'][0]<main['+10'][0]<main['▶|'][0]
tap(main['טיימר'])
timer=screen('timer')
assert all(k in timer for k in ('שעות','דקות','שניות','הפעלה'))
tap(timer['לפי שירים'])
songs=screen('tracks')
assert 'מספר שירים' in songs
tap(songs['לפי זמן'])
tap(screen('duration')['15 דק׳'])
assert any('נותר' in k for k in screen('active'))
