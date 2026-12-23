package io.github.badwor7h.popupbrowser;

import bml.preferences.PreferenceProvider;
import bml.preferences.Preferences;

/** The mod's settings in Bitwig's Settings, on the Mods page. */
public final class PopupBrowserSettings implements PreferenceProvider {
    @Override
    public void declare(Preferences preferences) {
        var page = preferences.page("mods", "Mods");
        var section = preferences.section(page, "popup_browser", PopupBrowser.NAME + " Enhancements");
        preferences.dropdown("layout", "Layout", PopupBrowser.LAYOUTS)
                   .in(section)
                   .value(PopupBrowser::layout, PopupBrowser::saveLayout);
        preferences.checkbox("sources_on_top", "Sources at the Top")
                   .in(section)
                   .value(PopupBrowser::sourcesOnTop, PopupBrowser::saveSourcesOnTop);
        preferences.checkbox("customize_fonts", "Customize Fonts (Right-Click Menu)")
                   .in(section)
                   .value(PopupBrowser::customFonts, PopupBrowser::saveCustomFonts);
        preferences.checkbox("remember_position", "Remember Position (Double-Click Empty Space to Center)")
                   .in(section)
                   .value(PopupBrowser::rememberPosition, PopupBrowser::saveRememberPosition);
    }
}
