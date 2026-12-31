package it.helioveer.app;

import android.accessibilityservice.AccessibilityService;
import android.app.ActivityOptions;
import android.content.*;
import android.os.*;
import android.view.accessibility.*;
import java.util.*;

/** Event-driven, bounded UI operation. Every input is gated and restricted to phone display 0. */
final class PhoneChanger {
    static final String AA="com.google.android.projection.gearhead";
    final long generation;
    private final Coordinator co; private final ThemeAccessibilityService service;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final String target;
    private final long started=SystemClock.elapsedRealtime();
    // AccessibilityEvent timestamps exclude deep sleep; durations/retries use elapsed realtime.
    private final long startedEventTime=SystemClock.uptimeMillis();
    private final Set<Integer> phoneWindows=new HashSet<>();
    private long lastAction,lastActionEventTime,lastViewportEventTime,lostAASince; private int actions, scrolls, cleanupBacks,lastViewportWindow=-1;
    private boolean seenAA, finished, waiting, alternative, cleaning, priorAA;
    private String expected=""; private AccessibilityNodeInfo expectedNode;
    private int expectedAction;
    private final Runnable tick=this::step;
    PhoneChanger(Coordinator co,ThemeAccessibilityService service,long generation,String target){
        this.co=co;this.service=service;this.generation=generation;this.target=target;
    }
    void start(){
        if(!co.gate(generation)){fail("Telefono non disponibile");return;}
        String startMode;
        try(Snapshot s=snapshot()){priorAA=s.activeAA;startMode=s.dialog?s.selected:s.summary;}
        try{
            Intent i=new Intent().setComponent(new ComponentName(AA,AA+".companion.settings.DefaultSettingsActivity"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION);
            service.startActivity(i,ActivityOptions.makeBasic().setLaunchDisplayId(0).toBundle());
            co.store.log("APPLY_START","event="+generation+"; target="+target+"; requireTransition=true; from="+(startMode==null?"unknown":startMode));
            handler.post(tick);
        }catch(Exception e){fail("Apertura impostazioni: "+e.getClass().getSimpleName());}
    }
    void event(AccessibilityEvent e){
        if(finished || e.getEventTime()<startedEventTime)return;
        int kind=e.getEventType();
        if(phoneWindows.contains(e.getWindowId())){
            if(kind==AccessibilityEvent.TYPE_TOUCH_INTERACTION_START){if(cleaning)done(true,"Tema verificato; pulizia interrotta dall'utente");else fail("Interazione dell'utente");return;}
            // Revealing an AA row generates delayed scroll callbacks, sometimes after the next
            // click or from another scroll container. Keep the viewport request independently
            // of the most recent click; fresh touch/click events still interrupt normally.
            if(kind==AccessibilityEvent.TYPE_VIEW_SCROLLED && e.getWindowId()==lastViewportWindow
                    && PhoneEventTiming.viewportUpdate(e.getEventTime(),SystemClock.uptimeMillis(),startedEventTime,lastViewportEventTime)){
                co.store.log("EXPECTED_VIEWPORT_UPDATE","eventBeforeLatestActionMs="+(lastActionEventTime-e.getEventTime())+"; sinceViewportRequestMs="+(SystemClock.uptimeMillis()-lastViewportEventTime));
                queue(35);return;
            }
            if(kind==AccessibilityEvent.TYPE_VIEW_CLICKED || kind==AccessibilityEvent.TYPE_VIEW_SCROLLED){
                boolean ours=false;String eventDetail="";
                AccessibilityNodeInfo source=e.getSource();
                try{
                    // A dialog can disappear before its final layout event is delivered.
                    // A missing scroll source cannot identify a user action; re-read the UI.
                    if(kind==AccessibilityEvent.TYPE_VIEW_SCROLLED && source==null){
                        co.store.log("RETIRED_SCROLL_SOURCE","window="+e.getWindowId());queue(35);return;
                    }
                    ours=expectedNode!=null && source!=null && source.equals(expectedNode)
                            && PhoneEventTiming.inActionWindow(e.getEventTime(),lastActionEventTime)
                            && expectedAction==(kind==AccessibilityEvent.TYPE_VIEW_CLICKED?AccessibilityNodeInfo.ACTION_CLICK:AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
                    if(kind==AccessibilityEvent.TYPE_VIEW_CLICKED && source==null && expectedNode!=null
                            && e.getWindowId()==expectedNode.getWindowId() && e.getAction()==AccessibilityNodeInfo.ACTION_CLICK
                            && expectedAction==AccessibilityNodeInfo.ACTION_CLICK
                            && PhoneEventTiming.inActionWindow(e.getEventTime(),lastActionEventTime))ours=true;
                    if(kind==AccessibilityEvent.TYPE_VIEW_SCROLLED && expectedNode!=null
                            && e.getWindowId()==expectedNode.getWindowId() && PhoneEventTiming.inActionWindow(e.getEventTime(),lastActionEventTime)
                            && (expectedAction==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                            || expectedAction==AccessibilityNodeInfo.AccessibilityAction.ACTION_SHOW_ON_SCREEN.getId()))ours=true;
                    eventDetail="type="+AccessibilityEvent.eventTypeToString(kind)+"; eventAction="+e.getAction()
                        +"; expectedAction="+expectedAction+"; sinceActionMs="+(SystemClock.elapsedRealtime()-lastAction)
                        +"; eventMinusActionUptimeMs="+(e.getEventTime()-lastActionEventTime)+"; mixedClockDeltaMs="+(e.getEventTime()-lastAction)
                        +"; package="+e.getPackageName()+"; sourceClass="+(source==null?"null":source.getClassName())+"; sourcePresent="+(source!=null)
                        +"; expectedPresent="+(expectedNode!=null)+"; sourceMatches="+(source!=null&&source.equals(expectedNode))
                        +"; sameWindow="+(expectedNode!=null&&e.getWindowId()==expectedNode.getWindowId());
                }finally{if(source!=null)source.recycle();}
                co.store.log(ours?"OWN_UI_EVENT":"UNEXPECTED_UI_EVENT",eventDetail);
                if(!ours){if(cleaning)done(true,"Tema verificato; utente attivo");else fail("Interazione inattesa nelle impostazioni");return;}
            }
        }
        queue(35);
    }
    private void queue(long delay){handler.removeCallbacks(tick);handler.postDelayed(tick,delay);}
    private void step(){
        if(finished)return;
        if(!co.gate(generation)){if(cleaning)done(true,"Tema verificato");else fail("Blocco, scollegamento o nuovo evento");return;}
        long now=SystemClock.elapsedRealtime();
        boolean limit=!cleaning && PhoneEventTiming.limitReached(now-started,actions);
        if(limit && !PhoneEventTiming.allowFinalConfirmationRead(waiting,alternative)){fail("Schermata non completata nel tempo previsto");return;}
        if(now-lastAction<90){queue(90-(now-lastAction));return;}
        try(Snapshot s=snapshot()){
            if(cleaning){
                if(cleanupBacks<=0 || !s.activeAA){done(true,"Selezione riletta");return;}
                cleanupBacks--;lastAction=now;
                if(co.gate(generation) && s.activeAA)service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
                queue(110);return;
            }
            if(limit){
                String observed=s.dialog?s.selected:s.summary;
                if(s.activeAA && expected.equals(observed)){
                    co.store.log("SELECTION_CONFIRMED","mode="+observed+"; intermediate="+alternative);
                    waiting=false;
                    verified(s.dialog);
                }else fail("Schermata non completata nel tempo previsto");
                return;
            }
            if(!s.activeAA){
                if(seenAA){
                    lostAASince=PhoneEventTiming.focusLostSince(false,lostAASince,now);
                    co.store.log("PHONE_WINDOW_UNAVAILABLE","seenAA=true; elapsedMs="+(now-started)+"; lostMs="+(now-lostAASince)+"; "+s.windowState);
                    if(!PhoneEventTiming.inFocusGraceWindow(now,lostAASince)){fail("Le impostazioni non sono più in primo piano");return;}
                }else{
                    co.store.log("PHONE_WINDOW_UNAVAILABLE","seenAA=false; elapsedMs="+(now-started)+"; "+s.windowState);
                    if(now-started>3000){fail("Le impostazioni non sono più in primo piano");return;}
                }
                queue(90);return;
            }
            seenAA=true;lostAASince=PhoneEventTiming.focusLostSince(true,lostAASince,now);
            String observed=s.dialog?s.selected:s.summary;
            if(waiting && expected.equals(observed)){
                co.store.log("SELECTION_CONFIRMED","mode="+observed+"; intermediate="+alternative);
                waiting=false;
                if(!alternative){verified(s.dialog);return;}
                alternative=false;expected=target;
            }
            if(waiting){
                // Selection closes the dialog on current Gearhead. Read the row summary first;
                // reopen only when this version exposes no usable summary.
                if(!s.dialog && s.summary==null && now-lastAction>180)openSelector(s);
                else if(now-lastAction>1800){fail("Selezione non confermata");return;}
            }else if(s.dialog && s.selected!=null){
                if(expected.isEmpty()){
                    expected=ThemeTransition.firstSelection(s.selected,target);
                    alternative=!target.equals(expected);
                }
                AccessibilityNodeInfo choice=s.choices.get(expected);
                if(choice!=null){
                    // Journal BEFORE any write, including an intermediate refresh selection.
                    co.temporary();waiting=true;
                    co.store.log("SELECT_THEME","mode="+expected+"; intermediate="+alternative+"; from="+s.selected);
                    if(!act(choice,AccessibilityNodeInfo.ACTION_CLICK)){fail("Selezione impedita");return;}
                }
            }else openSelector(s);
        }catch(Exception e){if(cleaning)done(true,"Tema verificato");else fail("Controllo schermata: "+e.getClass().getSimpleName());return;}
        if(!finished)queue(100);
    }
    private void verified(boolean dialog){
        co.store.log("TARGET_VERIFIED","event="+generation+"; target="+target+"; elapsedMs="+(SystemClock.elapsedRealtime()-started));
        // No long hold. Close only the UI we opened, and never chase another foreground app.
        cleaning=true;cleanupBacks=(dialog?1:0)+(priorAA?0:1);queue(0);
    }
    private void openSelector(Snapshot s){
        if(s.title!=null && SystemClock.elapsedRealtime()-lastAction>120){
            if(s.title.isVisibleToUser()){
                if(!act(s.title,AccessibilityNodeInfo.ACTION_CLICK))fail("Apertura selettore impedita");
                return;
            }
            if(actions<3 && act(s.title,AccessibilityNodeInfo.AccessibilityAction.ACTION_SHOW_ON_SCREEN.getId()))return;
        }
        if(scrolls<6)for(AccessibilityNodeInfo n:s.nodes)if(n.isScrollable()){
            scrolls++;
            if(act(n,AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))return;
        }
        // Some Gearhead builds report the row as invisible even though ACTION_CLICK works.
        if(s.title!=null && SystemClock.elapsedRealtime()-lastAction>200)act(s.title,AccessibilityNodeInfo.ACTION_CLICK);
    }
    private boolean act(AccessibilityNodeInfo node,int action){
        if(!co.gate(generation) || !phoneWindows.contains(node.getWindowId()))return false;
        AccessibilityNodeInfo n=AccessibilityNodeInfo.obtain(node);
        try{
            for(int i=0;n!=null && i<6;i++){
                if(!AA.contentEquals(n.getPackageName()==null?"":n.getPackageName()))return false;
                if(action!=AccessibilityNodeInfo.ACTION_CLICK || (n.isClickable()&&n.isEnabled())){
                    if(expectedNode!=null)expectedNode.recycle();expectedNode=AccessibilityNodeInfo.obtain(n);
                    expectedAction=action;lastAction=SystemClock.elapsedRealtime();lastActionEventTime=SystemClock.uptimeMillis();actions++;
                    boolean accepted=n.performAction(action);
                    if(accepted && (action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                            || action==AccessibilityNodeInfo.AccessibilityAction.ACTION_SHOW_ON_SCREEN.getId())){
                        lastViewportEventTime=lastActionEventTime;lastViewportWindow=n.getWindowId();
                    }
                    co.store.log("PHONE_ACTION","action="+action+"; accepted="+accepted+"; nodeClass="+n.getClassName()+"; window="+n.getWindowId());
                    return accepted;
                }
                AccessibilityNodeInfo parent=n.getParent();n.recycle();n=parent;
            }return false;
        }finally{if(n!=null)n.recycle();}
    }
    private Snapshot snapshot(){
        Snapshot s=new Snapshot();
        List<AccessibilityWindowInfo> windows;
        if(Build.VERSION.SDK_INT>=30)windows=service.getWindowsOnAllDisplays().get(0);else windows=service.getWindows();
        if(windows==null)return s;
        phoneWindows.clear();
        for(AccessibilityWindowInfo w:windows){
            phoneWindows.add(w.getId());
            if(w.getType()==AccessibilityWindowInfo.TYPE_APPLICATION)s.windowState+="window="+w.getId()+",focused="+w.isFocused()+",active="+w.isActive()+";";
            if(w.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION || !w.isFocused())continue;
            AccessibilityNodeInfo root=w.getRoot();if(root==null)continue;
            if(AA.contentEquals(root.getPackageName()==null?"":root.getPackageName())){s.activeAA=true;collect(root,s.nodes);}
            else root.recycle();
        }
        for(AccessibilityNodeInfo n:s.nodes){
            if(title(n.getText()))s.title=n;
            String mode=mode(n.getText());
            if(mode!=null){s.choices.put(mode,n);if(n.isChecked())s.selected=mode;}
        }
        s.dialog=s.choices.size()==3 && s.selected!=null && s.title!=null;
        if(!s.dialog && s.title!=null){
            AccessibilityNodeInfo row=s.title.getParent();
            try{if(row!=null){Set<String> values=new HashSet<>();rowModes(row,values,0);if(values.size()==1)s.summary=values.iterator().next();}}
            finally{if(row!=null)row.recycle();}
        }
        return s;
    }
    private static void rowModes(AccessibilityNodeInfo n,Set<String> values,int depth){
        if(depth>4)return;String value=mode(n.getText());if(value!=null)values.add(value);
        for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo child=n.getChild(i);if(child!=null)try{rowModes(child,values,depth+1);}finally{child.recycle();}}
    }
    private static void collect(AccessibilityNodeInfo n,List<AccessibilityNodeInfo> out){
        if(out.size()>=500){n.recycle();return;}out.add(n);
        for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo child=n.getChild(i);if(child!=null)collect(child,out);}
    }
    static String mode(CharSequence text){return PhoneTextMatcher.mode(text);}
    static boolean title(CharSequence text){return PhoneTextMatcher.title(text);}
    void fail(String reason){done(false,reason);}
    void cancel(){if(finished)return;release();co.cancelled(this);}
    private void done(boolean success,String why){if(finished)return;release();co.finished(this,success,why,SystemClock.elapsedRealtime()-started);}
    private void release(){finished=true;handler.removeCallbacksAndMessages(null);if(expectedNode!=null){expectedNode.recycle();expectedNode=null;}}
    private static final class Snapshot implements AutoCloseable{
        final List<AccessibilityNodeInfo> nodes=new ArrayList<>();final Map<String,AccessibilityNodeInfo> choices=new HashMap<>();
        AccessibilityNodeInfo title;boolean activeAA,dialog;String selected,summary,windowState="";
        public void close(){for(AccessibilityNodeInfo n:nodes)n.recycle();}
    }
}
