#!/usr/bin/env python3
"""Exercise actual Settings > About on the isolated debug build (Android 15 translated ARM64). No root, user data or accounts."""
import hashlib
import json
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PKG = "es.koalasan.velunara.debug"
ACTIVITY = PKG + "/com.velunara.browser.appicon.Bloom"
OUT = Path("about-evidence")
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
    return vals

def finish_setup():
    wait_node("Get started", 120, exact=True)
    snapshot("01-old-first-launch")
    # Complete the guided setup through normal controls; no injected preferences.
    tap("Get started", exact=True)
    for _ in range(9):
        tree = ui()
        if nodes(tree, "Start browsing", True):
            tap("Start browsing", exact=True)
            return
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

def close_dialog():
    tap("Close", exact=True)
    time.sleep(1)

try:
    abi = adb("shell","getprop","ro.product.cpu.abilist").decode().strip()
    assert "arm64-v8a" in abi.split(","), "Emulator cannot run ARM64 build"
    adb("shell","wm","size","1080x1920")
    adb("shell","wm","density","420")
    adb("shell","input","keyevent","82")
    output=adb("install","candidate/Velunara-review-debug.apk").decode()
    assert "Success" in output,output
    info=package_info(48,"1.2.25-dev")
    proof["package"]=info
    launch();finish_setup();normal_ui()
    # Hide the search keyboard so the real bottom navigation appears.
    adb("shell","input","keyevent","4")
    time.sleep(1)
    if not adb("shell","pidof",PKG).strip(): launch()
    snapshot("home-before-menu")
    tap("Menu", timeout=40, exact=True)
    tap("Settings", timeout=30, exact=True, scroll=True)
    save_ui("settings-entry")
    tap("About & Developer", timeout=45, scroll=True)
    tree=save_ui("about-identity")
    assert contains(tree,"Nicolás Rivas"), "Actual maintainer row missing"
    assert contains(tree,"@KoalaSan"), "Maintainer handle missing"
    assert contains(tree,"KoalaSan/Velunara"), "Official repo row missing"
    assert contains(tree,"1.2.25"), "Version missing"
    tap("Privacy Architecture", timeout=40, exact=True, scroll=True)
    tree=save_ui("privacy-dialog")
    assert contains(tree,"open-source browser") or contains(tree,"GeckoView"), "Privacy summary missing"
    assert not contains(tree,"GNU GPL v3.0 License"), "License shown in privacy dialog"
    close_dialog()
    tap("Third-Party Notices", timeout=45, exact=False, scroll=True)
    tree=save_ui("notices-dialog")
    assert contains(tree,"Petal"), "Original source attribution missing"
    assert contains(tree,"Eyal Meirom"), "Existing MIT notice missing"
    assert not contains(tree,"Privacy Architecture"), "Privacy overlay stacked on notices"
    close_dialog()
    tap("GNU GPL v3.0 License", timeout=45, exact=True, scroll=True)
    tree=save_ui("gpl-dialog")
    assert contains(tree,"GNU GENERAL PUBLIC LICENSE"), "Actual GPL text missing"
    assert not contains(tree,"Privacy Architecture"), "Privacy overlay stacked on GPL"
    close_dialog()
    proof["identityAndLegalIndependent"]=True
    adb("shell","settings","put","system","font_scale","1.3")
    time.sleep(3)
    snapshot("font130")
    adb("shell","settings","put","system","font_scale","1.0")
    errors=adb("logcat","-d","AndroidRuntime:E","*:S").decode(errors="replace")
    assert "Process: "+PKG not in errors, "App crashed during About QA"
    print(json.dumps(proof, indent=2))
finally:
    (OUT/"device-verification.json").write_text(json.dumps(proof,indent=2)+"\n")
    try:
        snapshot("last")
        (OUT/"runtime-errors.txt").write_bytes(adb("logcat","-d","-t","300","AndroidRuntime:E","*:S"))
    except subprocess.CalledProcessError:
        pass
