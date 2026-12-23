package app.tfibanisa;

import android.app.Activity;
import android.content.Intent;
import android.os.SystemClock;

/** Process-only authorization. Timeout is measured from the last hidden activity. */
final class Session {
    private static boolean signedIn;
    private static long hidden;
    static void active(){signedIn=true;hidden=0;}
    private static int visible;
    static void entered(){visible++;}
    static void left(){
        if(visible>0)visible--;
        if(visible==0&&signedIn)hidden=SystemClock.elapsedRealtime();
    }
    static boolean valid(){return signedIn&&(hidden==0||SystemClock.elapsedRealtime()-hidden<120000);}
    static void lock(Activity owner){
        signedIn=false;Cloud.token="";Cloud.id="";
        owner.startActivity(new Intent(owner,Access.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
        owner.finish();
    }
}
