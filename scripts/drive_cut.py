"""لقطتان بس: شاشة التقطيع وقايمة أنواع الوحدات — بدون أي تصدير PDF."""

import time

from drive import (
    ACT, APP, adb, dump, ensure_app, find_exact, find_text, log, nodes,
    open_drawer, save_nodes, screencap, scroll, scroll_top, search, tap, tap_text,
)


def at_root(tries=3):
    """يرجّع التطبيق لشاشة فيها زرار القايمة (بضغط رجوع لو فيه نافذة مفتوحة)."""
    for _ in range(tries):
        for n in nodes(dump()):
            if (n["desc"] or "").strip().startswith("القائمة"):
                return True
        adb("shell", "input", "keyevent", "4")
        time.sleep(1.5)
        ensure_app("root")
    return False


def go(menu_label, heading, tries=2):
    for _ in range(tries):
        if not at_root():
            log("not at root for", menu_label)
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

    # 1) شاشة التقطيع من القايمة
    if go("التقطيع", "التقطيع"):
        save_nodes("g-01-cutting", nodes(dump()))
        screencap("g-01-cutting")
        for i in range(5):
            scroll()
            screencap("g-02-cutting-%d" % (i + 2))
    else:
        screencap("g-00-stuck-cutting")

    # 2) قايمة أنواع الوحدات
    if go("المشاريع", "المشاريع"):
        p = search(["مطبختجريبي"], down=3)
        if p:
            tap(p["cx"], p["cy"], wait=2.5)
            time.sleep(1.2)
            ensure_app("project")
            if tap_text("إنشاءوحدةجديدة", tries=2):
                time.sleep(2)
                if tap_text("خزانةسفلية", tries=2):
                    time.sleep(1.6)
                    save_nodes("g-10-type-menu", nodes(dump()))
                    screencap("g-10-type-menu")
                    for i in range(6):
                        scroll()
                        screencap("g-11-type-menu-%d" % (i + 2))
                else:
                    log("MISS type row")
            else:
                log("MISS new unit button")
        else:
            log("MISS project card")
    log("cut/picker run done")


if __name__ == "__main__":
    main()
