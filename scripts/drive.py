import os, re, subprocess, time, xml.etree.ElementTree as ET

OUT = "shots"
os.makedirs(OUT, exist_ok=True)
APP = "com.nova.kupecut"
ACT = APP + "/.ui.MainActivity"


def log(*a):
    print(" ".join(str(x) for x in a), flush=True)


def adb(*a):
    r = subprocess.run(["adb"] + list(a), capture_output=True)
    return r.stdout.decode("utf-8", "replace")


def dump():
    for _ in range(5):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        x = adb("shell", "cat", "/sdcard/ui.xml")
        if "<hierarchy" in x:
            return x
        time.sleep(1.2)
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
        out.append(dict(text=(n.get("text") or "").strip(), desc=(n.get("content-desc") or "").strip(),
                        cls=n.get("class") or "", cx=(x1 + x2) // 2, cy=(y1 + y2) // 2,
                        y1=y1, y2=y2, x1=x1, x2=x2))
    return out


def norm(s):
    return re.sub(r"\s+", "", s or "")


def save_nodes(tag, ns):
    with open(os.path.join(OUT, "nodes-%s.txt" % tag), "w") as f:
        for n in ns:
            f.write("%s | %s | %s | %d,%d\n" % (n["cls"], n["text"], n["desc"], n["cx"], n["cy"]))


def foreground():
    out = adb("shell", "dumpsys", "window", "windows")
    m = re.search(r"mCurrentFocus=Window\{[^}]*?\s([\w\.]+)/([\w\.\$]+)\}", out)
    return m.group(1) if m else ""


def ensure_app(step):
    fg = foreground()
    log("foreground[%s] = %s" % (step, fg))
    if not fg.startswith(APP):
        log("app not in foreground, relaunching")
        adb("shell", "am", "start", "-n", ACT)
        time.sleep(4)


def tap(x, y, wait=1.4):
    adb("shell", "input", "tap", str(x), str(y))
    time.sleep(wait)


def find_text(needles, cls=None):
    for n in nodes(dump()):
        hay = norm(n["text"]) + "|" + norm(n["desc"])
        if cls and cls not in n["cls"]:
            continue
        if all(norm(s) in hay for s in needles):
            return n
    return None


def scroll_to(needles, cls=None, max_scrolls=6):
    for i in range(max_scrolls + 1):
        n = find_text(needles, cls)
        if n and 120 < n["cy"] < 1420:
            return n
        scroll()
    return find_text(needles, cls)


def tap_text(*needles, cls=None, tries=3, wait=1.5):
    for _ in range(tries):
        n = find_text(needles, cls)
        if n:
            if not (120 < n["cy"] < 1420):
                n = scroll_to(needles, cls) or n
            log("tap", needles, "->", n["text"][:30], n["cy"])
            tap(n["cx"], n["cy"])
            return True
        time.sleep(wait)
    log("MISS", needles)
    return False


def screencap(name):
    time.sleep(0.9)
    p = os.path.join(OUT, name + ".png")
    r = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True)
    with open(p, "wb") as f:
        f.write(r.stdout)
    log("shot", p, len(r.stdout))


def keyboard_shown():
    return "mInputShown=true" in adb("shell", "dumpsys", "input_method")


def hide_keyboard():
    if keyboard_shown():
        adb("shell", "input", "keyevent", "4")
        time.sleep(0.8)


def edits():
    return [n for n in nodes(dump()) if "EditText" in n["cls"]]


def set_edit(idx, value, tag=""):
    for _ in range(3):
        es = edits()
        if idx < len(es):
            n = es[idx]
            guard = 0
            while n["cy"] > 1380 and guard < 5:
                scroll()
                es = edits()
                if idx < len(es):
                    n = es[idx]
                guard += 1
            tap(n["cx"], n["cy"])
            adb("shell", "input", "keyevent", "123")
            for _ in range(10):
                adb("shell", "input", "keyevent", "67")
            adb("shell", "input", "text", str(value))
            time.sleep(0.4)
            got = edits()
            now = got[idx]["text"] if idx < len(got) else ""
            hide_keyboard()
            log("set edit", idx, "=", value, tag, "-> now", now)
            if norm(now) == norm(value):
                return True
            # محاولة تانية: امسح كل حاجة الأول
            got = edits()
            if idx < len(got):
                tap(got[idx]["cx"], got[idx]["cy"])
                adb("shell", "input", "keyevent", "123")
                for _ in range(25):
                    adb("shell", "input", "keyevent", "67")
                adb("shell", "input", "text", str(value))
                time.sleep(0.4)
                hide_keyboard()
                log("retry edit", idx, "=", value, tag)
        time.sleep(1.2)
    log("MISS edit", idx, tag, "count=", len(edits()))
    return False


def scroll():
    adb("shell", "input", "swipe", "540", "1500", "540", "700", "300")
    time.sleep(1.2)


def main():
    adb("shell", "pm", "clear", APP)
    time.sleep(1)
    adb("shell", "am", "start", "-n", ACT)
    time.sleep(7)
    ensure_app("start")
    save_nodes("01-dashboard", nodes(dump()))
    screencap("01-dashboard")

    tap_text("مشروعجديد")
    time.sleep(2)
    ensure_app("project-form")
    save_nodes("02-project-form", nodes(dump()))
    set_edit(0, "Kitchen")
    set_edit(1, "Ahmed")
    screencap("02-project-form")

    tap_text("إنشاءالمشروع")
    time.sleep(2.5)
    ensure_app("project")
    save_nodes("03-project", nodes(dump()))
    screencap("03-project")

    tap_text("إنشاءوحدةجديدة")
    time.sleep(2.5)
    ensure_app("unit-form")
    save_nodes("04-unit-form", nodes(dump()))
    screencap("04-unit-form")

    set_edit(1, "100", "width")
    set_edit(2, "80", "height")
    set_edit(3, "60", "depth")
    set_edit(4, "2", "shelves")
    set_edit(5, "2", "doors")
    screencap("05-unit-form-filled")

    tap_text("إضافةالوحدة")
    time.sleep(3)
    ensure_app("project-with-unit")
    save_nodes("06-project-with-unit", nodes(dump()))
    screencap("06-project-with-unit")

    tap_text("قائمةالأجزاء")
    time.sleep(2.5)
    ensure_app("unit-parts")
    save_nodes("07-unit-parts", nodes(dump()))
    screencap("07-unit-parts")
    scroll()
    screencap("08-unit-parts-scrolled")

    tap_text("تصديرPDFللوحدة")
    time.sleep(3)
    ensure_app("pdf")
    save_nodes("08b-pdf-preview", nodes(dump()))
    screencap("08b-pdf-preview")
    adb("shell", "input", "keyevent", "4")
    time.sleep(1.5)

    tap_text("إعداداتالتقطيع")
    time.sleep(2)
    ensure_app("settings")
    save_nodes("09-settings", nodes(dump()))
    screencap("09-settings")
    scroll()
    screencap("10-settings-scrolled")

    tap_text("المشاريع")
    time.sleep(2)
    ensure_app("projects")
    save_nodes("11-projects", nodes(dump()))
    screencap("11-projects")

    tap_text("لوحةالتحكم")
    time.sleep(2)
    ensure_app("dashboard2")
    save_nodes("12-dashboard-filled", nodes(dump()))
    screencap("12-dashboard-filled")

    with open(os.path.join(OUT, "logcat.txt"), "w") as f:
        f.write(adb("logcat", "-d", "-b", "crash", "-b", "main", "-t", "3000"))


main()
