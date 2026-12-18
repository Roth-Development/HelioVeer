package it.helioveer.app;

import java.text.Normalizer;
import java.util.Locale;

/** Country qualifiers accept any app language, regardless of the UI selection. */
final class CityQuery {
    final String name,countryCode;
    private CityQuery(String name,String countryCode){this.name=name;this.countryCode=countryCode;}
    static CityQuery parse(String query){
        String[] parts=query.split(",",2);
        String country=parts.length>1?countryCode(parts[1]):"";
        return new CityQuery(country.isEmpty()?query.trim():parts[0].trim(),country);
    }
    static String normalize(String s){return Normalizer.normalize(s.toLowerCase(Locale.ROOT),Normalizer.Form.NFKD).replaceAll("\\p{M}+","");}
    static String countryCode(String name){
        String requested=normalize(name.trim());
        for(String code:Locale.getISOCountries()){
            Locale country=new Locale("",code);
            if(requested.equals(normalize(code))||requested.equals(normalize(country.getDisplayCountry(Locale.ITALIAN)))||requested.equals(normalize(country.getDisplayCountry(Locale.ENGLISH)))||requested.equals(normalize(country.getDisplayCountry(Locale.GERMAN))))return code;
        }
        return "";
    }
}
