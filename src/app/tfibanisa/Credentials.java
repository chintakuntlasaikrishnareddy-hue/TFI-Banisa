package app.tfibanisa;

import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.*;
import java.nio.charset.StandardCharsets;

final class Credentials {
    static byte[] derive(String address,char[] password,byte[] salt)throws GeneralSecurityException{
        byte[] email=address.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        byte[] context=Arrays.copyOf(salt,salt.length+email.length);
        System.arraycopy(email,0,context,salt.length,email.length);
        PBEKeySpec spec=new PBEKeySpec(password,context,600000,256);
        try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}
        finally{spec.clearPassword();Arrays.fill(password,'\0');}
    }
}
