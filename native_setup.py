# android project ban jaane ke baad chalta hai: apne files andar daalta hai aur manifest theek karta hai
import os, re, shutil, sys
root = os.path.dirname(os.path.abspath(__file__))
app = os.path.join(root, '..', 'android', 'app', 'src', 'main')
pkg = os.path.join(app, 'java', 'com', 'merapaisa', 'app')
os.makedirs(pkg, exist_ok=True)
for f in ('MainActivity.java', 'PhoneBridge.java', 'SmsReceiver.java'):
    shutil.copy(os.path.join(root, 'java', f), os.path.join(pkg, f))
# drawable
os.makedirs(os.path.join(app, 'res', 'drawable'), exist_ok=True)
shutil.copy(os.path.join(root, 'res', 'drawable', 'ic_stat_icon.xml'), os.path.join(app, 'res', 'drawable', 'ic_stat_icon.xml'))
# launcher icons (icon-512.png se banate hain)
from PIL import Image
src = Image.open(os.path.join(root, '..', 'icon-512.png')).convert('RGBA')
for d, sz in (('mdpi', 48), ('hdpi', 72), ('xhdpi', 96), ('xxhdpi', 144), ('xxxhdpi', 192)):
    dst = os.path.join(app, 'res', 'mipmap-' + d)
    os.makedirs(dst, exist_ok=True)
    im = src.resize((sz, sz), Image.LANCZOS)
    for n in ('ic_launcher.png', 'ic_launcher_round.png', 'ic_launcher_foreground.png'):
        im.save(os.path.join(dst, n))
shutil.rmtree(os.path.join(app, 'res', 'mipmap-anydpi-v26'), ignore_errors=True)
# manifest
mp = os.path.join(app, 'AndroidManifest.xml')
m = open(mp, encoding='utf8').read()
perms = '''    <uses-permission android:name="android.permission.RECEIVE_SMS" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.USE_EXACT_ALARM" />
    <uses-permission android:name="android.permission.VIBRATE" />
    <uses-permission android:name="android.permission.CAMERA" />
    <uses-feature android:name="android.hardware.camera" android:required="false" />
'''
recv = '''        <receiver android:name=".SmsReceiver" android:exported="true" android:permission="android.permission.BROADCAST_SMS">
            <intent-filter android:priority="999">
                <action android:name="android.provider.Telephony.SMS_RECEIVED" />
            </intent-filter>
        </receiver>
'''
if 'SmsReceiver' not in m:
    assert '<application' in m and '</application>' in m
    m = m.replace('<application', perms + '\n    <application', 1)
    m = m.replace('</application>', recv + '    </application>', 1)
    # android:icon ke saath roundIcon bhi rakh lo, ye sab mipmap PNG se milega
open(mp, 'w', encoding='utf8').write(m)
print('native setup done')
