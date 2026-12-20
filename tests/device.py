"""Fluxo de aceitação em emulador descartável do CI."""
import pathlib, re, subprocess, time
import xml.etree.ElementTree as ET

folder = pathlib.Path("evidence")
folder.mkdir(exist_ok=True)
pkg = "br.geoshift"

def adb(*args):
    return subprocess.check_output(["adb", *args], timeout=40)

def shell(*args):
    return adb("shell", *args).decode().strip()

def capture(name):
    time.sleep(1)
    (folder / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p"))

def node(text):
    for _ in range(7):
        time.sleep(.7)
        shell("uiautomator", "dump", "/sdcard/view.xml")
        xml = shell("cat", "/sdcard/view.xml")
        (folder / "view.xml").write_text(xml)
        if "Quickstep isn" in xml or "System UI isn" in xml:
            wait = next(x for x in ET.fromstring(xml).iter("node") if x.get("text")=="Wait")
            a,b,c,d = map(int,re.findall(r"\d+", wait.get("bounds")))
            shell("input","tap",str((a+c)//2),str((b+d)//2))
            continue
        for item in ET.fromstring(xml).iter("node"):
            if text.casefold() in item.get("text", "").casefold() and (text!="mock=false" or item.get("text","").startswith("gps ")) and (text != "VPN" or item.get("clickable")=="true"):
                print("OK", text, flush=True)
                return item
    raise AssertionError(text)

def tap(text):
    x,y,r,b = map(int, re.findall(r"\d+", node(text).get("bounds")))
    shell("input", "tap", str((x+r)//2), str((y+b)//2))

def launch():
    shell("am", "start", "-W", "-n", pkg + "/.Main")
    time.sleep(2)

try:
    adb("install", "app/build/outputs/apk/debug/app-debug.apk")
    adb("install", "-g", "probe/build/outputs/apk/debug/probe-debug.apk")
    shell("logcat", "-c")
    launch()
    node("Usar o mapa")
    capture("01-guia")
    tap("Usar o mapa")
    node("v1.0.2")
    capture("02-mapa")
    tap("Ajustes")
    node("Versão instalada")
    node("Verificar atualização")
    capture("13-versao")
    tap("Voltar")
    tap("Ativar GPS")
    node("Primeiros passos")
    tap("Voltar")
    tap("Endereço, bairro")
    capture("03-busca")
    tap("Copacabana")
    tap("Favoritos")
    tap("Salvar ponto")
    tap("Salvar")
    node("Editar")
    capture("04-favoritos")
    shell("am", "force-stop", pkg)
    launch()
    tap("Favoritos")
    node("Editar")
    tap("Voltar")
    tap("Endereço, bairro")
    node("Recentes")
    tap("Voltar")
    tap("VPN")
    node("WireGuard")
    capture("05-vpn")
    tap("Voltar")
    shell("appops", "set", pkg, "android:mock_location", "allow")
    for permission in ("ACCESS_COARSE_LOCATION", "ACCESS_FINE_LOCATION", "POST_NOTIFICATIONS"):
        shell("pm", "grant", pkg, "android.permission."+permission)
    shell("cmd", "location", "set-location-enabled", "true")
    tap("Ativar GPS")
    node("Parar GPS")
    capture("06-ativo")
    def reader():
        shell("am", "start", "-W", "-n", "br.geoshift.probe/.Reader")
        time.sleep(2)

    reader()
    node("gps -22.971100,-43.182200 mock=true")
    node("fused -22.971100,-43.182200 mock=true")
    capture("07-leitor")
    tap("Compartilhar localmente")
    node("geo:-22.971100,-43.182200")
    capture("08-compartilhamento")
    shell("input", "keyevent", "BACK")
    shell("input", "keyevent", "BACK")
    launch()
    tap("Endereço, bairro")
    tap("Duque de Caxias")
    node("GPS muda automaticamente")
    time.sleep(2)
    reader()
    node("gps -22.785800,-43.311700 mock=true")
    node("fused -22.785800,-43.311700 mock=true")
    capture("09-mudanca")
    shell("input", "keyevent", "SLEEP")
    time.sleep(5)
    assert "br.geoshift/.Simulation" in shell("dumpsys", "activity", "services", pkg)
    shell("input", "keyevent", "WAKEUP")
    shell("wm", "dismiss-keyguard")
    node("gps -22.785800,-43.311700 mock=true")
    shell("input", "keyevent", "HOME")
    time.sleep(4)
    assert "br.geoshift/.Simulation" in shell("dumpsys", "activity", "services", pkg)
    launch()
    tap("Parar GPS")
    node("Ativar GPS")
    time.sleep(1)
    assert "br.geoshift/.Simulation" not in shell("dumpsys", "activity", "services", pkg)
    reader()
    adb("emu", "geo", "fix", "-43.2", "-22.9")
    fix=node("mock=false").get("text")
    assert fix.startswith("gps "), fix
    lat,lon=map(float,fix.split()[1].split(","))
    assert abs(lat+22.9)<0.00001 and abs(lon+43.2)<0.00001, fix
    print("GPS nativo restaurado:",fix,flush=True)
    capture("10-restaurado")
    launch()
    tap("Endereço, bairro")
    tap("Rua e cidade")
    shell("input","text","Petropolis")
    shell("input","keyevent","ENTER")
    node("Petrópolis · RJ")
    capture("11-busca-offline")
    tap("Petrópolis · RJ")
    node("Petrópolis · RJ")
    tap("Endereço, bairro")
    tap("Rua e cidade")
    shell("input","text","-22.97115,-43.18226")
    shell("input","keyevent","ENTER")
    node("-22.971150")
    capture("12-coordenadas")
    assert "FATAL EXCEPTION" not in shell("logcat", "-d", "-b", "crash")
finally:
    capture("final")
    (folder/"crash.txt").write_text(shell("logcat", "-d", "-b", "crash"))
