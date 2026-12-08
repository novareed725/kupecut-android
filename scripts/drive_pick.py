"""لقطة قايمة أنواع الوحدات بس — من كارت المشروع، من غير قايمة جانبية."""

import time

from drive import (
    ACT, APP, adb, dump, ensure_app, find_text, log, nodes,
    save_nodes, screencap, scroll, tap, tap_text,
)


def main():
    adb("shell", "pm", "clear", APP)
    time.sleep(1)
    adb("shell", "am", "start", "-n", ACT, "--ez", "seed", "true")
    time.sleep(8)
    ensure_app("start")

    card = find_text(["مطبختجريبي"])
    if card:
        tap(card["cx"], card["cy"], wait=2.8)
    else:
        log("MISS project card")
    time.sleep(1.5)
    ensure_app("project")

    if tap_text("إنشاءوحدةجديدة", tries=3):
        time.sleep(2.5)
        if tap_text("خزانةسفلية", tries=3):
            time.sleep(1.8)
            save_nodes("p-01-type-menu", nodes(dump()))
            screencap("p-01-type-menu")
            for i in range(6):
                scroll()
                screencap("p-02-type-menu-%d" % (i + 2))
            # آخر الشاشة: نتأكد إن آخر نوع مش متقطع
            for _ in range(4):
                scroll()
            screencap("p-03-type-menu-bottom")
        else:
            log("MISS type row")
    else:
        log("MISS new unit button")
    log("picker run done")


if __name__ == "__main__":
    main()
