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
        if n.get("package") not in (PKG, 'com.android.settings', 'com.google.android.packageinstaller', 'com.android.packageinstaller', 'com.google.android.permissioncontroller', 'com.android.permissioncontroller'):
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

def show_updates():
    # Search field autofocus hides the persistent navigation; BACK dismisses only keyboard.
    for attempt in range(4):
        if nodes(ui(),"New update available",True): return
        ime=adb("shell","dumpsys","input_method").decode(errors="replace")
        # Android's accessibility hierarchy still exposes the nav button under the keyboard;
        # never tap that obscured coordinate. Dismiss IME first.
        if re.search(r"mInputShown=true|mShowRequested=true|mIsInputViewShown=true",ime):
            adb("shell","input","keyevent","KEYCODE_BACK")
            time.sleep(2)
            continue
        if nodes(ui(),"Menu",True): break
        time.sleep(1)
    if nodes(ui(),"New update available",True):
        return
    tap("Menu", timeout=30, exact=True)
    snapshot("settings-menu-open")
    # Overflow sheet uses its own scroll area; the Settings row is near its end.
    tap("Settings", timeout=30, exact=True, scroll=True)
    tap("Updates & Diagnostics",timeout=30,scroll=True)
    snapshot("settings-updates")
    tap("Check Now",timeout=40,exact=True)

def current_package_code():
    return re.search(r"^\s*versionCode=(\d+)",adb("shell","dumpsys","package",PKG).decode(),re.M)[1]

def app_labels(tree):
    return [n.get("text") or n.get("content-desc") for n in tree.iter("node") if n.get("package")==PKG and (n.get("text") or n.get("content-desc"))]

def installed_digest():
    path=adb("shell","pm","path",PKG).decode().splitlines()[0].removeprefix("package:")
    return hashlib.sha256(adb("exec-out","cat",path)).hexdigest()

try:
    abi = adb("shell","getprop","ro.product.cpu.abilist").decode().strip()
    bridge = adb("shell","getprop","ro.dalvik.vm.native.bridge").decode().strip()
    proof.update({"advertisedAbis": abi, "nativeBridge": bridge})
    assert "arm64-v8a" in abi.split(","), "Emulator does not support actual ARM64 APK"
    for _ in range(8):
        try:
            adb("wait-for-device")
            adb("root")
            adb("wait-for-device")
            if adb("shell","id","-u").strip()==b"0": break
        except subprocess.CalledProcessError:
            pass
        time.sleep(3)
    assert adb("shell","id","-u").strip()==b"0"
    adb("shell","wm","size","1080x1920")
    adb("shell","wm","density","420")
    adb("shell","input","keyevent","82")
    output=adb("install","previous/Velunara-1.2.23-arm64-v8a.apk").decode()
    assert "Success" in output, output
    before=package_info(46,"1.2.23")
    proof["oldPackage"]=before
    launch()
    # Actual automatic update sheet is presented over initial setup.
    # Dismiss via its normal UI, finish onboarding, then use manual settings route.
    for _ in range(30):
        t=ui()
        if nodes(t,"New update available",True):
            proof["automaticOfferBeforeSetup"]=app_labels(t)
            snapshot("00-real-auto-update-before-setup")
            tap("Close dialog",exact=True)
            break
        if nodes(t,"Get started",True):break
        time.sleep(1)
    finish_setup()
    normal_ui()
    old_marker=marker()
    snapshot("02-old-setup-complete")
    show_updates()
    wait_node("New update available", timeout=60, exact=True)
    tree=ui()
    proof["oldOfferLabels"]=app_labels(tree)
    assert any("1.2.24" in v for v in proof["oldOfferLabels"]), proof["oldOfferLabels"]
    snapshot("03-old-real-update-offer")
    tap("Download & Install Update",timeout=25,exact=True,scroll=True)
    end=time.monotonic()+240
    failed=False
    completed=False
    while time.monotonic()<end:
        tree=ui()
        if nodes(tree,"Download failed",True):
            failed=True
            proof["oldDownloadFailureLabels"]=app_labels(tree)
            snapshot("05-old-download-failed")
            break
        if nodes(tree,"Ready to install",True) or nodes(tree,"Install update",True):
            completed=True
            snapshot("05-old-ready-to-install")
            break
        if nodes(tree,"Update downloading",True) or nodes(tree,"Downloading update"):
            proof["oldProgressLabels"]=app_labels(tree)
            snapshot("04-old-downloading")
        if nodes(tree,"Update",True) or nodes(tree,"Allow from this source",True):
            # Real system confirmation may open automatically after download.
            completed=True
            snapshot("05-old-system-installer")
            break
        time.sleep(2)
    assert failed or completed, "Neither failure nor completion observed before timeout"
    proof["oldOtaFailed"]=failed
    assert marker()==old_marker
    old_pref=adb("exec-out","cat",PREF)
    if failed:
        assert current_package_code()=="46"
        # Deliberate direct official replacement recovery only after actual OTA failed.
        adb("shell","am","force-stop",PKG)
        old_pref=adb("exec-out","cat",PREF)
        output=adb("install","-r","candidate/Velunara-1.2.24-arm64-v8a.apk").decode()
        assert "Success" in output,output
        assert adb("exec-out","cat",PREF)==old_pref
        proof["directOfficialRecovery"]=True
        proof["oldOtaInstalled"]=False
        proof["prefsBytesIdenticalImmediatelyAfterInstall"]=True
    else:
        if nodes(ui(),"Install update",True):
            tap("Install update",timeout=20,exact=True)
        for _ in range(3):
            tree=ui()
            if nodes(tree,"Allow from this source",True):
                snapshot("06-android-unknown-source-permission")
                tap("Allow from this source",exact=True)
                adb("shell","input","keyevent","4")
                time.sleep(2)
                if nodes(ui(),"Install update",True):
                    tap("Install update",exact=True)
                continue
            if nodes(tree,"Update",True):
                snapshot("07-android-update-confirmation")
                tap("Update",exact=True)
                break
            if nodes(tree,"Install",True):
                snapshot("07-android-update-confirmation")
                tap("Install",exact=True)
                break
            time.sleep(5)
        for _ in range(45):
            if current_package_code()=="47": break
            time.sleep(2)
        assert current_package_code()=="47","Real OTA did not install"
        proof["oldOtaInstalled"]=True
        proof["directOfficialRecovery"]=False
    after=package_info(47,"1.2.24")
    proof["newPackage"]=after
    assert before["firstInstallTime"]==after["firstInstallTime"]
    assert before["lastUpdateTime"]!=after["lastUpdateTime"]
    assert marker()==old_marker
    proof["installedApkSha256"]=installed_digest()
    assert proof["installedApkSha256"]=="362cd657e5c9cd6fa80b6d21f061249cea731237f59adfc183bb2450b5aaa4ce"
    proof["firstInstallTimePreserved"]=True
    proof["setupStatePreserved"]=True
    launch()
    normal_ui()
    assert marker()==old_marker
    snapshot("08-new-normal-launch")
    show_updates()
    wait_node("Velunara is up to date",timeout=60,exact=True)
    proof["newCheckerUpToDate"]=True
    proof["newCheckerLabels"]=app_labels(ui())
    snapshot("09-new-live-check-up-to-date")
    print(json.dumps(proof,indent=2))
finally:
    (OUT/"device-verification.json").write_text(json.dumps(proof,indent=2)+"\n")
    try:
        snapshot("99-last-screen")
        (OUT/"last-ui.xml").write_bytes(adb("shell","cat",UI_PATH))
        (OUT/"runtime-errors.txt").write_bytes(adb("logcat","-d","-t","300","AndroidRuntime:E","*:S"))
    except subprocess.CalledProcessError:
        pass
