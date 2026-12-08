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
    out = adb("shell", "dumpsys", "activity", "activities")
    m = re.search(r"(?:topResumedActivity|mResumedActivity)[^\n]*?([\w\.]+)/([\w\.\$]+)", out)
    if m:
        return m.group(1)
    out = adb("shell", "dumpsys", "window", "windows")
    m = re.search(r"mCurrentFocus=Window\{[^}]*?[\s/]([\w\.]+)/([\w\.\$]+)\}", out)
    return m.group(1) if m else ""


def ensure_app(step):
    """لو التطبيق مش في المقدمة (شاشة إشعارات أو تطبيق تاني) نرجّعه قبل أي تصوير."""
    fg = foreground()
    log("foreground[%s] = %s" % (step, fg))
    if fg.startswith(APP):
        return
    for attempt in range(2):
        if fg.startswith("com.android.systemui"):
            adb("shell", "input", "keyevent", "4")
            time.sleep(1)
        adb("shell", "input", "keyevent", "3")
        time.sleep(1)
        adb("shell", "am", "start", "-n", ACT)
        time.sleep(4)
        fg = foreground()
        log("foreground[%s retry%d] = %s" % (step, attempt + 1, fg))
        if fg.startswith(APP):
            return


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


def scroll_to(needles, cls=None, max_scrolls=10):
    for i in range(max_scrolls + 1):
        n = find_text(needles, cls)
        if n and 130 < n["cy"] < 1400:
            return n
        if n and n["cy"] <= 130:
            adb("shell", "input", "swipe", "540", "700", "540", "1500", "300")
            time.sleep(1.0)
        else:
            scroll()
    return find_text(needles, cls)


def scroll_top():
    for _ in range(6):
        adb("shell", "input", "swipe", "540", "600", "540", "1600", "250")
        time.sleep(0.6)


def find_prefix(prefix, down=8):
    for _ in range(down + 1):
        for n in nodes(dump()):
            for part in (norm(n["text"]), norm(n["desc"])):
                if part.startswith(prefix):
                    return n
        scroll()
    return None


def find_exact(text, down=0):
    """عنصر نصه بالظبط كذا (بعد شيل المسافات) — عشان «عرض 1» متلاقيش «عرض 100»."""
    for _ in range(down + 1):
        for n in nodes(dump()):
            if norm(n["text"]) == norm(text) or norm(n["desc"]) == norm(text):
                return n
        scroll()
    return None


def search(needles, cls=None, down=7):
    n = find_text(needles, cls)
    if n:
        return n
    for _ in range(down):
        scroll()
        n = find_text(needles, cls)
        if n:
            return n
    return None


def open_drawer():
    """القائمة الجانبية: بنلاقي أيقونة القائمة في الهيدر وندوس عليها."""
    for _ in range(3):
        for n in nodes(dump()):
            if norm(n["desc"]).startswith("القائمة") or norm(n["text"]) == "قائمة":
                tap(n["cx"], n["cy"], wait=1.2)
                return True
        time.sleep(0.8)
    log("MISS drawer button")
    return False


def tap_text(*needles, cls=None, tries=3, wait=1.5):
    for attempt in range(tries):
        n = search(needles, cls)
        if n:
            if not (120 < n["cy"] < 1420):
                n = scroll_to(needles, cls) or n
            log("tap", needles, "->", n["text"][:30], n["cy"])
            tap(n["cx"], n["cy"])
            return True
        # مش لاقيه: ارجع لأول الشاشة الأول (يمكن بقى فوق حدود الشاشة) وبعدين جرب تاني
        if attempt < tries - 1:
            scroll_top()
            time.sleep(wait)
    log("MISS", needles)
    adb("shell", "input", "keyevent", "4")
    time.sleep(0.8)
    return False


def pull_downloads():
    dst = os.path.join(OUT, "downloads")
    subprocess.run(["adb", "pull", "/sdcard/Download", dst], capture_output=True)
    log("pulled downloads ->", dst)
    for root, _, files in os.walk(dst):
        for f in files:
            log("  file:", os.path.join(root, f))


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


FAST = os.environ.get("FAST") == "1"


def main():
    adb("shell", "pm", "clear", APP)
    time.sleep(1)
    adb("shell", "am", "start", "-n", ACT, "--ez", "seed", "true")
    time.sleep(8)
    ensure_app("start")
    save_nodes("01-dashboard", nodes(dump()))
    screencap("01-dashboard")

    # كارت آخر مشروع بقى هو الزرار
    card = find_text(["مطبختجريبي"])
    if card:
        log("last project card at", card["cx"], card["cy"])
        tap(card["cx"], card["cy"], wait=2.8)
    else:
        log("MISS last project card")
    time.sleep(1.5)
    ensure_app("project")
    save_nodes("03-project", nodes(dump()))
    screencap("03-project")
    scroll()
    screencap("03b-project-units")

    # PDF المشروع: نافذة «الـPDF يشمل إيه؟» وبعدها المعاينة وصفحاتها
    scroll_top()
    if tap_text("تصديرPDFللمشروع", tries=2):
        time.sleep(2)
        screencap("03c-project-pdf-dialog")
        if tap_text("تصدير", tries=2):
            time.sleep(5)
            ensure_app("project-pdf")
            save_nodes("03e-project-pdf", nodes(dump()))
            screencap("03e-project-pdf-page1")
            for i in range(3):
                scroll()
                screencap("03f-project-pdf-page%d" % (i + 2))
            scroll_top()
            time.sleep(0.8)
            if tap_text("حفظفيالتنزيلات", tries=3):
                time.sleep(2.5)
                pull_downloads()
        else:
            log("MISS PDF dialog confirm")
        adb("shell", "input", "keyevent", "4")
        time.sleep(1.5)
        ensure_app("after-project-pdf")

    # الكارت بقى هو الزرار: دوس على مقاس أول وحدة (عرض 100)
    scroll_top()
    card = find_exact("عرض 100", down=4)
    if card:
        log("unit card at", card["cx"], card["cy"], card["text"][:24])
        tap(card["cx"], card["cy"], wait=2.8)
    else:
        log("MISS unit card")
    time.sleep(1.5)
    ensure_app("unit-parts")
    save_nodes("04-unit-parts", nodes(dump()))
    screencap("04-unit-parts")
    scroll()
    screencap("05-unit-parts-scrolled")
    scroll()
    screencap("05b-unit-parts-scrolled2")

    scroll_top()
    if not tap_text("تصديرPDFللوحدة", tries=2):
        log("PDF button not found, retry after scroll_top")
        scroll_top()
    time.sleep(2)
    tap_text("تصدير", tries=2)
    time.sleep(4)
    ensure_app("pdf")
    save_nodes("06-pdf-preview", nodes(dump()))
    screencap("06-pdf-preview")
    scroll()
    screencap("06b-pdf-preview-page2")
    scroll_top()
    time.sleep(0.8)
    if tap_text("حفظفيالتنزيلات", tries=3):
        time.sleep(2.5)
        screencap("06c-pdf-saved")
        pull_downloads()
    adb("shell", "input", "keyevent", "4")
    time.sleep(1.5)
    ensure_app("after-unit-pdf")

    # وحدة بعرض مستحيل (10 سم) — التحذير لازم يبان في الشاشة وفي الـPDF
    scroll_top()
    small = find_exact("عرض 1", down=4)
    if small:
        log("small unit card", small["text"][:24], small["cx"], small["cy"])
        tap(small["cx"], small["cy"], wait=2.8)
        time.sleep(1.5)
        ensure_app("small-parts")
        screencap("11-small-unit")
        scroll()
        screencap("12-small-parts")
        scroll_to("الرقمزياماهو")
        screencap("13-small-parts-warning")
        scroll_top()
        if tap_text("تصديرPDFللوحدة", tries=2):
            time.sleep(2)
            tap_text("تصدير", tries=2)
            time.sleep(4)
            ensure_app("small-pdf")
            screencap("14-small-pdf-page1")
            for _ in range(2):
                scroll()
            screencap("15-small-pdf-page2")
            scroll_top()
            time.sleep(0.8)
            if tap_text("حفظفيالتنزيلات", tries=3):
                time.sleep(2.5)
                pull_downloads()
            adb("shell", "input", "keyevent", "4")
            time.sleep(1.5)
        adb("shell", "input", "keyevent", "4")
        time.sleep(1.5)
    else:
        log("MISS small unit row")

    # نوعين الحوض: وحدة حوض وحوض ثابت — الصفحة والقطع والرسمة (§١٢)
    for tag, label in (() if FAST else (("21-sink-unit", "وحدةحوض"), ("22-sink-fixed-unit", "حوضثابت"))):
        scroll_top()
        sink_card = search([label], down=5)
        if sink_card:
            log("sink card", tag, sink_card["cx"], sink_card["cy"], sink_card["text"][:24])
            tap(sink_card["cx"], sink_card["cy"], wait=2.8)
            time.sleep(1.5)
            ensure_app(tag)
            save_nodes(tag, nodes(dump()))
            screencap(tag)
            scroll()
            screencap(tag + "-parts")
            scroll_top()
            if tap_text("تصديرPDFللوحدة", tries=2):
                time.sleep(3.5)
                screencap(tag + "-pdf")
                if tap_text("حفظفيالتنزيلات", tries=2):
                    time.sleep(2.5)
                    pull_downloads()
                adb("shell", "input", "keyevent", "4")
                time.sleep(1.5)
            adb("shell", "input", "keyevent", "4")
            time.sleep(1.5)
        else:
            log("MISS sink card", tag)

    # مشروع فيه 40 وحدة — تصدير PDF للمشروع ولازم يعدّي صفحة
    open_drawer()
    tap_text("المشاريع")
    time.sleep(3)
    scroll_top()
    time.sleep(1)
    save_nodes("16-projects", nodes(dump()))
    big = None if FAST else (search(["مشروعكبيرللاختبار"], down=4) or search(["712.976"], down=4))
    if big:
        # كارت المشروع بقى هو الزرار — مفيش زرار «افتح المشروع» خلاص
        log("big project card", big["cy"], big["cx"])
        tap(big["cx"], big["cy"])
        time.sleep(4)
        screencap("16-big-project")
        if tap_text("تصديرPDFللمشروع", tries=2):
            # نافذة اختيار أجزاء الـPDF (وحدات/ملخص/تقطيع) — بنأكدها زي ما هي
            time.sleep(1.5)
            tap_text("تصدير", tries=2)
            time.sleep(4)
            screencap("17-big-pdf-page1")
            for _ in range(3):
                scroll()
            screencap("18-big-pdf-page2")
            scroll_top()
            time.sleep(0.8)
            if tap_text("حفظفيالتنزيلات", tries=2):
                time.sleep(2.5)
                pull_downloads()
            adb("shell", "input", "keyevent", "4")
            time.sleep(1.5)
    else:
        log("MISS big project")

    # قايمة نوع الوحدة المنسدلة: عناوين أقسام واضحة وكل نوع تحت قسمه
    scroll_top()
    open_drawer()
    tap_text("المشاريع")
    time.sleep(2.5)
    pick_proj = search(["مطبختجريبي"], down=4) or search(["مشروعكبيرللاختبار"], down=4)
    if pick_proj:
        tap(pick_proj["cx"], pick_proj["cy"])
        time.sleep(3)
        ensure_app("picker-project")
        if tap_text("إنشاءوحدةجديدة", tries=2):
            time.sleep(2)
            ensure_app("picker-form")
            save_nodes("30-unit-form", nodes(dump()))
            screencap("30-unit-form")
            if tap_text("خزانةسفلية", tries=2):
                time.sleep(1.4)
                save_nodes("31-type-menu", nodes(dump()))
                screencap("31-type-menu")
                for k in "bcdefgh":
                    scroll()
                    screencap("31%s-type-menu" % k)
                if tap_text("حوضثابت", tries=2):
                    time.sleep(1.6)
                    save_nodes("32-type-picked", nodes(dump()))
                    screencap("32-type-picked")
                else:
                    log("MISS sink_fixed row in the type menu")
            else:
                log("MISS the type dropdown")
            adb("shell", "input", "keyevent", "4")
            time.sleep(1.2)
        adb("shell", "input", "keyevent", "4")
        time.sleep(1.2)
    else:
        log("MISS project for the type picker")

    # كل الأنواع: صفحة الوحدة والرسمة والجدول والـPDF لكل نوع محسوب
    scroll_top()
    open_drawer()
    tap_text("المشاريع")
    time.sleep(2.5)
    allp = None if FAST else search(["كلالأنواع"], down=5)
    if allp:
        tap(allp["cx"], allp["cy"])
        time.sleep(3)
        ensure_app("all-types")
        save_nodes("40-all-types", nodes(dump()))
        screencap("40-all-types")
        scroll()
        screencap("41-all-types-scrolled")
        for tag, label in (("42-wall-tray", "وحدةصوانيعلوية"),
                           ("43-shoe", "جزامةضلف"),
                           ("44-vanity", "ادراج(تسريحة/كومود)"),
                           ("45-tall", "دولابضلف+اجهزة"),
                           ("46-wardrobe", "دولاب4أجزاءمتساوية")):
            scroll_top()
            card = search([label], down=9)
            if card:
                tap(card["cx"], card["cy"], wait=2.8)
                time.sleep(1.5)
                ensure_app(tag)
                save_nodes(tag, nodes(dump()))
                screencap(tag)
                scroll()
                screencap(tag + "-parts")
                scroll_top()
                if tap_text("تصديرPDFللوحدة", tries=2):
                    time.sleep(3.5)
                    screencap(tag + "-pdf")
                    if tap_text("حفظفيالتنزيلات", tries=2):
                        time.sleep(2.0)
                        pull_downloads()
                    adb("shell", "input", "keyevent", "4")
                    time.sleep(1.2)
                adb("shell", "input", "keyevent", "4")
                time.sleep(1.2)
            else:
                log("MISS all-types card", label)
    else:
        log("MISS all-types project")

    scroll_top()
    tap_text("إعداداتالتقطيع")
    time.sleep(2)
    ensure_app("settings")
    save_nodes("07-settings", nodes(dump()))
    screencap("07-settings")
    scroll()
    screencap("08-settings-scrolled")

    # شاشة التقطيع: الملخص واللوح وتسلسل القص (لازم مايتقطعش تحت شريط التنقل)
    scroll_top()
    open_drawer()
    tap_text("التقطيع")
    time.sleep(3)
    ensure_app("cutting")
    save_nodes("09-cutting", nodes(dump()))
    screencap("09-cutting")
    for i in range(4):
        scroll()
        screencap("09b-cutting-%d" % (i + 2))
    scroll_top()

    scroll_top()
    open_drawer()
    tap_text("المشاريع")
    time.sleep(2)
    ensure_app("projects")
    save_nodes("09c-projects", nodes(dump()))
    screencap("09c-projects")

    scroll_top()
    tap_text("لوحةالتحكم")
    time.sleep(2)
    ensure_app("dashboard2")
    save_nodes("10-dashboard-filled", nodes(dump()))
    screencap("10-dashboard-filled")

    # اختبار تعدد الصفحات: PDF صناعي 60 سطر — لازم العناوين تتكرر في الصفحة التانية
    if tap_text("معاينةPDFطويل", tries=2):
        time.sleep(3.5)
        screencap("19-long-pdf-page1")
        for _ in range(2):
            scroll()
        screencap("20-long-pdf-page2")
        scroll_top()
        time.sleep(0.8)
        if tap_text("حفظفيالتنزيلات", tries=2):
            time.sleep(2.5)
            pull_downloads()
        adb("shell", "input", "keyevent", "4")
        time.sleep(1.5)

    with open(os.path.join(OUT, "logcat.txt"), "w") as f:
        f.write(adb("logcat", "-d", "-b", "crash", "-b", "main", "-t", "3000"))


if __name__ == "__main__":
    main()
