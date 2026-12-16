package it.helioveer.app;

import java.util.Locale;

public final class PhoneTextMatcherChecks {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}

    public static void main(String[] args){
        // Positive mode matches: English, Italian, German (exact, mixed case, whitespace, non-String CharSequence).
        String[][] positiveModes={
                {"day","day"},{"Day","day"},{"  DAY \t","day"},
                {"giorno","day"},{"Giorno","day"},{"  GiOrNo\n","day"},
                {"tag","day"},{"Tag","day"},{"  TAG  ","day"},
                {"night","night"},{"Night","night"},{"  NIGHT  ","night"},
                {"notte","night"},{"Notte","night"},{" \tNoTtE ","night"},
                {"nacht","night"},{"Nacht","night"},{"  NACHT\n","night"},
                {"automatic","car"},{"Automatic","car"},{"  AUTOMATIC  ","car"},
                {"automatico","car"},{"Automatico","car"},{"  AuToMaTiCo ","car"},
                {"automatica","car"},{"Automatica","car"},{" \tAUTOMATICA\n","car"},
                {"automatisch","car"},{"Automatisch","car"},{"  AUTOMATISCH  ","car"}
        };
        for(String[] c:positiveModes){
            check(c[1].equals(PhoneTextMatcher.mode(c[0])),"mode("+c[0]+") should equal "+c[1]);
        }
        check("day".equals(PhoneTextMatcher.mode(new StringBuilder(" Tag "))),"CharSequence StringBuilder mode match");

        // Negative mode matches.
        check(PhoneTextMatcher.mode(null)==null,"null mode returns null");
        String[] negativeModes={
                "","   ","\t\n","Tageslicht","tageslicht","Karte","Karten",
                "Tag/Nacht","Tag-/Nachtmodus für Karten","Day/Night mode for maps",
                "daylight","nightly","auto","car","giornata","nottata","automatische"
        };
        for(String s:negativeModes){
            check(PhoneTextMatcher.mode(s)==null,"mode("+s+") should return null");
        }

        // Positive title matches: English, Italian, German (mixed case, whitespace, all qualifiers).
        String[] positiveTitles={
                "Day/Night mode for maps",
                "Day / Night for Maps",
                "  DAY/NIGHT MODE FOR GOOGLE MAPS  ",
                "Day / Night for Google",
                "Giorno/notte per mappe",
                "Giorno / notte per Google Maps",
                "  GIORNO/NOTTE PER GOOGLE  ",
                "Tag/Nacht für Karten",
                "Tag / Nacht für Karten",
                "Tag-/Nachtmodus für Karten",
                "  TAG-/NACHTMODUS FÜR KARTEN \t",
                "Tag/Nacht-Modus für Google Maps",
                "Tag / Nacht für Map"
        };
        for(String s:positiveTitles){
            check(PhoneTextMatcher.title(s),"title("+s+") should match");
        }
        check(PhoneTextMatcher.title(new StringBuilder("  Tag-/Nachtmodus für Karten  ")),"CharSequence StringBuilder title match");

        // Negative title matches.
        check(!PhoneTextMatcher.title(null),"null title returns false");
        String[] negativeTitles={
                "","   ","\t\n",
                "Tageslicht",
                "Tageslicht für Karten",
                "Tag",
                "Tag für Karten",
                "Karte",
                "Karten",
                "Tag/Nacht",
                "Tag / Nacht",
                "Tag-/Nachtmodus",
                "Day/Night",
                "Day / Night",
                "Giorno/notte",
                "Giorno / notte",
                "Google Maps",
                "Kartenmodus",
                "Tag/Nacht für Karte"
        };
        for(String s:negativeTitles){
            check(!PhoneTextMatcher.title(s),"title("+s+") should not match");
        }

        // Locale independence (Locale.ROOT must not break under Turkish dotted/dotless I rules).
        Locale original=Locale.getDefault();
        try{
            Locale.setDefault(Locale.forLanguageTag("tr"));
            check("night".equals(PhoneTextMatcher.mode("NIGHT")),"Turkish locale mode(NIGHT)");
            check("day".equals(PhoneTextMatcher.mode("GIORNO")),"Turkish locale mode(GIORNO)");
            check("car".equals(PhoneTextMatcher.mode("AUTOMATISCH")),"Turkish locale mode(AUTOMATISCH)");
            check(PhoneTextMatcher.title("DAY/NIGHT FOR MAPS"),"Turkish locale title(DAY/NIGHT FOR MAPS)");
            check(PhoneTextMatcher.title("GIORNO/NOTTE PER GOOGLE"),"Turkish locale title(GIORNO/NOTTE PER GOOGLE)");
        }finally{
            Locale.setDefault(original);
        }

        System.out.println("PASS: "+checks+" Android Auto text-matching checks");
    }
}
