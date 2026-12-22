package app.tfibanisa;
import java.util.Arrays;
public class LoginTest {
    public static void main(String[] a)throws Exception{
        byte[] salt=new byte[24];
        char[] pass="local test phrase".toCharArray();
        byte[] proof=Credentials.derive("Name@Example.org",pass,salt);
        assert pass[0]==0;
        assert Arrays.equals(proof,Credentials.derive(" name@example.org ","local test phrase".toCharArray(),salt));
        assert !Arrays.equals(proof,Credentials.derive("other@example.org","local test phrase".toCharArray(),salt));
        assert !Arrays.equals(proof,Credentials.derive("name@example.org","different test phrase".toCharArray(),salt));
        salt[0]=1;
        assert !Arrays.equals(proof,Credentials.derive("name@example.org","local test phrase".toCharArray(),salt));
        assert Credentials.rules("Ab1!@abc")==31;
        assert Credentials.rules("Ab1!@ab")!=31;
        assert Credentials.rules("abc1!@de")!=31;
        assert Credentials.rules("ABC1!@DE")!=31;
        assert Credentials.rules("Abcd!@ef")!=31;
        assert Credentials.rules("Abcd1!ef")!=31;
        assert Credentials.rules("Abcd1! e")!=31;
        assert Credentials.rules("Abcd1!!ef")==31;
        System.out.println("5 credential checks and 8 password rule checks passed");
    }
}
