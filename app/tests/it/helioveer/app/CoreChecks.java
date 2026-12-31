package it.helioveer.app;

import java.time.*;

public final class CoreChecks {
    static int checks;
    static void check(boolean value, String message) { checks++; if (!value) throw new AssertionError(message); }
    static long time(String value) { return Instant.parse(value).toEpochMilli(); }
    static AutomationState state() { AutomationState s = new AutomationState(); s.reconcile(2,"2026-11-23:rise","day"); return s; }
    public static void main(String[] args) {
        AutomationState s = state(); long token = s.generation;
        check(s.pending, "Connection requires an application");
        check(!s.canStart(true, false, 0), "Locked phone defers change");
        check(s.shouldNotify(true), "First event permits notification");
        s.markNotified(); s.dismiss(token);
        s.start(); s.interrupted(1000);
        check(!s.canStart(true,true,30999), "Never retry before 30 seconds");
        check(s.canStart(true,true,31000), "Retry at 30 seconds");
        check(!s.shouldNotify(true), "Retry must not resurrect dismissed notification");
        check(!s.reconcile(2,"2026-11-23:rise","day"), "Repeated provider events are idempotent");
        check(!s.reconcile(-1,"2026-11-23:rise","day"), "Provider errors do not invent reconnects");
        check(s.connected && s.generation == token, "Unknown state preserves session identity");
        s.recoverAfterProcessDeath();
        check(!s.shouldNotify(true) && s.retryAt == 31000, "Process restart preserves cooldown and notification state");
        check(s.reconcile(2,"2026-11-23:set","night"), "Clock boundary creates new event");
        check(s.shouldNotify(true) && s.target.equals("night"), "New time can alert and supersedes stale target");
        s.dismiss(token); check(s.dismissed != s.generation,"Old delete intents cannot dismiss a new event");
        s.completed(token); check(s.pending,"Old completion cannot complete new event");
        s.completed(s.generation); check(!s.pending && !s.shouldNotify(true),"Verified success clears pending alert");
        s.reconcile(0,"2026-11-23:set","night");
        s.reconcile(2,"2026-11-23:set","night");
        check(s.shouldNotify(true) && s.pending,"Reconnect rearms even with same clock target");
        s.start(); s.recoverAfterProcessDeath(); check(s.pending && !s.inFlight,"Interrupted process resumes pending change");
        s.temporary = true; s.reconcile(0,s.slot,s.target); check(s.pending && s.temporary,"Interrupted refresh retains repair journal");
        check(!s.canStart(false,true,999999),"Disabled app never acts");
        check(!s.canStart(true,true,999999),"Disconnected app never acts");
        ZoneId rome = ZoneId.of("Europe/Rome");
        SolarSchedule.Plan winter = SolarSchedule.plan(time("2026-11-23T12:00:00Z"),rome,41.9028,12.4964,0,0);
        check(winter.target.equals("day"),"Rome winter noon is day");
        long rise = winter.sunrise, set = winter.sunset;
        check(Math.abs(rise-time("2026-11-23T06:11:00Z")) < 12*60000,"Rome winter sunrise reference tolerance");
        check(Math.abs(set-time("2026-11-23T15:43:00Z")) < 12*60000,"Rome winter sunset reference tolerance");
        check(SolarSchedule.plan(set-1,rome,41.9028,12.4964,0,0).target.equals("day"),"Before sunset");
        check(SolarSchedule.plan(set,rome,41.9028,12.4964,0,0).target.equals("night"),"At sunset");
        check(SolarSchedule.plan(set-20*60000,rome,41.9028,12.4964,0,-30).target.equals("night"),"Independent sunset advance");
        check(SolarSchedule.plan(rise+20*60000,rome,41.9028,12.4964,30,0).target.equals("night"),"Independent sunrise delay");
        SolarSchedule.Plan late = SolarSchedule.plan(time("2026-11-24T11:00:00Z"),rome,41.9028,12.4964,0,0);
        check(late.target.equals("day") && !late.slot.equals(winter.slot),"Late unlock recalculates latest event");
        SolarSchedule.Plan summer = SolarSchedule.plan(time("2026-06-21T12:00:00Z"),rome,41.9028,12.4964,0,0);
        check(Instant.ofEpochMilli(summer.sunrise).atZone(rome).getHour()==5,"Summer uses local DST");
        for (String day : new String[]{"2026-03-28","2026-03-29","2026-10-24","2026-10-25"}) {
            SolarSchedule.Plan p = SolarSchedule.plan(time(day+"T12:00:00Z"),rome,41.9,12.5,0,0);
            check(p.next > time(day+"T12:00:00Z") && p.target.equals("day"),"DST date transition "+day);
        }
        SolarSchedule.Plan polar = SolarSchedule.plan(time("2026-06-21T12:00:00Z"),ZoneId.of("Arctic/Longyearbyen"),78.2,15.6,0,0);
        check(polar.target.equals("day") && polar.sunrise==null,"Polar day without NaNs");
        check(SolarSchedule.plan(time("2026-12-21T12:00:00Z"),ZoneId.of("Arctic/Longyearbyen"),78.2,15.6,0,0).target.equals("night"),"Polar night");
        for (String tz : new String[]{"Pacific/Kiritimati","Pacific/Pago_Pago"}) {
            SolarSchedule.Plan p = SolarSchedule.plan(time("2026-06-21T12:00:00Z"),ZoneId.of(tz),0,tz.contains("Kiritimati")?-157.4:-170.7,0,0);
            check(p.sunrise!=null && p.sunset!=null && p.next>time("2026-06-21T12:00:00Z"),"Date line "+tz);
        }
        boolean rejected=false; try { SolarSchedule.plan(0,rome,Double.NaN,0,0,0); } catch(IllegalArgumentException e) { rejected=true; }
        check(rejected,"Reject invalid coordinates");
        rejected=false;try{SolarSchedule.plan(0,rome,40,12,Integer.MIN_VALUE,0);}catch(IllegalArgumentException e){rejected=true;}
        check(rejected,"Reject integer overflow in offsets");
        s=state();s.start();s.completed(s.generation-1);check(s.inFlight,"Stale completion must not clear an active operation");
        String[][] transitions={{"night","night","day"},{"day","day","night"},
                {"day","night","night"},{"night","day","day"},{"car","day","night"},{"car","night","day"}};
        for(String[] t:transitions)check(ThemeTransition.firstSelection(t[0],t[1]).equals(t[2]),
                "Real preference transition for current="+t[0]+", target="+t[1]);
        check(ScheduleSettings.sliderOffset(173)==120,"Migration caps legacy offset at 120");
        check(ScheduleSettings.sliderOffset(-173)==-120,"Migration caps negative legacy offset");
        check(ScheduleSettings.sliderOffset(17)==15&&ScheduleSettings.sliderOffset(-17)==-15,"Migration rounds symmetrically to five minutes");
        check(ScheduleSettings.sliderOffset(Integer.MIN_VALUE)==-120,"Slider migration cannot overflow");
        check(ScheduleSettings.valid(0)&&ScheduleSettings.valid(-120)&&!ScheduleSettings.valid(123)&&!ScheduleSettings.valid(17),"Only allowed slider values accepted");
        s=state();s.completed(s.generation);String slot=s.slot;
        check(s.reconcile(2,slot,"night")&&s.pending,"New desired theme in same solar slot triggers application");
        check(AppearanceSettings.resolve(null,false,false).equals("system"),"New installs follow the phone appearance");
        check(AppearanceSettings.resolve(null,true,true).equals("dark"),"Existing explicit dark appearance is preserved");
        check(AppearanceSettings.resolve(null,true,false).equals("light"),"Existing explicit light appearance is preserved");
        check(AppearanceSettings.resolve("system",true,true).equals("system"),"System selection supersedes the legacy dark setting");
        check(AppearanceSettings.dark("system",true)&&!AppearanceSettings.dark("system",false),"Automatic appearance tracks both phone modes");
        check(AppearanceSettings.dark("dark",false)&&!AppearanceSettings.dark("light",true),"Manual appearance overrides phone mode");
        check(AppearanceSettings.resolve("unknown",false,true).equals("system"),"Invalid stored mode falls back to system");
        // Regression captured on the Pixel: RecyclerView scroll queued 94ms before reveal,
        // delivered 10ms after it, with 441521ms of accumulated deep sleep.
        long revealUptime=1000000,attemptUptime=999640,queuedScroll=999906,deepSleep=441521;
        check(!PhoneEventTiming.inActionWindow(revealUptime-94,revealUptime),"An older layout callback is not attributed to the latest click");
        check(PhoneEventTiming.inActionWindow(revealUptime-7,revealUptime),"The captured retiring-dialog event falls within the pending action window");
        check(PhoneEventTiming.inActionWindow(revealUptime+10,revealUptime),"Own click remains correlated after deep sleep when both clocks use uptime");
        check(!PhoneEventTiming.inActionWindow(revealUptime+10,revealUptime+deepSleep),"Mixed elapsed/uptime clocks would misclassify the captured device state");
        check(!PhoneEventTiming.inActionWindow(revealUptime+950,revealUptime),"Late unrelated input does not match an old action");
        check(PhoneEventTiming.viewportUpdate(revealUptime+108,revealUptime+372,attemptUptime,revealUptime),"Captured scroll from reveal is still owned after a subsequent click");
        check(PhoneEventTiming.viewportUpdate(queuedScroll,revealUptime+10,attemptUptime,revealUptime),"Viewport settling accepts the earlier queued layout callback");
        check(!PhoneEventTiming.viewportUpdate(revealUptime+1000,revealUptime+1001,attemptUptime,revealUptime),"Fresh scrolling outside the viewport settling window is not ignored");
        check(!PhoneEventTiming.viewportUpdate(attemptUptime-1,revealUptime+10,attemptUptime,revealUptime),"Old-attempt scroll callbacks cannot become owned viewport updates");
        // Reconnect transitions: 2->0->2, 2->1->2, short 2->-1->2, sustained 2->-1->2, and fast 2->2 boundary.
        AutomationState r = new AutomationState();
        check(r.reconcile(2, "2026-12-17:set", "night", 1000L), "Initial connection starts session");
        r.completed(r.generation);
        long baseGen = r.generation;
        check(!r.reconcile(0, "2026-12-17:set", "night", 2000L), "2->0 disconnects without triggering");
        check(r.reconcile(2, "2026-12-17:set", "night", 2001L) && r.generation == baseGen + 1 && r.pending,
                "2->0->2 immediately starts a new session");
        r.completed(r.generation);
        baseGen = r.generation;
        check(!r.reconcile(1, "2026-12-17:set", "night", 3000L), "2->1 disconnects without triggering");
        check(r.reconcile(2, "2026-12-17:set", "night", 3001L) && r.generation == baseGen + 1 && r.pending,
                "2->1->2 immediately starts a new session");
        r.completed(r.generation);
        baseGen = r.generation;
        check(!r.reconcile(-1, "2026-12-17:set", "night", 10000L), "Short unavailable start does not trigger");
        check(r.connected && r.unavailableSince == 10000L, "Unavailable start records elapsed realtime");
        check(!r.reconcile(2, "2026-12-17:set", "night", 10000L + AutomationState.UNAVAILABLE_THRESHOLD_MS - 1),
                "Short 2->-1->2 below threshold does not start a new session");
        check(r.generation == baseGen && !r.pending && r.unavailableSince == -1,
                "Short 2->-1->2 preserves generation and clears unavailable timer");
        check(!r.reconcile(-1, "2026-12-17:set", "night", 20000L), "First short glitch starts fresh window");
        check(!r.reconcile(2, "2026-12-17:set", "night", 23000L), "Recovery resets unavailable window");
        check(!r.reconcile(-1, "2026-12-17:set", "night", 24000L), "Second short glitch starts new window");
        check(!r.reconcile(2, "2026-12-17:set", "night", 27000L) && r.generation == baseGen && !r.pending,
                "Non-continuous short -1 glitches do not accumulate");
        check(!r.reconcile(-1, "2026-12-17:set", "night", 30000L), "Sustained unavailable start does not trigger immediately");
        check(!r.reconcile(-1, "2026-12-17:set", "night", 32000L) && r.unavailableSince == 30000L,
                "Repeated -1 keeps original unavailableSince timestamp");
        check(r.reconcile(2, "2026-12-17:set", "night", 30000L + AutomationState.UNAVAILABLE_THRESHOLD_MS)
                && r.generation == baseGen + 1 && r.pending && r.unavailableSince == -1,
                "Sustained 2->-1->2 at threshold triggers newSession");
        r.completed(r.generation);
        baseGen = r.generation;
        check(!r.reconcile(-1, "2026-12-17:set", "night", 40000L), "Unavailable before explicit disconnect records timer");
        check(!r.reconcile(0, "2026-12-17:set", "night", 42000L) && r.unavailableSince == -1,
                "Explicit disconnect clears unavailable timer");
        check(r.reconcile(2, "2026-12-17:set", "night", 43000L) && r.generation == baseGen + 1 && r.pending,
                "2->-1->0->2 triggers newSession on reconnect");
        r.completed(r.generation);
        baseGen = r.generation;
        check(!r.reconcile(2, "2026-12-17:set", "night", 50000L) && r.generation == baseGen && !r.pending,
                "Fast 2->2 without intermediate state remains idempotent provider-level boundary");
        // Event-aware reconnects, burst coalescing, locked-screen unlock catch-up/no-op, and active solar transitions.
        check(r.reconcile(2, "2026-12-17:set", "night", 51000L, true)
                && r.generation == baseGen + 1 && r.pending && r.retryAt == 0,
                "Explicit connection signal reconciles fast unobserved 2->2 reconnect");
        long signaledGen = r.generation;
        check(!r.reconcile(2, "2026-12-17:set", "night", 51050L, true)
                && r.generation == signaledGen && r.pending,
                "Back-to-back connection signal burst coalesces while pending");
        r.start();
        check(!r.reconcile(2, "2026-12-17:set", "night", 51100L, true)
                && r.generation == signaledGen && r.inFlight,
                "Back-to-back connection signal burst coalesces while inFlight");
        r.completed(r.generation);
        baseGen = r.generation;
        check(!r.reconcile(-1, "2026-12-17:set", "night", 60000L, false),
                "Short unavailable gap before connection signal does not trigger");
        check(r.reconcile(2, "2026-12-17:set", "night", 61500L, true)
                && r.generation == baseGen + 1 && r.pending && r.unavailableSince == -1,
                "Explicit connection signal reconciles short 2->-1->2 gap under 5000ms");
        r.completed(r.generation);
        // Locked-screen connect defers, unlock applies once, subsequent unlock is a no-op.
        AutomationState u = new AutomationState();
        check(u.reconcile(2, "2026-12-25:rise", "day", 1000L, true) && u.pending,
                "Locked-screen connection signal records pending work");
        check(!u.canStart(true, false, 1000L), "Locked screen defers theme switch");
        long lockGen = u.generation;
        check(!u.reconcile(2, "2026-12-25:rise", "day", 2000L, false)
                && u.generation == lockGen && u.pending && u.canStart(true, true, 2000L),
                "Unlock non-signal check preserves pending work and allows one-time start");
        u.start();
        u.completed(u.generation);
        check(!u.pending && !u.inFlight, "Unlock catch-up completion clears pending state");
        check(!u.reconcile(2, "2026-12-25:rise", "day", 3000L, false)
                && u.generation == lockGen && !u.pending && !u.canStart(true, true, 3000L),
                "Subsequent unlock with pending false is a no-op");
        check(u.reconcile(2, "2026-12-25:set", "night", 4000L, false)
                && u.generation == lockGen + 1 && u.pending && u.target.equals("night")
                && u.canStart(true, true, 4000L),
                "Active-connection solar transition via non-signal check triggers new generation");
        long lostAt=PhoneEventTiming.focusLostSince(false,0,5000);
        check(lostAt==5000,"First missing frame records elapsed realtime when focus was lost");
        check(PhoneEventTiming.focusLostSince(false,lostAt,5200)==5000,"Subsequent missing frames preserve original focus loss timestamp");
        check(PhoneEventTiming.inFocusGraceWindow(5000,lostAt),"First missing frame stays within transient focus grace window");
        check(PhoneEventTiming.inFocusGraceWindow(5644,lostAt),"Measured 644ms dialog focus stall stays within 900ms grace window");
        check(PhoneEventTiming.inFocusGraceWindow(5853,lostAt),"Measured 853ms dialog focus stall stays within 900ms grace window");
        check(PhoneEventTiming.inFocusGraceWindow(5899,lostAt),"Focus loss below 900ms continues polling");
        check(!PhoneEventTiming.inFocusGraceWindow(5900,lostAt),"Focus loss at 900ms boundary expires grace window");
        check(!PhoneEventTiming.inFocusGraceWindow(6000,lostAt),"Focus loss above 900ms expires grace window");
        check(!PhoneEventTiming.inFocusGraceWindow(5000,0),"Unset focus loss timestamp is never within grace window");
        check(!PhoneEventTiming.inFocusGraceWindow(4999,lostAt),"Negative elapsed delta is not within grace window");
        lostAt=PhoneEventTiming.focusLostSince(true,lostAt,5200);
        check(lostAt==0,"Active Android Auto frame resets focus loss timer");
        lostAt=PhoneEventTiming.focusLostSince(false,lostAt,6000);
        check(lostAt==6000&&PhoneEventTiming.inFocusGraceWindow(6899,lostAt)&&!PhoneEventTiming.inFocusGraceWindow(6900,lostAt),"Subsequent focus handoff after recovery gets a fresh 900ms grace window");
        check(!PhoneEventTiming.limitReached(12000,18),"Step limit is not reached at 12000ms and 18 actions");
        check(PhoneEventTiming.limitReached(12001,0),"Step limit triggers above 12000ms");
        check(PhoneEventTiming.limitReached(0,19),"Step limit triggers above 18 actions");
        check(PhoneEventTiming.allowFinalConfirmationRead(true,false),"Final target confirmation read is allowed at step limit");
        check(!PhoneEventTiming.allowFinalConfirmationRead(true,true),"Intermediate selection cannot perform final read at step limit");
        check(!PhoneEventTiming.allowFinalConfirmationRead(false,false)&&!PhoneEventTiming.allowFinalConfirmationRead(false,true),"Final confirmation read is disallowed when not waiting");
        System.out.println("PASS: "+checks+" policy, solar, appearance and event-timing checks");
    }
}
