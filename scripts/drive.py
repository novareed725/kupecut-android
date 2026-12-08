import os, re, subprocess, time, xml.etree.ElementTree as ET

OUT = "shots"
os.makedirs(OUT, exist_ok=True)


def log(*a):
    print(" ".join(str(x) for x in a), flush=True)


def adb(*a):
    r = subprocess.run(["adb"] + list(a), capture_output=True)
    return r.stdout.decode("utf-8", "replace")


def dump():
    for _ in range(6):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        x = adb("shell", "cat", "/sdcard/ui.xml")
        if "<hierarchy" in x:
            return x
        time.sleep(1.5)
    return ""


def nodes(x):
    out = []
    try:
        root = ET.fromstring(x)
    except Exception:
        return out
    for n in root.iter("node"):
        b = n.get("bounds") or ""
        m = re.match(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]", b)
        if not m:
            continue
        x1, y1, x2, y2 = map(int, m.groups())
        out.append({
            "text": (n.get("text") or "").strip(),
            "desc": (n.get("content-desc") or "").strip(),
            "cls": n.get("class") or "",
            "cx": (x1 + x2) // 2, "cy": (y1 + y2) // 2,
        })
    return out


def find(x, *needles, exact=False):
    for n in nodes(x):
        hay = n["text"] + " | " + n["desc"]
        if exact:
            if any(n["text"] == s or n["desc"] == s for s in needles):
                return n
        elif all(s in hay for s in needles):
            return n
    return None


def tap(x, y, wait=1.3):
    adb("shell", "input", "tap", str(x), str(y))
    time.sleep(wait)


def tap_text(*needles, exact=False, tries=5, wait=1.5):
    for _ in range(tries):
        n = find(dump(), *needles, exact=exact)
        if n:
            log("tap", needles, "->", (n["text"] or n["desc"])[:40])
            tap(n["cx"], n["cy"])
            return True
        time.sleep(wait)
    log("MISS", needles)
    return False


def screencap(name):
    time.sleep(0.8)
    p = os.path.join(OUT, name + ".png")
    r = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True)
    with open(p, "wb") as f:
        f.write(r.stdout)
    log("shot", p, len(r.stdout))


def set_field(label, value):
    for _ in range(4):
        n = find(dump(), label)
        if not n:
            time.sleep(1.2)
            continue
        tap(n["cx"], n["cy"])
        adb("shell", "input", "keyevent", "123")
        for _ in range(14):
            adb("shell", "input", "keyevent", "67")
        adb("shell", "input", "text", str(value))
        time.sleep(0.5)
        log("set", label, "=", value)
        return True
    log("MISS field", label)
    return False


def scroll():
    adb("shell", "input", "swipe", "540", "1650", "540", "750", "300")
    time.sleep(1.2)


def main():
    adb("shell", "pm", "clear", "com.nova.kupecut")
    time.sleep(1)
    adb("shell", "am", "start", "-n", "com.nova.kupecut/.ui.MainActivity")
    time.sleep(7)
    screencap("01-dashboard")

    tap_text("المشاريع")
    screencap("02-projects")

    tap_text("مشروع جديد")
    time.sleep(1.5)
    set_field("اسم المشروع", "Kitchen")
    adb("shell", "input", "keyevent", "4")
    time.sleep(0.8)
    screencap("03-new-project-dialog")

    tap_text("إنشاء", exact=True)
    time.sleep(2.5)
    screencap("04-project")

    tap_text("إنشاء وحدة جديدة")
    time.sleep(2.5)
    screencap("05-unit-form")

    for lbl, val in [("العرض (سم)", "100"), ("الارتفاع (سم)", "80"), ("العمق (سم)", "60"),
                     ("عدد الرفوف", "2"), ("عدد الضلف", "2")]:
        set_field(lbl, val)
    adb("shell", "input", "keyevent", "4")
    time.sleep(1)
    screencap("06-unit-form-filled")

    tap_text("إضافة الوحدة")
    time.sleep(3)
    screencap("07-unit-parts")
    scroll()
    screencap("08-unit-parts-scrolled")

    tap_text("إعدادات التقطيع")
    time.sleep(2)
    screencap("09-settings")
    scroll()
    screencap("10-settings-scrolled")

    with open(os.path.join(OUT, "ui-tree-last.xml"), "w") as f:
        f.write(dump())


main()
