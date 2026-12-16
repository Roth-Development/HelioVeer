package it.helioveer.app;

import java.util.Locale;

/** Pure Android Auto settings text matcher for English, Italian, and German labels. */
final class PhoneTextMatcher {
    private PhoneTextMatcher(){}

    static String mode(CharSequence text){
        String s=text==null?"":text.toString().trim().toLowerCase(Locale.ROOT);
        if(s.equals("day")||s.equals("giorno")||s.equals("tag"))return "day";
        if(s.equals("night")||s.equals("notte")||s.equals("nacht"))return "night";
        if(s.equals("automatic")||s.equals("automatico")||s.equals("automatica")||s.equals("automatisch"))return "car";
        return null;
    }

    static boolean title(CharSequence text){
        String s=text==null?"":text.toString().toLowerCase(Locale.ROOT);
        boolean dayNight=s.contains("day/night")||s.contains("day / night")
                ||s.contains("giorno/notte")||s.contains("giorno / notte")
                ||s.contains("tag/nacht")||s.contains("tag / nacht")||s.contains("tag-/nachtmodus");
        boolean map=s.contains("map")||s.contains("google")||s.contains("karten");
        return dayNight && map;
    }
}
