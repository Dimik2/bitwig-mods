package io.github.badwor7h.rgbcolorpicker;

import bitwig.obf.JW; // a text value
import bitwig.obf.cId; // the colour palette, as shown in every Inspector and right-click menu
import bitwig.obf.cIg; // the "import palette from image" dialog
import bitwig.obf.dLt; // makes the widget for a palette's name
import bitwig.obf.dLy; // a menu item
import bitwig.obf.dMZ; // the in-place editor for one line of text
import bitwig.obf.dMt; // a menu
import bitwig.obf.dou; // the mouse pointer, with the open menus: beI(x, y) the menu under it
import bitwig.obf.dtj; // an open menu, as the pointer sees it
import bitwig.obf.dtl; // passes mouse events to open menus
import bitwig.obf.dwF; // a widget
import bitwig.obf.eqR; // a raw mouse release
import bitwig.obf.uB1; // a value
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import com.bitwig.ramona.core.EO; // a widget's property
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/** Puts {@link Picker} where Bitwig shows the swatches of a colour palette. */
public final class RgbColorPicker {
    static final String ID = "rgb-color-picker";
    static final String VERSION = "0.1.0";
    static final Bml.Mod MOD = Bml.mod(ID);
    private static final String ON = "on";
    private static final String MENU_ITEM = "RGB Picker";
    private static final List<WeakReference<cId>> SHOWN = new ArrayList<>();
    private static dtl releasing;

    private RgbColorPicker() { }

    static boolean on() { return MOD.settings().getBoolean(ON, true); }

    /** Switches between the picker and Bitwig's palettes, wherever one is shown now. */
    private static void set(boolean on) {
        if (on == on()) return;
        MOD.settings().putBoolean(ON, on);
        MOD.settings().flush();
        for (WeakReference<cId> r : new ArrayList<>(SHOWN)) {
            cId palette = r.get();
            try {
                // A new maker makes Bitwig build the swatches' place again
                if (palette != null && !palette.L_()) palette.byf.beI((dLt) name -> make(palette, (String) name));
            } catch (Throwable t) {
                log("rebuilding a palette failed", t);
            }
        }
    }

    private static dwF make(cId palette, String name) {
        SHOWN.removeIf(r -> r.get() == null || r.get() == palette || r.get().L_());
        SHOWN.add(new WeakReference<>(palette));
        if (on()) {
            try {
                return Picker.boxed(palette);
            } catch (Throwable t) {
                log("building the picker failed", t);
            }
        }
        return palette.unz(name); // Bitwig's swatches
    }

    @Hook(target = cId.class, method = "byf(Ljava/lang/String;)LdwF;", at = At.REPLACE_CALL,
          callOwner = cId.class, call = "unz(Ljava/lang/String;)LdwF;", occurrence = 1, id = "swatches")
    public static dwF swatches(cId palette, String name) {
        return make(palette, name);
    }

    // ---------------------------------------------------------------- the palette menu

    /** "RGB Picker" above Bitwig's palettes. */
    @Hook(target = cId.class, method = "Gef(LdMt;)V", at = At.REPLACE_CALL,
          callOwner = dMt.class, call = "Gef(Ljava/lang/String;)V", occurrence = 1, id = "menu-item")
    public static void menuItem(dMt menu, String factoryTitle) {
        try {
            dLy item = menu.beI(MENU_ITEM, (Runnable) () -> set(!on()));
            item.wGt(on() ? "checkbox_on.svg" : "checkbox_off.svg");
            item.beI((java.util.function.Predicate) open -> open == menu); // closes this menu only, as a palette does
            menu.fpX(); // a line before the next item
        } catch (Throwable t) {
            log("adding the menu item failed", t);
        }
        menu.Gef(factoryTitle);
    }

    /** No palette is ticked while the picker is shown. */
    @Hook(target = cId.class, method = "beI(LdMt;Ljava/io/File;ZZ)V", at = At.REPLACE_CALL,
          callOwner = cId.class, call = "beI(Lcom/bitwig/ramona/core/EO;LuB1;)V", occurrence = 1, id = "palette-tick")
    public static void paletteTick(EO icon, uB1 tick) {
        if (on() && icon.isSettable()) icon.setValue("checkbox_off.svg");
        else cId.beI(icon, tick);
    }

    /** Choosing a palette brings its swatches back. */
    @Hook(target = cId.class, method = "Anf(Ljava/lang/String;)V", at = At.REPLACE_CALL,
          callOwner = cId.class, call = "beI(Ljava/lang/String;)V", occurrence = 1, id = "palette-chosen")
    public static void paletteChosen(cId palette, String name) {
        palette.beI(name);
        set(false);
    }

    /** So does importing one. */
    @Hook(target = cIg.class, method = "beI(I)V", at = At.REPLACE_CALL,
          callOwner = JW.class, call = "setValue(Ljava/lang/Object;)V", occurrence = 1, id = "palette-imported")
    public static void paletteImported(JW palette, Object name) {
        palette.setValue(name);
        set(false);
    }

    // ---------------------------------------------------------------- the hex code's editor

    // A hook, because Patchbay can't open the editor's private methods: public, they would clash with others of the same name
    @Hook(target = dMZ.class, method = "qGB()V", at = At.ENTRY, id = "hex-editor")
    public static void hexEditor(@This dMZ editor) {
        try {
            Picker.opened(editor);
        } catch (Throwable t) {
            log("styling the hex editor failed", t);
        }
    }

    // ---------------------------------------------------------------- drags that end over a menu

    /*
     * With a menu open, Bitwig gives a mouse release to the menu item under the pointer, so a drag that
     * left the picker would run that item, and the picker would never hear of the release.
     */
    @Hook(target = dtl.class, method = "beI(LeqR;)LepY;", at = At.ENTRY, id = "menu-release")
    public static void menuRelease(@This dtl menus) {
        releasing = menus;
    }

    @Hook(target = dtl.class, method = "beI(LeqR;)LepY;", at = At.REPLACE_CALL,
          callOwner = dou.class, call = "beI(DD)Ldtj;", occurrence = 1, id = "menu-under-release")
    public static dtj menuUnderRelease(dou pointer, double x, double y) {
        dtl menus = releasing;
        releasing = null;
        if (!Picker.dragging()) return pointer.beI(x, y);
        if (menus != null) menus.iMb = false; // "moved far": would close the menus
        return null; // no menu here: the release goes to the drag
    }

    static void log(String what, Throwable t) { MOD.log(what, t); }
}
