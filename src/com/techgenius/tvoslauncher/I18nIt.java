package com.techgenius.tvoslauncher;

import java.util.Map;

/**
 * Texts of the fork's own features (Sources, seasonal themes, Fire TV fixes), read through
 * {@link I18n#s} and {@link I18n#t}: English in the code (or in {@link #EN} for t() keys) and the
 * Italian here. Upstream's texts are in res/values and res/values-it.
 */
final class I18nIt {

    private static Map<String, String> map;

    /** English for the keys read with I18n.t(). */
    private static final Map<String, String> EN = new java.util.HashMap<>();

    static {
        EN.put("dash_sources", "Sources");
        EN.put("sources_all_off", "All off");
        EN.put("sources_one_on", "1 on");
        EN.put("sources_hint", "Press OK to switch the TV to that device");
        EN.put("source_on", "On");
        EN.put("source_off", "Off");
    }

    static String english(String key) {
        return EN.get(key);
    }

    private I18nIt() {
    }

    private static void it(String en, String itVal) {
        map.put(en, itVal);
    }

    static void init(Map<String, String> target) {
        map = target;
        it("OK", "OK");
        it("Send Key Code", "Invia codice tasto");
        it("images", "immagini");
        it("Download", "Download");
        it("Pictures", "Immagini");
        it("Today", "Oggi");
        it("sources_all_off", "Tutte spente");
        it("sources_one_on", "1 accesa");
        it("%d on", "%d accese");
        it("sources_hint", "OK porta la TV su quella sorgente");
        it("%s isn't available on this TV", "%s non c'\u00e8 su questa TV");
        it("No sources yet: press OK to add one", "Nessuna sorgente: premi OK per aggiungerne una");
        it("Edit sources", "Modifica sorgenti");
        it("No input", "Nessun ingresso");
        it("Name only", "Solo il nome");
        it("The devices on the Sources card of Home. OK on a card switches the TV to its input.", "I dispositivi della card Sorgenti nella Home. OK su una card porta la TV sul suo ingresso.");
        it("SOURCE %d", "SORGENTE %d");
        it("Picture", "Immagine");
        it("Move left", "Sposta a sinistra");
        it("Move right", "Sposta a destra");
        it("Remove %s?", "Rimuovere %s?");
        it("SOURCES", "SORGENTI");
        it("Add source", "Aggiungi sorgente");
        it("New source", "Nuova sorgente");
        it("Up to %d sources.", "Al massimo %d sorgenti.");
        it("Restore the default sources", "Ripristina le sorgenti predefinite");
        it("Your own pictures: copy JPG, PNG or WebP files (about 16:9) to %s on the TV, then choose them under Picture.", "Immagini tue: copia file JPG, PNG o WebP (circa 16:9) in %s sulla TV, poi sceglile in Immagine.");
        it("Source name", "Nome della sorgente");
        it("This TV has no inputs", "Questa TV non ha ingressi");
        it("connected", "collegato");
        it("Input of %s", "Ingresso di %s");
        it("Picture of %s", "Immagine di %s");
        it("Movie", "Film");
        it("football_fav_teams", "Squadre preferite");
        it("Series", "Serie");
        it("dash_sources", "Sorgenti");
        it("Input", "Ingresso");
        it("Remove", "Rimuovi");
        it("Up next", "A seguire");
        it("Default", "Predefinito");
        it("min", "min");
        it("clear", "cancella");
        it("SEASONAL THEME", "TEMA STAGIONALE");
        it("Christmas from 1 December to 6 January", "Natale dal 1 dicembre al 6 gennaio");
        it("Christmas", "Natale");
        it("Twinkling lights along the top and falling snow", "Luci che brillano in alto e neve che scende");
        it("No theme", "Nessun tema");
        it("Christmas from 1 to 30 December, New Year from 31 December to 6 January", "Natale dall'1 al 30 dicembre, Capodanno dal 31 dicembre al 6 gennaio");
        it("New Year", "Capodanno");
        it("LIQUID GLASS", "LIQUID GLASS");
        it("Off", "Spenta");
        it("Light", "Leggera");
        it("Normal", "Normale");
        it("Strong", "Forte");
        it("Soft", "Tenue");
        it("Bright", "Intensa");
        it("Clear", "Chiara");
        it("Dark", "Scura");
        it("Refraction at the edges", "Rifrazione sui bordi");
        it("Light on the rim", "Luce sul bordo");
        it("Glass tint", "Tinta del vetro");
        it("Blur", "Sfocatura");
        it("Maximum", "Massima");
        it("Light (720p)", "Leggero (720p)");
        it("Full (1080p)", "Pieno (1080p)");
        it("Animated Reddit wallpapers", "Sfondi animati di Reddit");
        it("ANIMATED WALLPAPERS", "SFONDI ANIMATI");
        it("Plays the short videos of the subreddits behind the clock", "Riproduce i brevi video dei subreddit dietro l'orologio");
        it("Liquid Glass in Settings", "Liquid Glass nelle Impostazioni");
        it("Sidebar, rows and bars of Settings in glass; the depth follows Refraction at the edges", "Barra laterale, righe e barre delle Impostazioni in vetro; la profondità segue la Rifrazione sui bordi");
        it("Low", "Basso");
        it("Medium", "Medio");
        it("High", "Alto");
        it("Background music", "Musica di sottofondo");
        it("Jingle Bells at Christmas, Auld Lang Syne at New Year, a music box otherwise", "Jingle Bells a Natale, Auld Lang Syne a Capodanno, un carillon negli altri giorni");
        it("Gold lights along the top and fireworks", "Luci dorate in alto e fuochi d'artificio");
        it("Home shows the new theme when you go back.", "Torna alla Home per vedere il nuovo tema.");
        it("OPTIONS", "OPZIONI");
        it("cp_bg_mode", "Sfondo del Centro di controllo");
        it("Wi-Fi", "Wi-Fi");
        it("Bluetooth", "Bluetooth");
        it("Send to this TV", "Invia a questa TV");
        it("Profile ", "Profilo ");
        it("Now", "Ora");
        it("source_on", "Accesa");
        it("source_off", "Spenta");
        it("LIVE", "LIVE");
        it("hours", "ore");
        it("Automatic", "Automatico");
        it("Cancel", "Annulla");
        it("Name", "Nome");
        it("No signal", "Nessun segnale");
        it("None", "Nessuna");
        it("Save", "Salva");
        it("Fire TV Home", "Home di Fire TV");
        it("Open the Amazon home; Home brings you back here", "Apre la Home Amazon; il tasto Home riporta qui");
        it("Football competitions", "Campionati di calcio");
        it("Widgets", "Widget");
        it("Dock", "Dock");
        it("Shown in the Football widget", "Mostrati nel widget Calcio");
        it("Shown. Press OK to hide", "Mostrato. Premi OK per nascondere");
        it("Hidden. Press OK to show", "Nascosto. Premi OK per mostrare");
        it("At least one competition must stay on", "Almeno un campionato deve restare attivo");
        it("Hidden competitions disappear from the Football widget, its picker and \u201cAll Leagues & Cups\u201d.", "I campionati nascosti spariscono dal widget Calcio, dal suo selettore e da \u201cAll Leagues & Cups\u201d.");
        it("Filter", "Filtro");
        it("Competition", "Campionato");
        it("Open Fire TV Home", "Apri la Home di Fire TV");
        it("Switching…", "Cambio ingresso\u2026");
        it("This input can't be shown", "Questo ingresso non si pu\u00f2 mostrare");
        map = null;
    }
}
