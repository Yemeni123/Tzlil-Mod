import subprocess, time

# Repeated playhead updates prevent UIAutomator waiting for a quiet window.
# Preview performs the assertions directly against the live Android views.
for i in range(38):
    time.sleep(1)
    log=subprocess.check_output(['adb','logcat','-d','-s','PanelTest:I']).decode()
    if i in (0,2,5,7,10,14,17,19,22,24) or 'FAILED' in log:
        with open('screen-%02d.png'%i,'wb') as out:
            subprocess.run(['adb','exec-out','screencap','-p'],stdout=out,check=True)
    if 'PASSED' in log or 'FAILED' in log:
        break
print(log)
assert 'PASSED' in log
