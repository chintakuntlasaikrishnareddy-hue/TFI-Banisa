package app.tfibanisa;

import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.*;
import java.nio.charset.StandardCharsets;

final class Credentials {
    static int rules(CharSequence s){
        int flags=0,symbols=0;
        for(int i=0;i<s.length();){
            int c=Character.codePointAt(s,i);i+=Character.charCount(c);
            if(Character.isUpperCase(c))flags|=2;
            if(Character.isLowerCase(c))flags|=4;
            if(Character.isDigit(c))flags|=8;
            if(c>=33&&c<=126&&!Character.isLetterOrDigit(c))symbols++;
        }
        if(Character.codePointCount(s,0,s.length())>=8&&s.length()<=256)flags|=1;
        if(symbols>=2)flags|=16;
        return flags;
    }
    static byte[] derive(String address,char[] password,byte[] salt)throws GeneralSecurityException{
        byte[] email=address.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        byte[] context=Arrays.copyOf(salt,salt.length+email.length);
        System.arraycopy(email,0,context,salt.length,email.length);
        PBEKeySpec spec=new PBEKeySpec(password,context,600000,256);
        try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}
        finally{spec.clearPassword();Arrays.fill(password,'\0');}
    }
}
