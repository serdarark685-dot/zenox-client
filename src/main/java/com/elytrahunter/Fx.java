package com.elytrahunter;

import net.minecraft.class_11719;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_2960;

/** UI fonts: Outfit Regular / Bold bundled in assets/elytrahunter/font (ui.json, ui_bold.json). */
final class Fx {
    private static final class_2583 FONT = class_2583.field_24360
            .method_27704(new class_11719.class_11721(class_2960.method_60655("elytrahunter", "ui")));
    private static final class_2583 FONT_BOLD = class_2583.field_24360
            .method_27704(new class_11719.class_11721(class_2960.method_60655("elytrahunter", "ui_bold")));

    /** Larger fonts used by the resolution-independent ClickGUI / side tab (see Gfx). */
    private static final class_2583 FONT_HD = class_2583.field_24360
            .method_27704(new class_11719.class_11721(class_2960.method_60655("elytrahunter", "ui_hd")));
    private static final class_2583 FONT_HD_BOLD = class_2583.field_24360
            .method_27704(new class_11719.class_11721(class_2960.method_60655("elytrahunter", "ui_hd_bold")));

    private Fx() {}

    static class_2561 h(String s) {
        return class_2561.method_43470(s).method_10862(FONT_HD);
    }

    static class_2561 hb(String s) {
        return class_2561.method_43470(s).method_10862(FONT_HD_BOLD);
    }

    static class_2561 t(String s) {
        return class_2561.method_43470(s).method_10862(FONT);
    }

    static class_2561 b(String s) {
        return class_2561.method_43470(s).method_10862(FONT_BOLD);
    }
}
