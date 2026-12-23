package app.tfibanisa;
import java.util.*;
import java.nio.file.*;
import org.json.*;
public class ChannelsTest{
    public static void main(String[] args)throws Exception{
        Set<String> services=new HashSet<>(),ids=new HashSet<>();
        for(String line:Files.readAllLines(Paths.get("platforms.txt"))){
            String[] fields=line.split("[|]",-1);
            assert fields.length==5;
            assert fields[2].matches("tt[0-9]+")&&ids.add(fields[2]):line;
            assert fields[1].matches("movie|series");
            assert fields[0].equals(Channels.channel(fields[0]));
            services.add(fields[0]);
        }
        assert services.size()==10;
        assert "Apple TV".equals(Channels.channel("apple tv+"));
        assert "ETV Win".equals(Channels.channel("etvwin"));
        assert "Prime Video".equals(Channels.channel("Amazon Prime"));
        JSONObject rules=new JSONObject("{resources:[{name:'stream',types:['movie'],idPrefixes:['tt']}]}");
        assert Channels.supports(rules,"movie","tt123");
        assert !Channels.supports(rules,"series","tt123");
        assert !Channels.supports(rules,"movie","kitsu:1");
        assert !Channels.supports(new JSONObject("{resources:['catalog']}"),"movie","tt1");
        JSONObject episode=new JSONObject("{_embedded:{show:{name:'Show',webChannel:{name:'Test'},externals:{imdb:'tt42'}}}}");
        assert Channels.schedule(new JSONArray().put(episode).put(episode).put(new JSONObject())).size()==1;
        if(args.length>0)assert !Channels.schedule(new JSONArray(new String(Files.readAllBytes(Paths.get(args[0])),"UTF-8"))).isEmpty();
        System.out.println(services.size()+" services, "+ids.size()+" unique titles, schedule and provider filters passed");
    }
}
