"""لقطات نتيجة التقطيع بعد جدول الدخل: أرقام فوق، شرائح الألواح، رسمة اللوح، جدول القطع، تسلسل القص.

الجدول بقى ٢٠ سطر، فمحتاجين سكرول أعمق من الأول عشان نوصل للنتيجة.
"""

import time

from drive import (
    ACT,
    APP,
    adb,
    dump,
    ensure_app,
    log,
    nodes,
    open_drawer,
    save_nodes,
    screencap,
    scroll,
    scroll_top,
    tap_text,
)


def main():
    adb("shell", "pm", "clear", APP)
    time.sleep(1)
    adb("shell", "am", "start", "-n", ACT, "--ez", "seed", "true")
    time.sleep(8)
    ensure_app("start")

    scroll_top()
    open_drawer()
    time.sleep(1.5)
    if not tap_text("التقطيع", tries=2):
        log("MISS cutting row")
        return
    time.sleep(9)
    ensure_app("cut")
    save_nodes("y-00-cut-table", nodes(dump()))
    screencap("y-00-cut-table")

    # ننزل لحد ما نلاقي كلمة «الهدر» أو «قائمة القطع» (يعني النتيجة ظهرت)
    hit = False
    for i in range(18):
        scroll()
        ns = nodes(dump())
        joined = "".join((n["text"] or "") for n in ns)
        if ("الهدر" in joined) or ("قائمة القطع" in joined) or ("لوح 1" in joined):
            hit = True
            save_nodes("y-01-cut-kpi", ns)
            screencap("y-01-cut-kpi")
            for j in range(3):
                scroll()
                screencap("y-02-cut-board-%d" % (j + 2))
            break
    if not hit:
        log("MISS cut result")
        save_nodes("y-09-cut-end", nodes(dump()))
        screencap("y-09-cut-end")
    log("cut result run done")


if __name__ == "__main__":
    main()
