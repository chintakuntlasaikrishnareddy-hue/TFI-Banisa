package app.tfibanisa;

import android.app.*;
import android.content.*;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;

/** A single local app lock shared by the household profiles. */
public class Access extends Activity {
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private SharedPreferences vault;
    private boolean setup;
    private EditText email,password,repeat;
    private Button submit;
    private TextView status;
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    TextView text(String s,int size,int color){
        TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);
        v.setPadding(0,dp(9),0,dp(9));return v;
    }
    EditText field(String label,int type){
        EditText e=new EditText(this);e.setHint(label);e.setTextColor(Cinema.PAPER);e.setHintTextColor(Cinema.MUTED);
        e.setInputType(InputType.TYPE_CLASS_TEXT|type);e.setSingleLine();e.setSaveEnabled(false);e.setMinHeight(dp(54));return e;
    }
    protected void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        vault=getSharedPreferences("local_access",0);setup=!vault.contains("hash");
        ScrollView page=new ScrollView(this);page.setFillViewport(true);page.setBackgroundColor(Cinema.DARK);
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_VERTICAL);
        int edge=Math.max(dp(26),(getResources().getDisplayMetrics().widthPixels-dp(420))/2);
        body.setPadding(edge,dp(60),edge,dp(50));
        ImageView logo=new ImageView(this);logo.setImageResource(getResources().getIdentifier("monogram","drawable",getPackageName()));
        body.addView(logo,dp(90),dp(48));
        TextView title=text(setup?"Set up your app lock":"Welcome back",29,Cinema.PAPER);
        title.setTypeface(Typeface.DEFAULT_BOLD);body.addView(title);
        body.addView(text(setup?"Local sign-in on this device. Your email is a login ID only. Use a new password, never your email password. No email verification or recovery.":"Enter your local TFI Banisa email ID and app password.",15,Cinema.MUTED));
        email=field("Email address",InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);body.addView(email);
        password=field(setup?"New app password · 12+ characters":"App password",InputType.TYPE_TEXT_VARIATION_PASSWORD);
        body.addView(password);
        if(setup){repeat=field("Confirm app password",InputType.TYPE_TEXT_VARIATION_PASSWORD);body.addView(repeat);}
        status=text("",14,Cinema.GOLD);body.addView(status);
        submit=new Button(this);submit.setText(setup?"Create local login":"Sign in");submit.setTextColor(Cinema.DARK);
        submit.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Cinema.GOLD));
        submit.setOnClickListener(v->check());body.addView(submit,-1,dp(58));
        body.addView(text("One login protects all three viewing profiles. Clearing app data deletes your local library and resets this lock.",12,Cinema.MUTED));
        page.addView(body);setContentView(page);
    }
    void check(){
        String id=email.getText().toString().trim();
        if(id.length()>254||!android.util.Patterns.EMAIL_ADDRESS.matcher(id).matches()){status.setText("Check your email address.");return;}
        if(password.length()<12||password.length()>256){status.setText("Use 12–256 characters.");return;}
        if(setup&&!android.text.TextUtils.equals(password.getText(),repeat.getText())){status.setText("Passwords differ.");return;}
        if(System.currentTimeMillis()<vault.getLong("retry",0)){status.setText("Please wait 30 seconds before retrying.");return;}
        char[] secret=new char[password.length()];password.getText().getChars(0,secret.length,secret,0);
        password.setText("");if(setup)repeat.setText("");
        submit.setEnabled(false);status.setText("Checking…");
        executor.submit(()->{
            try{
                byte[] salt=new byte[24];
                if(setup)new SecureRandom().nextBytes(salt);else salt=Base64.getDecoder().decode(vault.getString("salt",""));
                byte[] proof=Credentials.derive(id,secret,salt);
                boolean ok;
                synchronized(Access.class){
                    if(setup)ok=!vault.contains("hash")&&vault.edit().putString("salt",Base64.getEncoder().encodeToString(salt))
                        .putString("hash",Base64.getEncoder().encodeToString(proof)).commit();
                    else ok=MessageDigest.isEqual(proof,Base64.getDecoder().decode(vault.getString("hash","")));
                    int fails=ok?0:vault.getInt("fails",0)+1;
                    vault.edit().putInt("fails",fails).putLong("retry",fails>=5?System.currentTimeMillis()+30000:0).apply();
                }
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    if(ok){Session.active();startActivity(new Intent(this,Cinema.class));finish();}
                    else{status.setText("Login failed. Check your email and app password.");submit.setEnabled(true);}
                });
            }catch(Exception e){runOnUiThread(()->{status.setText("Could not open local login. Try again.");submit.setEnabled(true);});}
        });
    }
    protected void onDestroy(){executor.shutdownNow();super.onDestroy();}
}
