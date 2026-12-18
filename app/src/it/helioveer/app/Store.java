package it.helioveer.app;

import android.content.*;
import android.provider.Settings;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;
import java.time.ZoneId;

final class Store {
    final Context context;
    final SharedPreferences config, journal;
    Store(Context c) { context=c.getApplicationContext(); config=context.getSharedPreferences("config",0); journal=context.getSharedPreferences("automation",0); migrate(); }
    private void migrate() {
        if(config.getInt("schemaVersion",0)>=2)return;
        SharedPreferences.Editor e=config.edit().putInt("schemaVersion",2).remove("carNotification");
        if(config.contains("lat")&&config.contains("lon")&&!config.getBoolean("manualLocation",false)) {
            e.putString("gpsLat",config.getString("lat","0")).putString("gpsLon",config.getString("lon","0"))
                .putLong("gpsTime",config.getLong("locationTime",0)).putString("locationSource","gps");
        }else if(config.getBoolean("manualLocation",false)) {
            e.remove("lat").remove("lon").remove("locationTime").putString("locationSource","");
        }
        e.remove("manualLocation");
        int rise=config.getInt("riseOffset",0),set=config.getInt("setOffset",0);
        if(!ScheduleSettings.valid(rise)||!ScheduleSettings.valid(set))e.putBoolean("offsetReview",true);
        if(!e.commit())throw new IllegalStateException("Migrazione non salvata");
    }
    boolean enabled() { return config.getBoolean("enabled",false); }
    boolean located() { return config.contains("lat") && config.contains("lon"); }
    double lat() { return Double.parseDouble(config.getString("lat","0")); }
    double lon() { return Double.parseDouble(config.getString("lon","0")); }
    ZoneId zone() { try{return "city".equals(config.getString("locationSource",""))?ZoneId.of(config.getString("cityZone","UTC")):ZoneId.systemDefault();}catch(Exception e){return ZoneId.systemDefault();} }
    boolean genericCityName(){
        String name=config.getString("cityName","");
        return !"city".equals(config.getString("locationSource",""))&&(name.isEmpty()||name.equals("Posizione del telefono")||name.equals("Scegli una città"));
    }
    String cityName() { return genericCityName()?AppLanguage.text(context,located()?R.string.phone_location:R.string.choose_city):config.getString("cityName",""); }
    void selectCity(CityRecord city) {
        if(!cityChanges(config.edit(),city).commit())throw new IllegalStateException("Città non salvata");
    }
    SharedPreferences.Editor cityChanges(SharedPreferences.Editor e,CityRecord city) {
        return e.putString("fallbackCity",city.json()).putString("lat",Double.toString(city.lat)).putString("lon",Double.toString(city.lon))
            .putString("cityName",city.name).putString("cityRegion",city.subtitle(context)).putString("cityZone",city.zone).putString("locationSource","city")
            .putLong("locationTime",System.currentTimeMillis());
    }
    AutomationState load() {
        AutomationState s=new AutomationState();
        s.connected=journal.getBoolean("connected",false); s.pending=journal.getBoolean("pending",false);
        s.inFlight=journal.getBoolean("inFlight",false);
        s.temporary=journal.getBoolean("temporary",false); s.generation=journal.getLong("generation",0);
        s.notified=journal.getLong("notified",-1); s.dismissed=journal.getLong("dismissed",-1);
        s.retryAt=journal.getLong("retryAt",0); s.unavailableSince=journal.getLong("unavailableSince",-1);
        s.slot=journal.getString("slot",""); s.target=journal.getString("target","night");
        int boot=Settings.Global.getInt(context.getContentResolver(),Settings.Global.BOOT_COUNT,-1);
        if (boot!=journal.getInt("boot",-2)) { s.connected=false; s.retryAt=0; s.unavailableSince=-1; }
        s.recoverAfterProcessDeath(); return s;
    }
    void save(AutomationState s) {
        boolean ok=journal.edit().putBoolean("connected",s.connected).putBoolean("pending",s.pending)
                .putBoolean("inFlight",s.inFlight).remove("refresh").putBoolean("temporary",s.temporary)
                .putLong("generation",s.generation).putLong("notified",s.notified).putLong("dismissed",s.dismissed)
                .putLong("retryAt",s.retryAt).putLong("unavailableSince",s.unavailableSince).putString("slot",s.slot).putString("target",s.target)
                .putInt("boot",Settings.Global.getInt(context.getContentResolver(),Settings.Global.BOOT_COUNT,-1)).commit();
        if (!ok) throw new IllegalStateException("Impossibile salvare lo stato: automazione fermata");
    }
    void log(String event,String detail) {
        try {
            File file=new File(context.getFilesDir(),"events.jsonl");
            if(file.length()>262144) {
                File old=new File(context.getFilesDir(),"events.previous.jsonl");
                if(old.exists() && !old.delete()) return;
                if(!file.renameTo(old)) return;
            }
            JSONObject j=new JSONObject(); j.put("time",System.currentTimeMillis());j.put("event",event);j.put("detail",detail);
            try(FileOutputStream out=new FileOutputStream(file,true)) { out.write((j+"\n").getBytes(StandardCharsets.UTF_8)); }
        } catch(Exception e) { android.util.Log.e("AATema","Log",e); }
    }
}
