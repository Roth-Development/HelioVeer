package it.helioveer.app;

/** Supported choices, independent of Android and of the phone's UI language. */
final class LanguageSettings {
    static final String ITALIAN="it", ENGLISH="en", GERMAN="de";
    static final String[] ALL={ENGLISH,ITALIAN,GERMAN};
    static boolean supported(String value){return ITALIAN.equals(value)||ENGLISH.equals(value)||GERMAN.equals(value);}
    static String choice(String value){return supported(value)?value:ENGLISH;}
    static String other(String value){return ITALIAN.equals(value)?ENGLISH:ITALIAN;}
    /** Freeze the previous automatic choice once when upgrading an existing installation. */
    static String initial(String saved,String nativeChoice,boolean existing,String... systemLanguages){
        if(supported(nativeChoice))return nativeChoice;
        if(supported(saved))return saved;
        if(existing&&(saved==null||"system".equals(saved)))
            for(String language:systemLanguages)if(supported(language))return language;
        return ENGLISH;
    }
}
