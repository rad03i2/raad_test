"""Collect the public demo's Android UI only on a fresh emulator."""
from pathlib import Path
from subprocess import check_output,run
import time,re,xml.etree.ElementTree as ET
out=Path("gallery")
out.mkdir(exist_ok=True)
pkg="com.radwan.raadpharmacy.demo"
def adb(*args):return check_output(["adb",*map(str,args)],timeout=45)
def sh(*args):return adb("shell",*args)
def wait(t=1.15): time.sleep(t)
def shot(name):
    wait(1.25)
    data=adb("exec-out","screencap","-p")
    if data.startswith(b'\x89PNG'): (out/(name+".png")).write_bytes(data)
    print(name, len(data),flush=True)
def dump():
    for i in range(3):
        try:
            sh("uiautomator","dump","/sdcard/raad.xml")
            return ET.fromstring(adb("exec-out","cat","/sdcard/raad.xml").decode())
        except Exception as e:wait()
    return ET.Element("doc")
def select(*labels):
    root=dump()
    for label in labels:
        for n in root.iter("node"):
            if label in n.get('text','') or label in n.get("content-desc",""):
                x,y,r,b=map(int,re.findall(r'\d+',n.get("bounds")))
                if b-y<8:continue
                sh("input","tap",(x+r)//2,(y+b)//2)
                wait()
                return True
    print("missing",labels,[(e.get("text"),e.get("content-desc")) for e in root.iter('node') if e.get("text") or e.get("content-desc")][:11],flush=True)
    return False
def back():sh("input","keyevent","4");wait()
def swipe():sh("input","swipe",705,2200,705,780,680);wait()
def launch():
    sh("am","force-stop",pkg)
    sh("am","start","-W","-n",pkg+"/com.radwan.raadpharmacy.MainActivity")
    wait(4)
sh('settings','put','system','time_12_24','12')
sh('settings','put','global','sysui_demo_allowed','1')
sh('am','broadcast','-a','com.android.systemui.demo','-e','command','enter')
sh('am','broadcast','-a','com.android.systemui.demo','-e','command','clock','-e','hhmm','0941')
sh('am','broadcast','-a','com.android.systemui.demo','-e','command','battery','-e','level','100','-e','plugged','false')
sh('am','broadcast','-a','com.android.systemui.demo','-e','command','notifications','-e','visible','false')
sh("wm","size","1440x3120")
sh("wm","density","550")
adb("install","-r","Raad-Demo.apk")
sh("cmd","uimode","night","no")
launch()
shot('home')
for label,name in [('المتابعة','followup'),('سجل جميع الحركات','activity'),('المناطق','areas'),('ديون اليوم','today')]:
    if select(label):shot(name);back()
if select("الزبائن"):
    shot("customers")
    if select("أمير عادل","إبراهيم جاسم","باسم سعد","حمزة مهدي","آخر تعامل"):
        shot('profile')
        if select("إدارة الحركات"):shot('ledger');back()
        if select("كشف الحساب"):
            shot('account')
            if select("مشاركة صورة الكشف"):
                wait(2)
                shot('receipt-preview')
                back()
            back()
        back()
launch()
if select("التحصيلات"):shot('collections')
if select("التقارير"):
    shot("reports")
    if select("التقارير الشهرية"):shot("monthly");back()
    swipe();shot('trends')
if select("الشراء"):shot("shopping")
if select("الضبط"):
    shot("settings")
    for i in range(4):
        swipe()
        if select('حول دفتر صيدلية رعد'):
            shot("about")
            break
sh("cmd","uimode","night","yes")
launch();shot("night-home")
if select("الزبائن"):shot("night-customers")
