package app.tfibanisa;
import java.nio.file.*;
import org.json.*;
class ProtocolTest {
 static JSONObject read(String path)throws Exception{return new JSONObject(new String(Files.readAllBytes(Paths.get("sample/"+path)),"UTF-8"));}
 public static void main(String[] args)throws Exception{
  String base="https://example.com/provider/manifest.json";
  assert Protocol.endpoint(base,"stream","series","tt123:1:2").equals("https://example.com/provider/stream/series/tt123:1:2.json");
  assert Protocol.streams(read("manifest.json"));
  assert Protocol.catalogs(read("manifest.json")).size()==1;
  assert Protocol.rows(read("catalog/movie/shorts.json"),"metas").get(0).getString("id").equals("tfisintel");
  assert Protocol.rows(read("stream/movie/tfisintel.json"),"streams").size()==3;
  assert Protocol.rows(new JSONObject("{streams:[{url:'http://foo.com'},{infoHash:'x'},{url:'file:///tmp/foo'}]}"),"streams").isEmpty();
  assert Protocol.streams(new JSONObject("{resources:[{name:'stream'}]}"));
  assert Protocol.rows(new JSONObject("{videos:[{id:'tt123:1:2'}]}"),"videos").size()==1;
  assert Protocol.searchable(new JSONObject("{extra:[{name:'search'}]}"));
  assert Protocol.searchable(new JSONObject("{extraSupported:['search']}"));
  assert !Protocol.searchable(new JSONObject("{extra:[{name:'genre'}]}"));
  assert Protocol.streamLabel(new JSONObject()).equals("Direct stream");
  assert Protocol.streamLabel(new JSONObject().put("name","HD\nTelugu")).equals("HD Telugu");
  System.out.println("13 protocol checks passed");
 }
}
