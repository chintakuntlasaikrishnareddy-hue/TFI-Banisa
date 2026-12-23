package app.tfibanisa;

import android.app.*;
import android.content.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.util.*;

final class Cloud {
    static volatile String token="",id="",device="";
    static volatile long lastCheck;
    static String endpoint(Context c){
        int res=c.getResources().getIdentifier("auth_endpoint","string",c.getPackageName());
        return res==0?"":c.getString(res);
    }
    static JSONObject request(Context c,String op,String account,String password,String code,String email)throws Exception{
        String url=endpoint(c);
        if(!url.startsWith("https://"))throw new IOException();
        HttpURLConnection con=(HttpURLConnection)new URL(url).openConnection();
        con.setInstanceFollowRedirects(false);con.setDoOutput(true);con.setRequestMethod("POST");
        con.setConnectTimeout(8000);con.setReadTimeout(15000);con.setRequestProperty("Content-Type","application/json");
        JSONObject payload=new JSONObject().put("ID",account).put("Action",op).put("Password",password)
           .put("Email",email).put("Code",code).put("Device",device).put("Token",token);
        try{
            try(OutputStream out=con.getOutputStream()){out.write(payload.toString().getBytes("UTF-8"));}
            if(con.getResponseCode()!=200)throw new IOException();
            try(BufferedReader in=new BufferedReader(new InputStreamReader(con.getInputStream(),"UTF-8"))){
                return new JSONObject(in.readLine());
            }
        }finally{con.disconnect();}
    }
    static void check(Activity a){
        if(token.isEmpty())return;
        String session=token;
        new Thread(()->{
            boolean good=false;
            try{good="ok".equals(request(a,"session",id,"","","").getString("Status"));}catch(Exception ignored){}
            if(!good)a.runOnUiThread(()->{if(token.equals(session)&&!a.isFinishing()&&!a.isDestroyed())Session.lock(a);});
        }).start();
    }
    static void signOut(Activity a){
        new Thread(()->{
            try{
                if(!"ok".equals(request(a,"logout-all",id,"","","").getString("Status")))throw new IOException();
                a.runOnUiThread(()->Session.lock(a));
            }catch(Exception e){a.runOnUiThread(()->Toast.makeText(a,"Could not confirm remote sign-out",Toast.LENGTH_LONG).show());}
        }).start();
    }
    static void link(Cinema h){
        LinearLayout box=h.stack(false);
        EditText addr=new EditText(h),otp=new EditText(h);
        addr.setHint("Notification email");otp.setHint("Verification code");otp.setInputType(InputType.TYPE_CLASS_NUMBER);
        box.addView(addr);box.addView(otp);
        AlertDialog dialog=new AlertDialog.Builder(h).setTitle("Verify alert email").setView(box)
          .setNeutralButton("Send code",null).setPositiveButton("Verify",null).setNegativeButton("Cancel",null).show();
        for(int i:new int[]{-3,-1})dialog.getButton(i).setOnClickListener(v->{
            String email=addr.getText().toString().trim(),pin=otp.getText().toString();
            new Thread(()->{
                try{
                    String status=request(h,i==-3?"send-link":"link",id,"",pin,email).getString("Status");
                    h.runOnUiThread(()->{if(status.equals("ok")){h.toast(i==-3?"Check your email":"Alerts enabled");if(i==-1)dialog.dismiss();}
                        else h.toast(status.equals("cooldown")?"Wait 30 seconds":"Check email or code");});
                }catch(Exception e){h.runOnUiThread(()->h.toast("Could not verify email"));}
            }).start();
        });
    }
    static void form(Access h,String mode){
        SharedPreferences prefs=h.getSharedPreferences("cloud",0);
        device=prefs.getString("device",UUID.randomUUID().toString());prefs.edit().putString("device",device).apply();
        String bound=prefs.getString("bound","");
        boolean otp=!mode.equals("login");
        ScrollView page=new ScrollView(h);LinearLayout body=new LinearLayout(h);body.setOrientation(1);
        body.setPadding(h.dp(24),h.dp(54),h.dp(24),h.dp(44));page.addView(body);page.setBackgroundColor(Cinema.DARK);
        body.addView(h.text(mode.equals("register")?"Create account":otp?"Reset password":"Sign in",29,Cinema.PAPER));
        body.addView(h.text("Email or mobile with country code"+(otp?" · Code expires in five minutes":""),14,Cinema.GOLD));
        EditText address=h.field("Email or +91…",InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        if(!bound.isEmpty()){address.setText(bound);address.setEnabled(false);}
        body.addView(address);
        EditText pass=h.field(otp?"New password":"Password",InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText code=h.field("6-digit code",0);code.setInputType(InputType.TYPE_CLASS_NUMBER);
        TextView status=h.text("",14,Cinema.GOLD);
        Button send=new Button(h),submit=new Button(h);send.setText("Send code");submit.setText(otp?"Verify and continue":"Sign in");
        if(otp){
            body.addView(send);body.addView(code);
            body.addView(h.text("8+ characters, uppercase, lowercase, number and two symbols",14,Cinema.MUTED));
        }
        body.addView(pass);body.addView(status);body.addView(submit);
        View.OnClickListener listener=v->{
            boolean sending=v==send;
            String user=address.getText().toString().trim().toLowerCase(Locale.ROOT);
            String pw=sending?"":pass.getText().toString(),pin=code.getText().toString().trim();
            if(user.isEmpty()){status.setText("Enter your email or mobile");return;}
            if(otp&&!sending&&(Credentials.rules(pw)!=31||!pin.matches("[0-9]{6}"))){status.setText("Check password requirements and verification code");return;}
            v.setEnabled(false);status.setText("Connecting…");
            new Thread(()->{
                try{
                    JSONObject reply=request(h,sending?"send-"+mode:mode,user,pw,pin,"");
                    h.runOnUiThread(()->{
                        if(h.isDestroyed()||h.isFinishing()||!v.isAttachedToWindow())return;
                        v.setEnabled(true);
                        String result=reply.optString("Status");
                        if(result.equals("cooldown")){status.setText("Wait 30 seconds before requesting another code.");return;}
                        if(!result.equals("ok")){status.setText("Could not verify credentials. Check details or request a fresh code.");return;}
                        if(sending){status.setText("If eligible, check your inbox or SMS.");send.setEnabled(false);send.postDelayed(()->send.setEnabled(true),30000);return;}
                        if(reply.optString("Token").isEmpty())return;
                        token=reply.optString("Token");id=user;
                        prefs.edit().putString("bound",user).apply();
                        Session.active();h.startActivity(new Intent(h,Cinema.class));h.finish();
                    });
                }catch(Exception e){h.runOnUiThread(()->{v.setEnabled(true);status.setText("Service unavailable or invalid address. Try again.");});}
            }).start();
        };
        send.setOnClickListener(listener);submit.setOnClickListener(listener);
        for(String option:new String[]{"login","register","recover"}){
            if(option.equals(mode)||option.equals("register")&&!bound.isEmpty())continue;
            Button nav=new Button(h);nav.setText(option.equals("login")?"Sign in":option.equals("register")?"Create account":"Forgot password");
            nav.setOnClickListener(v->form(h,option));body.addView(nav);
        }
        h.setContentView(page);
    }
}
