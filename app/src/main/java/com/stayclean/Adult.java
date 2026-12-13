package com.stayclean;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Decides whether an address-bar string is an adult website. Hosts only (paths and search queries are ignored).
 * Deliberately token-based so ordinary words that merely contain a letter run (essex, analysis, ...) never match.
 */
public final class Adult {
    private Adult() {}

    /** Any label of the host that is exactly one of these. */
    private static final Set<String> LABELS = new HashSet<>(Arrays.asList(
            "xxx", "sex", "sexy", "nsfw", "milf", "camgirl", "camgirls", "beeg", "txxx", "hclips", "daftsex", "xtube",
            "erome", "fapello", "thothub", "cam4", "camsoda", "myfreecams", "flirt4free", "literotica", "hotmovies",
            "tubegalore", "fansly", "onlyfans", "nhentai", "e-hentai", "rule34", "gelbooru", "motherless", "eporner",
            "tnaflix", "tube8", "redtube", "youporn", "xnxx", "xvideos", "xhamster", "spankbang", "chaturbate",
            "stripchat", "bongacams", "livejasmin", "brazzers", "bangbros", "sunporno", "hqporn"));

    /** Any label that STARTS with one of these (regional / numbered mirrors: xhamster2, xvideos-india, ...). */
    private static final String[] LABEL_PREFIXES = {
            "porn", "xvideos", "xnxx", "xhamster", "hentai", "redtube", "youporn", "spankbang", "chaturbate",
            "stripchat", "bongacams", "livejasmin", "brazzers", "bangbros", "onlyfans", "nhentai", "eporner", "tnaflix"};

    /** Whole-label substrings that are unmistakable on their own. */
    private static final String[] LABEL_CONTAINS = {"porn", "hentai", "xvideos", "xnxx", "xhamster"};

    private static final Set<String> TLDS = new HashSet<>(Arrays.asList("xxx", "porn", "adult", "sex", "sexy"));

    /** True if the text looks like a URL/host that belongs to an adult site. Search queries (with spaces) are never blocked. */
    public static boolean isAdult(CharSequence text) {
        String host = hostOf(text);
        if (host == null) return false;
        String[] labels = host.split("\\.");
        if (labels.length < 2) return false;
        if (TLDS.contains(labels[labels.length - 1])) return true;
        if (AdultList.contains(host)) return true;
        for (String label : labels) {
            if (label.isEmpty()) continue;
            if (LABELS.contains(label)) return true;
            for (String p : LABEL_PREFIXES) if (label.startsWith(p)) return true;
            for (String c : LABEL_CONTAINS) if (label.contains(c)) return true;
            for (String tok : label.split("-")) {
                if (LABELS.contains(tok) && tok.length() >= 3 && !tok.equals("cam4")) return true;
            }
        }
        return false;
    }

    // ---------- searches: the other door. Unmistakable words only, matched whole. ----------
    private static final java.util.regex.Pattern SEARCH_WORDS = java.util.regex.Pattern.compile(
            "(^|[^a-z0-9])(porn|porno|pornhub|xxx|xvideos|xnxx|xhamster|redtube|youporn|spankbang|brazzers|onlyfans"
            + "|hentai|rule34|chaturbate|stripchat|nudes|nude (girls?|women|woman|men|pics?|photos?|videos?)"
            + "|naked (girls?|women|woman|men|pics?|photos?|videos?)|sex ?(videos?|tape|cam|chat|clips?|movies?)"
            + "|blow ?job|hand ?job|cum ?shot|creampie|milf|deep ?throat|gang ?bang|step ?(mom|sis|sister) (porn|sex)"
            + "|erotic (videos?|stories|story)|desi (mms|sex)|leaked (mms|nudes))($|[^a-z0-9])");
    private static final java.util.regex.Pattern SEEKING_HELP =
            java.util.regex.Pattern.compile("(addiction|recovery|how to (quit|stop|block)|nofap|blocker)");

    /** A search for adult material, whether typed into the address bar or sitting in a results-page URL. */
    public static boolean isAdultSearch(CharSequence text) {
        if (text == null) return false;
        String s = text.toString().trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty() || s.length() > 600) return false;
        String query = null;
        boolean spaced = false;
        for (int i = 0; i < s.length(); i++) if (Character.isWhitespace(s.charAt(i))) spaced = true;
        if (spaced) query = s;
        else {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("[?&](q|p|query|search_query|text|wd)=([^&#]*)").matcher(s);
            if (m.find()) {
                try { query = java.net.URLDecoder.decode(m.group(2), "UTF-8"); }
                catch (Exception e) { query = m.group(2).replace('+', ' '); }
            }
        }
        if (query == null || SEEKING_HELP.matcher(query).find()) return false;
        return SEARCH_WORDS.matcher(query).find();
    }

    // ---------- page text: catches a site no list has heard of ----------
    private static final String[] AGE_GATE = {"18 years of age", "are you 18", "are you over 18", "i am 18", "i'm 18",
            "18 or older", "at least 18", "over the age of 18", "adults only", "adult content warning"};
    private static final java.util.regex.Pattern ADULT_WORD = java.util.regex.Pattern.compile(
            "(^|[^a-z])(porn|porno|xxx|sexually explicit|explicit (sexual )?(content|material)|nudity|hardcore sex)($|[^a-z])");
    private static final java.util.regex.Pattern ADDRESSED = java.util.regex.Pattern.compile(
            "(^|[^a-z])(you|your|i am|i'm|i\u2019m|enter|confirm|verify|adults only|warning)($|[^a-z])");
    private static final String[] TUBE_PHRASES = {"free porn", "porn videos", "xxx videos", "sex videos", "porn tube",
            "hd porn", "free sex videos", "porn movies", "xxx movies", "hot porn", "porn categories", "live sex cams"};

    /** Collects what a page shows; adult() is true for an age gate with adult wording, or tube-site vocabulary. */
    public static final class Page {
        private boolean gate, word;
        private final Set<String> tube = new HashSet<>();

        public void add(CharSequence t) {
            if (t == null || t.length() == 0 || t.length() > 2000) return;
            String s = t.toString().toLowerCase(Locale.ROOT);
            // A gate speaks to the visitor ("you must", "enter", "are you"). A headline that only mentions an age does not.
            if (s.length() <= 200 && ADDRESSED.matcher(s).find())
                for (String g : AGE_GATE) if (s.contains(g)) { gate = true; break; }
            if (ADULT_WORD.matcher(s).find()) word = true;
            // Short texts are menus, titles and buttons. A long paragraph is an article, which may discuss anything.
            if (s.length() <= 80) for (String p : TUBE_PHRASES) if (s.contains(p)) tube.add(p);
        }

        public boolean adult() { return (gate && word) || tube.size() >= 3; }
    }

    static String hostOf(CharSequence text) {
        if (text == null) return null;
        String s = text.toString().trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty() || s.length() > 300) return null;
        for (int i = 0; i < s.length(); i++) if (Character.isWhitespace(s.charAt(i))) return null;   // a search query
        int scheme = s.indexOf("://");
        if (scheme >= 0) s = s.substring(scheme + 3);
        int cut = s.length();
        for (char c : new char[]{'/', '?', '#', ':'}) {
            int i = s.indexOf(c);
            if (i >= 0 && i < cut) cut = i;
        }
        s = s.substring(0, cut);
        int at = s.lastIndexOf('@');
        if (at >= 0) s = s.substring(at + 1);
        if (s.startsWith(".")) s = s.substring(1);
        return s.contains(".") ? s : null;
    }
}
