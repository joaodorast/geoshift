"""Atualiza o pacote público usando exclusivamente a interface do app e do Android."""
import pathlib, re, subprocess, time
import xml.etree.ElementTree as ET

out = pathlib.Path("evidence")
out.mkdir(exist_ok=True)
pkg = "br.geoshift"

def adb(*args):
    return subprocess.check_output(["adb", *args], timeout=60)

def shell(*args):
    return adb("shell", *args).decode().strip()

def shot(name):
    time.sleep(.6)
    (out / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p"))

def press(n):
    a,b,c,d = map(int,re.findall(r"\d+",n.get("bounds")))
    shell("input","tap",str((a+c)//2),str((b+d)//2))

def wait(pattern, tap=False, timeout=55):
    end=time.monotonic()+timeout
    texts=[]
    while time.monotonic()<end:
        time.sleep(.8)
        shell("uiautomator","dump","/sdcard/current.xml")
        xml=shell("cat","/sdcard/current.xml")
        if "<hierarchy" not in xml:
            continue
        (out/"screen.xml").write_text(xml)
        nodes=list(ET.fromstring(xml).iter("node"))
        texts=[n.get("text","") for n in nodes if n.get("text")]
        if any(t.startswith(("Quickstep isn","System UI isn")) for t in texts):
            for n in nodes:
                if n.get("text")=="Wait":
                    press(n)
            continue
        for n in nodes:
            if re.search(pattern,n.get("text",""),re.I):
                print("OK",n.get("package"),n.get("text"),flush=True)
                if tap:
                    press(n)
                return n
    raise AssertionError((pattern,texts[:18]))

def launch():
    shell("am","start","-W","-n",pkg+"/.Main")

def version():
    return re.search(r"versionName=(\S+)",shell("dumpsys","package",pkg))[1]

try:
    adb("install","previous.apk")
    assert version()=="1.0.3"
    time.sleep(12)
    for attempt in range(3):
        launch()
        try:
            wait(r"Atualização disponível.*1\.0\.4",timeout=24)
            break
        except AssertionError:
            if attempt==2:
                raise
            print("Nova abertura após consulta sem aviso",flush=True)
            shell("am","force-stop",pkg)
    shot("01-aviso")
    def advance(button, expected):
        for attempt in range(3):
            wait(button,True)
            try:
                wait(expected,timeout=14)
                return
            except AssertionError:
                if attempt==2:
                    raise
    advance("^Favoritos$","Salvar ponto")
    advance("Salvar ponto","^Salvar$")
    advance("^Salvar$","Editar")
    advance("Voltar","Atualização disponível")
    advance("Atualização disponível","Atualizar para 1.0.4")
    shot("02-confirmacao")
    wait("^Atualizar$",True)
    wait("Permitir atualização",timeout=130)
    shot("03-permissao")
    advance("Abrir configurações","Allow from this source|Permitir desta fonte")
    switch=wait("Allow from this source|Permitir desta fonte")
    shot("04-android")
    press(switch)
    time.sleep(2)
    shell("input","keyevent","BACK")
    wait(r"^Update$|^Atualizar$",timeout=45)
    shot("05-instalar")
    wait(r"^Update$|^Atualizar$",True)
    for _ in range(50):
        time.sleep(1)
        if version()=="1.0.4":
            break
    assert version()=="1.0.4"
    print("OK versão instalada",version(),flush=True)
    time.sleep(3)
    try:
        wait("^OPEN$|^ABRIR$",True,timeout=14)
    except AssertionError:
        launch()
    wait(r"v1\.0\.4")
    shot("06-atualizado")
    advance("^Favoritos$","Editar")
    shot("07-favoritos")
    assert "FATAL EXCEPTION" not in shell("logcat","-d","-b","crash", "-s","AndroidRuntime:E")
finally:
    shot("final")
    (out/"crash.txt").write_text(shell("logcat","-d","-b","crash"))
