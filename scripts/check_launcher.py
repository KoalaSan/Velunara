"""Validate the launcher alias even when aapt2 badging omits aliases."""
import sys
import xml.etree.ElementTree as ET

android = "{http://schemas.android.com/apk/res/android}"
app = ET.parse(sys.argv[1]).getroot().find("application")
target = "com.velunara.browser.activity.MainActivity"
alias = app.find(f"activity-alias[@{android}name='com.velunara.browser.appicon.Bloom']")
if alias is None or alias.get(android + "targetActivity") != target:
    sys.exit("Wrong launcher alias or target")
activity = app.find(f"activity[@{android}name='{target}']")
if activity is None or activity.get(android + "enabled", "true") != "true":
    sys.exit("Launcher activity missing or disabled")
if alias.get(android + "enabled", "true") != "true" or alias.get(android + "exported") != "true":
    sys.exit("Launcher alias must be enabled and exported")
if not any(
    intent.find(f"action[@{android}name='android.intent.action.MAIN']") is not None
    and intent.find(f"category[@{android}name='android.intent.category.LAUNCHER']") is not None
    for intent in alias.findall("intent-filter")
):
    sys.exit("Missing MAIN/LAUNCHER intent filter")
