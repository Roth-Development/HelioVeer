package it.helioveer.app;

import android.app.*;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.*;
import android.view.accessibility.AccessibilityEvent;
import java.time.ZoneId;

final class Coordinator {
    static final String CONNECTION_ACTION="androidx.car.app.connection.CAR_CONNECTION_UPDATED";
    private static Coordinator instance;
    static Coordinator get(Context c) { if(instance==null)instance=new Coordinator(c.getApplicationContext());return instance; }
    final Context context; final Store store; final AutomationState state;
    final Handler handler=new Handler(Looper.getMainLooper());
    final Reminders reminders; final LocationAccess location;
    ThemeAccessibilityService service; PhoneChanger changer;
    SolarSchedule.Plan plan; int connection=-1; long lastConnection;
    String status="Automazione disattivata";
    private final AsyncQueryHandler queries;
    private boolean queryPending, queryAgain, hasConnection;
    boolean foreground;
    private final java.util.List<Runnable> queryCompletions=new java.util.ArrayList<>();
    private final Runnable watchdog=() -> requestConnection();
    private Coordinator(Context c) {
        context=c;store=new Store(c);state=store.load();reminders=new Reminders(c);location=new LocationAccess(this);
        queries=new AsyncQueryHandler(c.getContentResolver()) {
            @Override protected void onQueryComplete(int token,Object cookie,Cursor cursor) {
                int value=-1;
                if(cursor!=null)try { if(cursor.moveToFirst() && cursor.getColumnIndex("CarConnectionState")>=0)value=cursor.getInt(cursor.getColumnIndex("CarConnectionState")); } finally {cursor.close();}
                queryPending=false;updateConnection(value);
                try{evaluate();}finally{completeQueries();}
                handler.removeCallbacks(watchdog);
                handler.postDelayed(watchdog,watchdogDelay(SystemClock.elapsedRealtime()));
                if(queryAgain){queryAgain=false;requestConnection();}
            }
        };
        IntentFilter filter=new IntentFilter(CONNECTION_ACTION);
        filter.addAction(Intent.ACTION_USER_PRESENT);filter.addAction(Intent.ACTION_SCREEN_ON);filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_TIME_CHANGED);filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        filter.addAction(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED);
        BroadcastReceiver receiver=new BroadcastReceiver(){@Override public void onReceive(Context cc,Intent i){
            if(Intent.ACTION_SCREEN_OFF.equals(i.getAction()))stopAttempt("Telefono bloccato o schermo spento");
            requestConnection();
        }};
        if(Build.VERSION.SDK_INT>=33)c.registerReceiver(receiver,filter,Context.RECEIVER_EXPORTED);else c.registerReceiver(receiver,filter);
        try { c.getContentResolver().registerContentObserver(Uri.parse("content://androidx.car.app.connection"),true,new ContentObserver(handler){@Override public void onChange(boolean self){requestConnection();}}); }
        catch(Exception e){store.log("CONNECTION_OBSERVER",e.getClass().getSimpleName());}
    }
    void requestConnection() {
        if(queryPending){queryAgain=true;return;}
        queryPending=true;
        try { queries.startQuery(1,null,Uri.parse("content://androidx.car.app.connection"),new String[]{"CarConnectionState"},null,null,null); }
        catch(Exception e){queryPending=false;updateConnection(-1);try{evaluate();}finally{completeQueries();}handler.removeCallbacks(watchdog);handler.postDelayed(watchdog,watchdogDelay(SystemClock.elapsedRealtime()));}
    }
    private void updateConnection(int value) {
        int previous=connection;
        connection=value;
        lastConnection=SystemClock.elapsedRealtime();
        if(!hasConnection || previous!=value){
            String from=hasConnection?Integer.toString(previous):"none";
            hasConnection=true;
            store.log("CONNECTION_STATE","from="+from+"; to="+value);
        }
    }
    private long watchdogDelay(long now) {
        if(changer!=null)return 1000;
        if(connection<0 && state.connected && state.unavailableSince>=0 && now-state.unavailableSince<AutomationState.UNAVAILABLE_THRESHOLD_MS)return 1000;
        return 15000;
    }
    void requestConnection(Runnable completion){queryCompletions.add(completion);requestConnection();}
    private void completeQueries(){
        java.util.List<Runnable> ready=new java.util.ArrayList<>(queryCompletions);queryCompletions.clear();
        for(Runnable done:ready)done.run();
    }
    boolean unlocked() {
        KeyguardManager key=context.getSystemService(KeyguardManager.class);
        return context.getSystemService(PowerManager.class).isInteractive() && !key.isDeviceLocked() && !key.isKeyguardLocked();
    }
    void attach(ThemeAccessibilityService s){service=s;store.log("SERVICE_CONNECTED","Accessibilità attiva");requestConnection();}
    void detach(ThemeAccessibilityService s){if(service==s){stopAttempt("Servizio scollegato");service=null;status="Attiva il servizio di accessibilità";}}
    void event(AccessibilityEvent e){if(changer!=null)changer.event(e);}
    void changed(){requestConnection();}
    void dismiss(long generation){state.dismiss(generation);store.save(state);store.log("REMINDER_DISMISSED","event="+generation);}
    void stopAttempt(String why){if(changer!=null)changer.fail(why);}
    private void evaluate() {
        if(!store.enabled()) {
            if(changer!=null)changer.cancel();
            if(connection>=0 && connection!=2){state.connected=false;state.unavailableSince=-1;}
            reminders.cancel();status="Automazione disattivata";if(!foreground)location.stop();schedule(0);store.save(state);return;
        }
        if(!store.located()){plan=null;status="Scegli una città o consenti la posizione";reminders.cancel();location.refresh(false);schedule(0);return;}
        try { plan=SolarSchedule.plan(System.currentTimeMillis(),store.zone(),store.lat(),store.lon(),store.config.getInt("riseOffset",0),store.config.getInt("setOffset",0)); }
        catch(Exception e){status="Controlla posizione e orari";store.log("SCHEDULE_ERROR",e.toString());return;}
        long now=SystemClock.elapsedRealtime();
        boolean newEvent=state.reconcile(connection,plan.slot,plan.target,now);
        if(newEvent){
            if(changer!=null)changer.cancel();
            reminders.cancel();store.log("NEW_EVENT","event="+state.generation+"; target="+state.target+"; slot="+state.slot);
        }
        store.save(state);
        if(connection!=2){
            if(changer!=null)changer.cancel();
            if(connection>=0){reminders.cancel();if(!foreground)location.stop();}
            status=connection<0?"Connessione Android Auto non verificabile":"In attesa di Android Auto";
            schedule(plan.next);return;
        }
        location.refresh(false);
        if(changer!=null){status="Cambio in corso…";schedule(plan.next);return;}
        if(service!=null && state.canStart(true,unlocked(),now)){
            state.start();store.save(state);
            changer=new PhoneChanger(this,service,state.generation,state.target);
            status="Cambio in corso…";changer.start();
            handler.removeCallbacks(watchdog);handler.postDelayed(watchdog,1000);
        }else{
            status=!state.pending?"Modalità "+label(state.target)+" applicata":service==null?"Attiva il servizio di accessibilità":now<state.retryAt?"Nuovo tentativo tra "+((state.retryAt-now+999)/1000)+" secondi":!unlocked()?"Cambio in attesa dello sblocco":"Cambio in attesa";
            // No supported heads-up category for this utility; remove phone-only reminders as agreed.
            reminders.cancel();
        }
        long next=plan.next;
        if(state.pending && state.retryAt>now)next=Math.min(next,System.currentTimeMillis()+state.retryAt-now);
        schedule(next);
    }
    boolean gate(long event){return store.enabled() && service!=null && connection==2 && state.connected
            && SystemClock.elapsedRealtime()-lastConnection<3500 && state.generation==event && unlocked();}
    void temporary(){state.temporary=true;store.save(state);}
    void finished(PhoneChanger source,boolean success,String why,long duration){
        if(changer!=source)return;
        changer=null;
        if(success){state.completed(source.generation);reminders.cancel();status="Modalità "+label(state.target)+" applicata";}
        else if(state.generation==source.generation && state.connected){state.interrupted(SystemClock.elapsedRealtime());status="Cambio interrotto: nuovo tentativo tra 30 secondi";}
        store.save(state);store.log(success?"APPLIED":"RETRY_30S","event="+source.generation+"; elapsedMs="+duration+"; "+why);
        evaluate();
    }
    void cancelled(PhoneChanger source){if(changer==source){changer=null;state.inFlight=false;store.save(state);}}
    private void schedule(long wallTime){
        AlarmManager alarms=context.getSystemService(AlarmManager.class);
        PendingIntent alarm=PendingIntent.getBroadcast(context,1,new Intent(context,EventReceiver.class).setAction("it.helioveer.app.WAKE"),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        alarms.cancel(alarm);handler.removeCallbacks(localAlarm);
        if(wallTime<=0)return;
        wallTime=Math.max(wallTime,System.currentTimeMillis()+100);
        try{
            if(Build.VERSION.SDK_INT<31||alarms.canScheduleExactAlarms())alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,wallTime,alarm);
            else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,wallTime,alarm);
        }catch(SecurityException revoked){alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,wallTime,alarm);}
        // The bound accessibility service also gets an accurate local timer while awake.
        handler.postDelayed(localAlarm,Math.max(100,wallTime-System.currentTimeMillis()));
    }
    private final Runnable localAlarm=() -> requestConnection();
    static String label(String target){return target.equals("day")?"Giorno":"Notte";}
}
