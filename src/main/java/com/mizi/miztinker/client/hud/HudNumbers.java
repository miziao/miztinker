package com.mizi.miztinker.client.hud;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Client render-thread number formatting shared by HUD value providers. */
public final class HudNumbers {
    private static final DecimalFormat NORMAL = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));
    private static final DecimalFormat LARGE = new DecimalFormat("0.##E0", DecimalFormatSymbols.getInstance(Locale.ROOT));
    private HudNumbers() {}
    public static String format(double value) { return (Math.abs(value) >= 100000 ? LARGE : NORMAL).format(value); }
}
