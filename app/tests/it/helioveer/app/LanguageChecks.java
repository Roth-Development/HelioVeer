package it.helioveer.app;

import java.util.Locale;

public final class LanguageChecks {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    public static void main(String[] args){
        check(LanguageSettings.choice(null).equals("en"),"New default is explicit English");
        check(LanguageSettings.choice("system").equals("en"),"Automatic language is no longer a choice");
        check(LanguageSettings.initial(null,"",false,"it").equals("en"),"New installations are independent from phone language");
        check(LanguageSettings.initial("system","",true,"fr","it","en").equals("it"),"Upgrade freezes the old automatic Italian choice");
        check(LanguageSettings.initial(null,"",true,"it").equals("it"),"Implicit automatic choice on an old installation is preserved once");
        check(LanguageSettings.initial("system","",true,"fr").equals("en"),"Old French-only phone preserves English");
        check(LanguageSettings.initial("it","",true,"fr","en").equals("it"),"Saved Italian survives phone language changes");
        check(LanguageSettings.initial("en","",true,"it").equals("en"),"Saved English survives phone language changes");
        check(LanguageSettings.initial("it","en",true,"it").equals("en"),"Explicit Android per-app language is respected on activity creation");
        check(LanguageSettings.initial("unknown","",true,"it").equals("en"),"Invalid stored choice has a stable fallback");
        check(LanguageSettings.GERMAN.equals("de"),"German language code is de");
        check(LanguageSettings.ALL.length==3&&LanguageSettings.ALL[0].equals("en")&&LanguageSettings.ALL[1].equals("it")&&LanguageSettings.ALL[2].equals("de"),"Supported language order is English, Italian, German");
        check(LanguageSettings.supported("en")&&LanguageSettings.supported("it")&&LanguageSettings.supported("de"),"All three app languages are supported");
        check(!LanguageSettings.supported("fr")&&!LanguageSettings.supported(null),"Unsupported languages are rejected");
        check(LanguageSettings.choice("de").equals("de")&&LanguageSettings.choice("it").equals("it")&&LanguageSettings.choice("fr").equals("en"),"Choice retains supported languages and falls back to English");
        check(LanguageSettings.initial(null,"",false,"de").equals("en"),"New installations with German phone language stay independent");
        check(LanguageSettings.initial("system","",true,"fr","de","en").equals("de"),"Upgrade freezes the old automatic German choice");
        check(LanguageSettings.initial("de","",true,"fr","en").equals("de"),"Saved German survives phone language changes");
        check(LanguageSettings.initial("en","de",true,"it").equals("de"),"Explicit Android per-app German language is respected on activity creation");
        check(LanguageSettings.other("it").equals("en")&&LanguageSettings.other("en").equals("it"),"Flag switches between exactly two languages");
        check(LanguageSettings.other(LanguageSettings.other("it")).equals("it"),"Two flag taps restore the initial choice");
        Locale original=Locale.getDefault();
        try{
            for(Locale phone:new Locale[]{Locale.ENGLISH,Locale.ITALIAN,Locale.GERMAN,Locale.JAPANESE}){
                Locale.setDefault(phone);
                CityQuery italian=CityQuery.parse("Parigi, Francia");
                CityQuery english=CityQuery.parse("Paris, France");
                CityQuery german=CityQuery.parse("Paris, Frankreich");
                check(italian.name.equals("Parigi")&&italian.countryCode.equals("FR"),"Italian country works with any phone language");
                check(english.name.equals("Paris")&&english.countryCode.equals("FR"),"English country works with any phone language");
                check(german.name.equals("Paris")&&german.countryCode.equals("FR"),"German country works with any phone language");
                check(CityQuery.parse("Roma, IT").countryCode.equals("IT"),"ISO country qualifier works");
                check(CityQuery.parse("Berlin, Deutschland").countryCode.equals("DE"),"German Deutschland qualifier works");
                check(CityQuery.parse("Wien, Österreich").countryCode.equals("AT"),"German Austria qualifier works");
                check(CityQuery.parse("Londra, Regno Unito").countryCode.equals("GB"),"Italian country names with spaces work");
                check(CityQuery.parse("London, United Kingdom").countryCode.equals("GB"),"English country names with spaces work");
                check(CityQuery.parse("London, Vereinigtes Königreich").countryCode.equals("GB"),"German country names with spaces work");
                CityQuery region=CityQuery.parse("Los Angeles, California");
                check(region.countryCode.isEmpty()&&region.name.equals("Los Angeles, California"),"Unknown country keeps the region qualifier for the provider");
                check(CityQuery.normalize("São PAULO").equals("sao paulo"),"Offline normalization handles accents and case");
                check(CityQuery.parse("Monaco di Baviera").name.equals("Monaco di Baviera"),"Multiword city names remain intact");
            }
        }finally{Locale.setDefault(original);}
        System.out.println("PASS: "+checks+" language and multilingual country-query checks");
    }
}
