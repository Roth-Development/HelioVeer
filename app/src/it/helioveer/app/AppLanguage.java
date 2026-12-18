package it.helioveer.app;

import android.app.LocaleManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.os.LocaleList;
import java.util.Locale;

/** Explicit English/Italian/German selection, with one-time migration of old automatic settings. */
final class AppLanguage {
    static String initialize(Context c){
        SharedPreferences config=c.getSharedPreferences("config",0);
        String saved=config.getString("appLanguage",null),nativeChoice="";
        LocaleList system=Resources.getSystem().getConfiguration().getLocales();
        if(Build.VERSION.SDK_INT>=33){
            LocaleManager manager=c.getSystemService(LocaleManager.class);
            LocaleList locales=manager.getApplicationLocales();
            if(!locales.isEmpty())nativeChoice=locales.get(0).getLanguage();
            system=manager.getSystemLocales();
        }
        String[] languages=new String[system.size()];
        for(int i=0;i<system.size();i++)languages[i]=system.get(i).getLanguage();
        boolean existing=config.contains("schemaVersion")||config.contains("setupComplete")||config.contains("enabled");
        String selected=LanguageSettings.initial(saved,nativeChoice,existing,languages);
        if(!selected.equals(saved))config.edit().putString("appLanguage",selected).apply();
        return selected;
    }
    static String choice(Context c){
        String saved=c.getSharedPreferences("config",0).getString("appLanguage",null);
        return LanguageSettings.supported(saved)?saved:initialize(c);
    }
    static Locale locale(Context c){return Locale.forLanguageTag(choice(c));}
    static Context wrap(Context c){return withLocale(c,locale(c));}
    static Context withLocale(Context c,Locale locale){
        Configuration configuration=new Configuration(c.getResources().getConfiguration());
        configuration.setLocales(new LocaleList(locale));
        return c.createConfigurationContext(configuration);
    }
    static String text(Context c,int id,Object... args){return wrap(c).getString(id,args);}
    static boolean select(Context c,String value){
        String selected=LanguageSettings.choice(value);
        SharedPreferences config=c.getSharedPreferences("config",0);String previous=choice(c);
        if(!config.edit().putString("appLanguage",selected).commit())return false;
        try{
            if(Build.VERSION.SDK_INT>=33)c.getSystemService(LocaleManager.class).setApplicationLocales(LocaleList.forLanguageTags(selected));
        }catch(RuntimeException e){
            config.edit().putString("appLanguage",previous).apply();throw e;
        }
        return true;
    }
}
