"""Static audit for Android+ native-only packaging; not a runtime test."""
from pathlib import Path
from xml.etree import ElementTree as ET
import re
root = Path(__file__).resolve().parents[1]
main = root / "app/src/main"
manifest = ET.parse(main / "AndroidManifest.xml").getroot()
ns = "{http://schemas.android.com/apk/res/android}"
permissions = {el.get(ns+"name") for el in manifest.findall("uses-permission")}
blocked = {"android.permission.SYSTEM_ALERT_WINDOW", "android.permission.BIND_ACCESSIBILITY_SERVICE", "moe.shizuku.manager.permission.API_V23"}
assert not (blocked & permissions), blocked & permissions
assert {"android.permission.POST_NOTIFICATIONS", "android.permission.POST_PROMOTED_NOTIFICATIONS"} <= permissions
app = manifest.find("application")
assert app.get(ns+"allowBackup") == "false"
assert any(el.get(ns+"name") == ".service.InlineReplyActivity" and el.get(ns+"exported") == "false" for el in app.findall("activity"))
assert not any("AccessibilityService" in (el.get(ns+"name") or "") for el in app.findall("service"))
java = main / "java"
sources = list(java.rglob("*.kt"))
for path in sources:
    s=path.read_text()
    assert "TYPE_APPLICATION_OVERLAY" not in s, path
    assert "import rikka.shizuku" not in s, path
    assert "InlineReplyService::class.java" not in s, path
    assert "InlineReplyReceiver::class.java" not in s, path
    assert "ACTION_MANAGE_OVERLAY_PERMISSION" not in s, path
gradle=(root/"app/build.gradle.kts").read_text()
assert 'applicationId = "com.androidplus.hyperisland"' in gradle
assert 'implementation(libs.api)' not in gradle and 'implementation(libs.provider)' not in gradle
assert 'versionName = "1.0.0"' in gradle
assert (root/"LICENSE").exists()
for path in main.glob("res/values*/*.xml"):
    tree=ET.parse(path)
    if path.name=="strings.xml":
        keys=[el.get("name") for el in tree.getroot() if el.get("name")]
        assert len(keys)==len(set(keys)), f"Duplicate string: {path}"
print(f"PASS: manifest permission policy, {len(sources)} Kotlin source files, application identity, XML parsing, Apache license file")
print("NOT TESTED: merged manifest, APK compile/sign/install, rendering, actual HyperOS native Island")
