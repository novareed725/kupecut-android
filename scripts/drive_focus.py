"""لقطات مختصرة: شاشة الوحدة، قايمة الأنواع، شاشة التقطيع، وصفحات PDF الوحدة.

بيستخدم نفس أدوات drive.py (adb + uiautomator) بس بيمشي في المسار المطلوب للمراجعة بس.
"""

import time

from drive import (
    ACT,
    APP,
    adb,
    dump,
    ensure_app,
    find_exact,
    find_text,
    log,
    nodes,
    open_drawer,
    pull_downloads,
    save_nodes,
    screencap,
    scroll,
    scroll_top,
    search,
    tap,
    tap_text,
)


def go(menu_label, heading, tries=2):
    """يفتح القايمة الجانبية ويدوس على الشاشة المطلوبة ويتأكد إنها فتحت فعلاً."""
    for _ in range(tries):
        scroll_top()
        open_drawer()
        time.sleep(1.5)
        if tap_text(menu_label, tries=2):
            time.sleep(3)
            ensure_app("nav-" + heading)
            if find_text([heading]):
                return True
        time.sleep(1)
    log("MISS nav", menu_label)
    return False


def main():
    adb("shell", "pm", "clear", APP)
    time.sleep(1)
    adb("shell", "am", "start", "-n", ACT, "--ez", "seed", "true")
    time.sleep(8)
    ensure_app("start")
    screencap("f-00-home")

    # آخر مشروع
    card = find_text(["مطبختجريبي"])
    if card:
        tap(card["cx"], card["cy"], wait=2.8)
    else:
        log("MISS last project card")
    time.sleep(1.5)
    ensure_app("project")

    # شاشة الوحدة: أول وحدة (العرض 100)
    unit = find_exact("العرض 100", down=4)
    if unit:
        log("unit card", unit["cy"])
        tap(unit["cx"], unit["cy"], wait=2.8)
        time.sleep(1.5)
        ensure_app("unit")
        save_nodes("f-01-unit", nodes(dump()))
        screencap("f-01-unit")
        for i in range(3):
            scroll()
            screencap("f-02-unit-%d" % (i + 2))
        # PDF الوحدة: نافذة الأجزاء ← تصدير ← معاينة
        scroll_top()
        if tap_text("تصديرPDFللوحدة", tries=2):
            time.sleep(2)
            screencap("f-03-unit-pdf-dialog")
            if tap_text("تصدير", tries=2):
                time.sleep(5)
                ensure_app("unit-pdf")
                screencap("f-04-unit-pdf-page1")
                scroll()
                screencap("f-05-unit-pdf-page2")
                for _ in range(6):
                    scroll()
                if tap_text("حفظفيالتنزيلات", tries=2):
                    time.sleep(2.5)
                    screencap("f-06-unit-pdf-saved")
                    pull_downloads()
            adb("shell", "input", "keyevent", "4")
            time.sleep(1.5)
            ensure_app("after-unit-pdf")
        adb("shell", "input", "keyevent", "4")
        time.sleep(1.5)
    else:
        log("MISS unit card")

    # شاشة التقطيع: الملخص واللوح وتسلسل القص
    if go("التقطيع", "التقطيع"):
        save_nodes("f-10-cutting", nodes(dump()))
        screencap("f-10-cutting")
        for i in range(5):
            scroll()
            screencap("f-11-cutting-%d" % (i + 2))

    # قايمة الأنواع: لازم آخر سطر يبان كامل
    if go("المشاريع", "المشاريع"):
        p = search(["مطبختجريبي"], down=3)
        if p:
            tap(p["cx"], p["cy"], wait=2.5)
            time.sleep(1.2)
            if tap_text("إنشاءوحدةجديدة", tries=2):
                time.sleep(2)
                if tap_text("خزانةسفلية", tries=2):
                    time.sleep(1.4)
                    screencap("f-20-type-menu")
                    for i in range(6):
                        scroll()
                        screencap("f-21-type-menu-%d" % (i + 2))
                    adb("shell", "input", "keyevent", "4")
                    time.sleep(1)
                adb("shell", "input", "keyevent", "4")
                time.sleep(1)
        else:
            log("MISS project for the type picker")

    log("focus run done")


if __name__ == "__main__":
    main()
