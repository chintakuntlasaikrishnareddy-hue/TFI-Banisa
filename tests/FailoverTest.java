package app.tfibanisa;
import java.util.*;
public class FailoverTest {
    public static void main(String[] args) {
        String a="https://one.example/movie", b="https://two.example/movie";
        String[] options={null,"http://bad",a,a,b};
        Set<String> failed=new HashSet<>();
        assert Failover.next(null,failed)==null;
        assert a.equals(Failover.next(options,failed));
        assert b.equals(Failover.choose(b,options,failed));
        failed.add("asset:///missing-test-video.mp4");
        assert a.equals(Failover.choose(null,options,failed));
        failed.add(a);
        assert b.equals(Failover.choose(a,options,failed));
        assert b.equals(Failover.next(options,failed));
        failed.add(b);
        assert Failover.next(options,failed)==null;
        assert Failover.choose(a,options,failed)==null;
        System.out.println("Failover order, duplicates, HTTPS and exhaustion passed");
    }
}
