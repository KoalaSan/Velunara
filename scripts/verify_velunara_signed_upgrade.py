#!/usr/bin/env python3
"""Verify actual signed Velunara APK replacement on disposable Android 15/Google APIs.
The x86 host must explicitly support arm64-v8a via NDK translation. Not physical ARM QA.
No user data, account, credentials, synthetic crash, uninstall or clear-data.
"""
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
MARKER = "/data/user/0/" + PKG + "/shared_prefs/velunara_setup_state.xml"
PREF = "/data/user/0/" + PKG + "/shared_prefs/" + PKG + "_preferences.xml"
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
    adb("shell", "uiautomator", "dump", UI_PATH)
    return ET.fromstring(adb("shell", "cat", UI_PATH))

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

def marker():
    # Read the actual setup completion state written by the old UI. No mutation.
    for _ in range(10):
        try:
            data = adb("exec-out", "cat", MARKER)
            root = ET.fromstring(data)
            names = {n.get("name"): n.get("value") for n in root.findall("boolean")}
            if names.get("sp_setup_v2_done") == "true" and names.get("sp_welcome_shown") == "true":
                return data
        except (subprocess.CalledProcessError, ET.ParseError):
            pass
        time.sleep(1)
    raise RuntimeError("Initial setup completion was not written by real UI")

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

try:
    abi = adb("shell","getprop","ro.product.cpu.abilist").decode().strip()
    bridge = adb("shell","getprop","ro.dalvik.vm.native.bridge").decode().strip()
    proof.update({"advertisedAbis": abi, "nativeBridge": bridge})
    assert "arm64-v8a" in abi.split(","), "Emulator does not support the actual ARM64 APK"
    adb("root")
    adb("wait-for-device")
    assert adb("shell","id","-u").strip() == b"0", "Need disposable userdebug emulator for read-only inspection"
    adb("shell","wm","size","1080x1920")
    adb("shell","wm","density","420")
    adb("shell","input","keyevent","82")
    output=adb("install","previous/Velunara-1.2.23-arm64-v8a.apk").decode()
    assert "Success" in output,output
    before=package_info(46,"1.2.23")
    proof["oldPackage"] = before
    launch()
    finish_setup()
    normal_ui()
    snapshot("02-old-setup-complete")
    old_marker=marker()
    adb("shell","am","force-stop",PKG)
    time.sleep(2)
    old_pref=adb("exec-out","cat",PREF)
    assert len(old_pref) > 0
    # True replacement through Android Package Manager, no uninstall, no data reset.
    output=adb("install","-r","candidate/Velunara-1.2.24-arm64-v8a.apk").decode()
    assert "Success" in output,output
    after=package_info(47,"1.2.24")
    proof["newPackage"] = after
    assert before["firstInstallTime"] == after["firstInstallTime"], (before,after)
    assert before["lastUpdateTime"] != after["lastUpdateTime"], (before,after)
    assert adb("exec-out","cat",MARKER) == old_marker, "Setup state changed during APK replacement"
    assert adb("exec-out","cat",PREF) == old_pref, "Existing preferences changed during APK replacement"
    proof.update({"apkReplaceAccepted": True, "firstInstallTimePreserved": True,
                  "setupStatePreserved": True, "prefsBytesIdenticalImmediatelyAfterInstall": True,
                  "oldPreferenceSha256": hashlib.sha256(old_pref).hexdigest()})
    launch()
    normal_ui()
    assert marker() == old_marker
    snapshot("03-upgraded-normal-launch")
    launch()
    normal_ui()
    assert marker() == old_marker
    snapshot("04-upgraded-cold-relaunch")
    errors = adb("logcat", "-d", "AndroidRuntime:E", "*:S").decode(errors="replace")
    assert "Process: " + PKG not in errors, "AndroidRuntime recorded a process crash during test"
    proof.update({"normalLaunchVerified": True,"setupStatePreservedAfterTwoLaunches": True,
                  "oldPreferenceSha256": hashlib.sha256(old_pref).hexdigest()})
    # Best-effort UI check, preserve the successful package/launch proof regardless of accessibility layout.
    try:
        tap("Menu", timeout=12, exact=True)
        tap("Settings", timeout=12, exact=True, scroll=True)
        snapshot("05-upgraded-settings")
        tap("Updates and diagnostics", timeout=15, scroll=True)
        snapshot("06-upgraded-updates")
        proof["updateSettingsVisible"] = True
    except (RuntimeError, subprocess.CalledProcessError, ET.ParseError):
        proof["updateSettingsVisible"] = False
    print(json.dumps(proof, indent=2))
finally:
    (OUT / "device-verification.json").write_text(json.dumps(proof, indent=2) + "\n")
    try:
        snapshot("99-last-screen")
        # Only synthetic app runtime errors from this disposable emulator, not full network output.
        (OUT / "runtime-errors.txt").write_bytes(adb("logcat","-d","-t","300","AndroidRuntime:E","*:S"))
    except subprocess.CalledProcessError:
        pass
