#!/usr/bin/env python3
"""Verify signed upgrade and synthetic browser state through real UI on disposable translated ARM64 Android 15. No root or private user data."""
import hashlib
import json
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PKG = "es.koalasan.velunara"
ACTIVITY = PKG + "/com.velunara.browser.appicon.Bloom"
OUT = Path("upgrade-evidence")
OUT.mkdir(exist_ok=True)
UI_PATH = "/sdcard/velunara-qa-ui.xml"
proof = {"physicalArm": False, "device": "Android 15 Google APIs x86_64 with NDK translation"}

def run(*cmd):
    p = subprocess.run(cmd, check=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    return p.stdout

def adb(*cmd):
    return run("adb", *cmd)

def snapshot(name):
    (OUT / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p"))

def ui():
    adb("shell","rm","-f",UI_PATH)
    adb("shell", "uiautomator", "dump", UI_PATH)
    raw=adb("exec-out", "cat", UI_PATH)
    return ET.fromstring(raw)

def nodes(tree, needle, exact=False):
    needle = needle.casefold()
    out = []
    for n in tree.iter("node"):
        if n.get("package") != PKG:
            continue
        labels = [n.get("text", "").casefold().strip(), n.get("content-desc", "").casefold().strip()]
        if any((v == needle if exact else needle in v) for v in labels):
            out.append(n)
    return out

def wait_node(label, timeout=45, exact=False, scroll=False):
    until = time.monotonic() + timeout
    while time.monotonic() < until:
        try:
            matches = nodes(ui(), label, exact)
            if matches:
                return matches[0]
        except (subprocess.CalledProcessError, ET.ParseError):
            pass
        if scroll:
            adb("shell", "input", "swipe", "540", "1550", "540", "510", "350")
        time.sleep(0.7)
    raise RuntimeError("UI did not expose " + label)

def tap(label, timeout=45, exact=False, scroll=False):
    n = wait_node(label, timeout, exact, scroll)
    coords = list(map(int, re.findall(r"\d+", n.get("bounds", ""))))
    assert len(coords) == 4 and coords[0] < coords[2] and coords[1] < coords[3], n.attrib
    adb("shell", "input", "tap", str((coords[0]+coords[2])//2), str((coords[1]+coords[3])//2))
    time.sleep(0.8)

def launch():
    adb("shell", "am", "force-stop", PKG)
    output=adb("shell", "am", "start", "-W", "-a", "android.intent.action.MAIN",
               "-c", "android.intent.category.LAUNCHER", "-n", ACTIVITY).decode()
    assert "Status: ok" in output, output
    time.sleep(6)

def package_info(expected_code, expected_name):
    dump = adb("shell", "dumpsys", "package", PKG).decode()
    vals = {}
    for prop in ("versionCode", "versionName", "firstInstallTime", "lastUpdateTime", "primaryCpuAbi"):
        m = re.search(r"^\s*"+prop+r"=([^\r\n]+)", dump, re.M)
        assert m, prop
        vals[prop] = m[1].split(" ")[0] if prop == "versionCode" else m[1]
    assert vals["versionCode"] == str(expected_code) and vals["versionName"] == expected_name, vals
    assert vals["primaryCpuAbi"] == "arm64-v8a", vals
    uid=re.search(r"^\s*(?:userId|appId)=(\d+)",dump,re.M)
    assert uid,dump[:2000]
    vals["uid"]=uid.group(1)
    return vals

def finish_setup():
    wait_node("Get started", 120, exact=True)
    snapshot("01-old-first-launch")
    selected_dark=False
    selected_engine=False
    # Complete the guided setup through normal controls; no injected preferences.
    tap("Get started", exact=True)
    for _ in range(9):
        tree = ui()
        if nodes(tree,"Dark", True):
            tap("Dark", exact=True);selected_dark=True
        if nodes(tree,"DuckDuckGo", True):
            tap("DuckDuckGo", exact=True);selected_engine=True
        if nodes(tree, "Start browsing", True):
            tap("Start browsing", exact=True)
            assert selected_dark, "Dark appearance choice was not exposed in setup"
            return selected_engine
        tap("Next", exact=True)
    raise RuntimeError("Setup did not reach Start browsing")

def normal_ui():
    # Wait for the browser to present ordinary app content, not setup or system crash.
    until = time.monotonic() + 90
    while time.monotonic() < until:
        try:
            tree = ui()
            visible = [n for n in tree.iter("node") if n.get("package") == PKG]
            if visible and not nodes(tree, "Get started", True) and not nodes(tree, "Start browsing", True) and adb("shell","pidof",PKG).strip():
                # Ensure the process survives several seconds after native initialization.
                time.sleep(5)
                assert adb("shell","pidof",PKG).strip()
                return
        except (subprocess.CalledProcessError, ET.ParseError):
            pass
        time.sleep(2)
    raise RuntimeError("Browser did not reach ordinary UI")

def save_ui(name):
    tree=ui()
    (OUT/(name+".xml")).write_bytes(ET.tostring(tree, encoding="utf-8"))
    snapshot(name)
    return tree

def contains(tree, needle):
    return any(needle.casefold() in (n.get("text","")+" "+n.get("content-desc","")).casefold() for n in tree.iter("node"))

def hide_keyboard():
    # Only issue Back when the input method is actually visible.
    ime=adb("shell","dumpsys","input_method").decode(errors="replace")
    tree=ui()
    keyboard_visible=any("inputmethod" in n.get("package","") for n in tree.iter("node"))
    if keyboard_visible or "mInputShown=true" in ime or "mIsInputViewShown=true" in ime:
        adb("shell","input","keyevent","4")
        time.sleep(1)

def open_menu():
    hide_keyboard()
    tree=ui()
    if not (nodes(tree,"Settings",True) and nodes(tree,"Bookmarks",True)):
        tap("Menu", timeout=40, exact=True)

def back():
    adb("shell","input","keyevent","4");time.sleep(1.2)

def open_settings():
    open_menu()
    tap("Settings", timeout=35, exact=True, scroll=True)

def check_dark(name):
    open_settings()
    tap("Appearance", timeout=45, scroll=True)
    tree=save_ui(name+"-appearance")
    # Theme & Colors row summary includes current theme mode in this app.
    if not contains(tree,"Dark"):
        tap("Theme & Colors",timeout=30,scroll=True)
        tree=save_ui(name+"-theme")
        dark=nodes(tree,"Dark",True)
        assert dark,"Dark chip missing"
        parent={c:p for p in tree.iter() for c in p}
        def selected(n):
            while n is not None:
                if n.get("selected")=="true" or n.get("checked")=="true":return True
                n=parent.get(n)
            return False
        assert any(selected(n) for n in dark),"Dark theme is not selected"
        back()
    else:
        assert contains(tree,"Dark")
    back();back()

def navigate_to_example():
    hide_keyboard()
    tree=ui()
    candidates=[n for n in tree.iter("node") if n.get("package")==PKG and n.get("class")=="android.widget.EditText"]
    if not candidates:
        try: tap("Search or type URL",timeout=12)
        except RuntimeError: tap("Search",timeout=12,exact=True)
        tree=ui()
        candidates=[n for n in tree.iter("node") if n.get("package")==PKG and n.get("class")=="android.widget.EditText"]
    assert candidates,"URL input not found"
    coords=list(map(int,re.findall(r"\d+",candidates[0].get("bounds",""))))
    adb("shell","input","tap",str((coords[0]+coords[2])//2),str((coords[1]+coords[3])//2))
    adb("shell","input","text","https://example.com/")
    adb("shell","input","keyevent","66")
    wait_node("Example Domain",timeout=90)
    snapshot("02-old-example-page")

def check_bookmarks(name):
    open_menu()
    tap("Bookmarks",timeout=35,exact=True,scroll=True)
    wait_node("Example Domain",timeout=45)
    save_ui(name+"-bookmark")
    back()

def check_history(name):
    open_menu()
    tap("History",timeout=35,exact=True,scroll=True)
    wait_node("Example Domain",timeout=45)
    save_ui(name+"-history")
    back()

def about():
    open_settings();tap("About & Developer",timeout=40,scroll=True)
    tree=save_ui("05-new-about")
    assert contains(tree,"Nicolás Rivas") and contains(tree,"@KoalaSan") and contains(tree,"KoalaSan/Velunara"),"Maintainer missing"
    assert contains(tree,"1.2.25")
    tap("Privacy Architecture",timeout=40,exact=True,scroll=True)
    tree=save_ui("06-new-privacy")
    assert contains(tree,"open-source browser") and not contains(tree,"GNU GPL v3.0 License")
    tap("Close",exact=True)
    tap("Third-Party Notices",timeout=45,scroll=True)
    tree=save_ui("07-new-notices")
    assert contains(tree,"Petal") and contains(tree,"Eyal Meirom") and not contains(tree,"Privacy Architecture")
    tap("Close",exact=True)
    tap("GNU GPL v3.0 License",timeout=45,exact=True,scroll=True)
    tree=save_ui("08-new-gpl")
    assert contains(tree,"GNU GENERAL PUBLIC LICENSE") and not contains(tree,"Privacy Architecture")
    tap("Close",exact=True)

try:
    abi = adb("shell","getprop","ro.product.cpu.abilist").decode().strip()
    bridge=adb("shell","getprop","ro.dalvik.vm.native.bridge").decode().strip()
    proof.update({"advertisedAbis":abi,"nativeBridge":bridge})
    assert "arm64-v8a" in abi.split(",")
    adb("shell","wm","size","1080x1920")
    adb("shell","wm","density","420")
    adb("shell","input","keyevent","82")
    output=adb("install","previous/Velunara-1.2.24-arm64-v8a.apk").decode()
    assert "Success" in output,output
    before=package_info(47,"1.2.24");proof["oldPackage"]=before
    launch();selected_engine=finish_setup();normal_ui()
    snapshot("02-old-setup-complete")
    hide_keyboard()
    if selected_engine:
        wait_node("DuckDuckGo",timeout=30)
        proof["syntheticSearchEngineSelected"]="DuckDuckGo"
    check_dark("old")
    # Create real synthetic browsing data through GeckoView and the user's bookmark path.
    navigate_to_example()
    open_menu();tap("Toggle bookmark",timeout=30,exact=True)
    time.sleep(1)
    check_bookmarks("old")
    check_history("old")
    adb("shell","am","force-stop",PKG);time.sleep(2)
    output=adb("install","-r","candidate/Velunara-1.2.25-arm64-v8a.apk").decode()
    assert "Success" in output,output
    after=package_info(48,"1.2.25");proof["newPackage"]=after
    assert before["firstInstallTime"]==after["firstInstallTime"] and before["uid"]==after["uid"]
    assert before["lastUpdateTime"]!=after["lastUpdateTime"]
    launch();normal_ui()
    tree=save_ui("03-upgraded-normal-launch")
    assert not contains(tree,"Get started") and not contains(tree,"Start browsing")
    hide_keyboard()
    check_dark("new")
    check_bookmarks("new")
    check_history("new")
    about()
    proof.update({"sameUidAndInstallTime":True,"darkThemePreserved":True,"bookmarkPreserved":True,"historyPreserved":True,"aboutDialogsVerified":True})
    launch();normal_ui();tree=save_ui("09-upgraded-cold-relaunch")
    assert not contains(tree,"Get started") and not contains(tree,"Start browsing")
    errors=adb("logcat","-d","AndroidRuntime:E","*:S").decode(errors="replace")
    assert "Process: "+PKG not in errors
    proof["normalColdRelaunch"]=True
    print(json.dumps(proof,indent=2))
finally:
    (OUT/"device-verification.json").write_text(json.dumps(proof,indent=2)+"\n")
    try:
        snapshot("99-last-screen")
        (OUT/"runtime-errors.txt").write_bytes(adb("logcat","-d","-t","300","AndroidRuntime:E","*:S"))
    except subprocess.CalledProcessError:
        pass
