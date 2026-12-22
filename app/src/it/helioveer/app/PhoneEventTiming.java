package it.helioveer.app;

/** Timing windows for PhoneChanger event attribution (uptimeMillis) and focus handoffs (elapsedRealtime). */
public final class PhoneEventTiming {
    public static final long FOCUS_GRACE_MS=900;
    public static final long STEP_TIMEOUT_MS=12000;
    public static final int MAX_ACTIONS=18;
    private PhoneEventTiming(){}
    public static boolean limitReached(long elapsedMs,int actions){
        return elapsedMs>STEP_TIMEOUT_MS || actions>MAX_ACTIONS;
    }
    public static boolean allowFinalConfirmationRead(boolean waiting,boolean alternative){
        return waiting && !alternative;
    }
    public static boolean inActionWindow(long eventUptime,long actionUptime){
        long age=eventUptime-actionUptime;
        return age>=-30 && age<900;
    }
    public static boolean viewportUpdate(long eventUptime,long deliveredUptime,long attemptUptime,long viewportActionUptime){
        return viewportActionUptime>0 && eventUptime>=attemptUptime
            && deliveredUptime>=viewportActionUptime && deliveredUptime-viewportActionUptime<900;
    }
    public static long focusLostSince(boolean activeAA,long lostSinceElapsed,long nowElapsed){
        if(activeAA)return 0;
        return lostSinceElapsed>0?lostSinceElapsed:nowElapsed;
    }
    public static boolean inFocusGraceWindow(long nowElapsed,long lostSinceElapsed){
        return lostSinceElapsed>0 && nowElapsed>=lostSinceElapsed && nowElapsed-lostSinceElapsed<FOCUS_GRACE_MS;
    }
}
