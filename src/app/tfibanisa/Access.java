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
    private boolean setup,changing;
    private TextView rules;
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
        e.setPadding(dp(16),dp(9),dp(16),dp(9));e.setTextSize(16);
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(dp(15));bg.setColor(0xff1b1921);bg.setStroke(dp(1),0xff37333e);e.setBackground(bg);
        e.setOnFocusChangeListener((v,on)->bg.setStroke(dp(on?2:1),on?Cinema.GOLD:0xff37333e));
        e.setInputType(InputType.TYPE_CLASS_TEXT|type);e.setSingleLine();e.setSaveEnabled(false);e.setMinHeight(dp(54));return e;
    }
    protected void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        vault=getSharedPreferences("local_access",0);setup=!vault.contains("hash");
        if(getPackageName().equals("app.tfibanisa.preview") && setup && Cloud.endpoint(this).isEmpty()
                && !getSharedPreferences("cloud",0).contains("bound")){
            LinearLayout panel=new LinearLayout(this);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setGravity(Gravity.CENTER_VERTICAL);
            panel.setPadding(dp(32),dp(24),dp(32),dp(24));
            panel.setBackgroundColor(Cinema.DARK);
            panel.addView(text("TFI BANISA    /    PREVIEW",13,Cinema.GOLD));
            panel.addView(text("Your cinema awaits",30,Cinema.PAPER));
            panel.addView(text("Explore as a guest. Profiles and watch history stay on this device and are available to anyone using this preview. Cloud sign-in is offline.",16,Cinema.MUTED));
            Button enter=new Button(this);
            enter.setText("Continue as guest");enter.setAllCaps(false);
            enter.setOnClickListener(v->{Session.active();startActivity(new Intent(this,Cinema.class));finish();});
            panel.addView(enter);ScrollView page=new ScrollView(this);page.setFillViewport(true);page.addView(panel);
            setContentView(page);enter.requestFocus();return;
        }
        if(!Cloud.endpoint(this).isEmpty()&&(setup||getSharedPreferences("cloud",0).contains("bound"))){
            Cloud.form(this,getIntent().getBooleanExtra("change",false)?"recover":"login");return;
        }
        if(setup||getSharedPreferences("cloud",0).contains("bound")){setContentView(text("Registration requires the configured verification service.",18,Cinema.PAPER));return;}
        form();
    }
    void form(){
        ScrollView page=new ScrollView(this);page.setFillViewport(true);
        page.setBackground(new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
            new int[]{0xff44232a,0xff17151d,0xff0c0c11,0xff10121c}));
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_VERTICAL);
        int edge=Math.max(dp(24),(getResources().getDisplayMetrics().widthPixels-dp(420))/2);
        body.setPadding(edge,dp(48),edge,dp(44));
        ImageView logo=new ImageView(this);logo.setImageResource(getResources().getIdentifier("monogram","drawable",getPackageName()));
        body.addView(logo,dp(100),dp(50));
        TextView over=text("B A N I S A     /     P E R S O N A L   C I N E M A",10,Cinema.GOLD);body.addView(over);
        TextView title=text(changing?"New password":setup?"Your cinema awaits":"Welcome back",31,Cinema.PAPER);
        title.setTypeface(Typeface.SERIF,Typeface.BOLD);body.addView(title);
        body.addView(text(setup?"Create a login for this device. Use a separate app password.":"Sign in to your local film library.",15,Cinema.MUTED));
        body.addView(text("Email address",13,Cinema.PAPER));
        email=field("you@example.com",InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);body.addView(email);
        if(changing){email.setText(verifiedId);email.setEnabled(false);}
        body.addView(text("App password",13,Cinema.PAPER));
        password=field(setup?"Choose a password":"Enter your password",InputType.TYPE_TEXT_VARIATION_PASSWORD);body.addView(password);
        if(setup){
            rules=text("",13,Cinema.MUTED);body.addView(rules);updateRules();
            password.addTextChangedListener(new android.text.TextWatcher(){
                public void beforeTextChanged(CharSequence s,int start,int count,int after){}
                public void onTextChanged(CharSequence s,int start,int before,int count){updateRules();}
                public void afterTextChanged(android.text.Editable s){}
            });
            repeat=field("Confirm password",InputType.TYPE_TEXT_VARIATION_PASSWORD);body.addView(repeat);
        }
        CheckBox show=new CheckBox(this);show.setText("Show password");show.setTextColor(Cinema.MUTED);
        show.setOnCheckedChangeListener((v,on)->{
            for(EditText e:new EditText[]{password,repeat})if(e!=null){
                e.setTransformationMethod(on?null:android.text.method.PasswordTransformationMethod.getInstance());e.setSelection(e.length());
            }
        });body.addView(show);
        status=text("",14,Cinema.GOLD);body.addView(status);
        submit=new Button(this);submit.setAllCaps(false);submit.setText(changing?"Save password":setup?"Create login":"Sign in");submit.setTextColor(Cinema.DARK);
        android.graphics.drawable.GradientDrawable gold=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xffffe5b6,0xffedb366});
        gold.setCornerRadius(dp(16));submit.setBackground(gold);submit.setBackgroundTintList(null);
        submit.setOnFocusChangeListener((v,on)->gold.setStroke(dp(3),on?0xffffffff:0x00000000));
        submit.setOnClickListener(v->check());body.addView(submit,-1,dp(54));
        body.addView(text("Device only  ·  No email verification or recovery. Clearing app data resets your login and library.",12,Cinema.MUTED));
        page.addView(body);setContentView(page);
    }
    String verifiedId;
    void updateRules(){
        int flags=Credentials.rules(password.getText());
        String[] labels={"8+ characters","Uppercase","Lowercase","Number","2 symbols (! @ # …)"};
        android.text.SpannableStringBuilder text=new android.text.SpannableStringBuilder();
        for(int i=0;i<labels.length;i++){
            boolean ok=(flags&(1<<i))!=0;int start=text.length();
            text.append(ok?"✓ ":"○ ").append(labels[i]).append("   ");
            text.setSpan(new android.text.style.ForegroundColorSpan(ok?0xff81dbbf:Cinema.MUTED),start,text.length(),33);
        }
        rules.setText(text);
    }
    void check(){
        String id=email.getText().toString().trim();
        if(id.length()>254||!android.util.Patterns.EMAIL_ADDRESS.matcher(id).matches()){status.setText("Check your email address.");return;}
        boolean strong=Credentials.rules(password.getText())==31;
        if(setup&&!strong){status.setText("Meet all five requirements. Maximum 256 characters.");return;}
        if(password.length()==0||password.length()>256){status.setText("Enter your password.");return;}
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
                    if(setup)ok=(changing||!vault.contains("hash"))&&vault.edit().putString("salt",Base64.getEncoder().encodeToString(salt))
                        .putString("hash",Base64.getEncoder().encodeToString(proof)).commit();
                    else ok=MessageDigest.isEqual(proof,Base64.getDecoder().decode(vault.getString("hash","")));
                    int fails=ok?0:vault.getInt("fails",0)+1;
                    vault.edit().putInt("fails",fails).putLong("retry",fails>=5?System.currentTimeMillis()+30000:0).apply();
                }
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    if(ok&&!setup&&(!strong||getIntent().getBooleanExtra("change",false))){
                        verifiedId=id;changing=true;setup=true;form();status.setText("Set a new password to continue.");return;
                    }
                    if(ok&&!Cloud.endpoint(this).isEmpty()){Cloud.form(this,"register");return;}
                    if(ok){Session.active();startActivity(new Intent(this,Cinema.class));finish();}
                    else{status.setText("Login failed. Check your email and app password.");submit.setEnabled(true);}
                });
            }catch(Exception e){runOnUiThread(()->{status.setText("Could not open local login. Try again.");submit.setEnabled(true);});}
        });
    }
    protected void onDestroy(){executor.shutdownNow();super.onDestroy();}
}
