package app.tfibanisa;
import org.json.*;
public class FeedTest {
 public static void main(String[] args)throws Exception{
    assert LibraryFeed.url(LibraryFeed.CIN,"movie","top","genre=Animation",50).endsWith("/genre=Animation&skip=50.json");
    assert LibraryFeed.archive("classic_cartoons",3).contains("page=3");
    JSONObject r=new JSONObject("{metadata:{identifier:'movie',licenseurl:'https://creativecommons.org/publicdomain/mark/1.0/'},files:[{name:'test.mp4',length:2},{name:'Full film.mp4',length:100},{name:'private.mp4',private:true,length:200}]}");
    assert LibraryFeed.file(r,"movie").endsWith("/Full%20film.mp4");
    assert LibraryFeed.file(r,"wrong").isEmpty();
    r.getJSONObject("metadata").put("licenseurl","https://example.org");
    assert LibraryFeed.file(r,"movie").isEmpty();
    assert LibraryFeed.entries(new JSONObject("{response:{docs:[{identifier:'a'},{identifier:'../'}]}}")).size()==1;
    System.out.println("6 feed checks passed");
 }
}
