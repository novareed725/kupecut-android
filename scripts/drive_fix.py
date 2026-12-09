"""لقطات دفعة الإصلاحات (٩ ديسمبر ٢٠٢٦): كروت المقاسات، شاشة الوحدة (خانات + خامات + مجسّم)،
نموذج الوحدة (حقول الأدراج)، شاشة التقطيع الجديدة (أرقام + شرائح + رسمة + جدول)،
تصدير PDF بالمعاينة الأول، وإعدادات الشريط بالحروف، وزرار الرجوع.

بيستخدم نفس أدوات drive.py.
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


def tap_class(cls_part, wait=2.2):
    """يدوس على أول عنصر بالكلاس المطلوب (زي مفتاح التشغيل)."""
    for n in nodes(dump()):
        if cls_part.lower() in n["cls"].lower():
            tap(n["cx"], n["cy"], wait=wait)
            return True
    log("MISS class", cls_part)
    return False


def main():
    adb("shell", "pm", "clear", APP)
    time.sleep(1)
    adb("shell", "am", "start", "-n", ACT, "--ez", "seed", "true")
    time.sleep(8)
    ensure_app("start")
    screencap("x-00-home")

    # ١) كروت المشاريع: المقاسات (كلمة صغيرة + رقم كبير)
    card = find_text(["مطبختجريبي"])
    if card:
        tap(card["cx"], card["cy"], wait=3.0)
    else:
        log("MISS project card")
    time.sleep(1.5)
    ensure_app("project")
    save_nodes("x-01-project", nodes(dump()))
    screencap("x-01-project-cards")

    # ٢) وحدة سفلية: خانات المقاسات + الخامات + الرسمة الخطية
    unit = search(["خزانةسفلية"], down=3)
    if unit:
        tap(unit["cx"], unit["cy"], wait=3.0)
        time.sleep(1.5)
        ensure_app("unit")
        save_nodes("x-02-unit", nodes(dump()))
        screencap("x-02-unit-ground")
        scroll()
        screencap("x-03-unit-ground-materials")
        # المجسّم: زرار واحد بيبدّل الرسمة
        scroll_top()
        if tap_text("مجسّم3D", tries=2):
            time.sleep(2.5)
            screencap("x-04-unit-3d")
            # سحب بالإصبع = لف
            adb("shell", "input", "swipe", "540", "1100", "300", "1050", "600")
            time.sleep(1.5)
            screencap("x-05-unit-3d-rotated")
        adb("shell", "input", "keyevent", "4")
        time.sleep(1.5)
        ensure_app("back-from-unit")
    else:
        log("MISS unit card")

    # ٣) وحدة أدراج: خانة عدد الأدراج موجودة
    drawers = search(["ادراج"], down=6)
    if drawers:
        tap(drawers["cx"], drawers["cy"], wait=3.0)
        time.sleep(1.5)
        ensure_app("unit-drawers")
        screencap("x-06-unit-drawers")
        adb("shell", "input", "keyevent", "4")
        time.sleep(1.5)
    else:
        log("MISS drawers unit")

    # ٤) نموذج وحدة جديدة: حقول النوع (مفيش حقول أدراج للسفلية)
    if tap_text("إنشاءوحدةجديدة", tries=2):
        time.sleep(2.5)
        ensure_app("unit-form")
        screencap("x-07-form-ground")
        scroll()
        screencap("x-08-form-ground-fields")
        adb("shell", "input", "keyevent", "4")
        time.sleep(1.5)

    # ٥) شاشة التقطيع الجديدة
    if tap_text("تقطيعالمشروع", tries=2):
        time.sleep(8)
        ensure_app("cutting")
        save_nodes("x-10-cutting", nodes(dump()))
        screencap("x-10-cutting-top")
        for i in range(5):
            scroll()
            screencap("x-11-cutting-%d" % (i + 2))
        # مفتاح التدوير: النتيجة تتغيّر قدام المستخدم
        scroll_top()
        if tap_class("Switch"):
            time.sleep(6)
            screencap("x-12-cutting-no-rotate")
        adb("shell", "input", "keyevent", "4")
        time.sleep(2)

    # ٦) تصدير PDF: المعاينة الأول وبعدها الاختيار
    if tap_text("تصديرPDFللمشروع", tries=2):
        time.sleep(6)
        ensure_app("pdf-project")
        save_nodes("x-20-pdf", nodes(dump()))
        screencap("x-20-pdf-preview")
        if tap_text("التقطيع", tries=2):
            time.sleep(5)
            screencap("x-21-pdf-without-cut")
        adb("shell", "input", "keyevent", "4")
        time.sleep(2)

    # ٧) إعدادات الشريط بالحروف
    if go("إعداداتالتقطيع", "إعداداتالتقطيع"):
        for i in range(7):
            scroll()
        screencap("x-30-settings-edge")
        scroll()
        screencap("x-31-settings-edge-2")
        # زرار الرجوع: بيرجّع خطوة مش بيطلّع من التطبيق
        adb("shell", "input", "keyevent", "4")
        time.sleep(2)
        ensure_app("after-back")
        screencap("x-32-after-back")

    # ٨) جدول الدخل في قسم التقطيع: الطول · العرض · الكمية · الخامة + النتيجة
    if go("التقطيع", "التقطيع"):
        time.sleep(7)
        ensure_app("cut-table")
        save_nodes("x-40-cut-table", nodes(dump()))
        screencap("x-40-cut-table")
        for i in range(4):
            scroll()
            screencap("x-41-cut-result-%d" % (i + 2))

    log("fix run done")


if __name__ == "__main__":
    main()
