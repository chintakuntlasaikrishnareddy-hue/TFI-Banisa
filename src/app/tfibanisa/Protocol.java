package app.tfibanisa;

import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

/** A JSON-only subset of the Stremio HTTP protocol. No downloaded code. */
final class Protocol {
    static String checked(String raw)throws Exception{
        URI u=new URI(raw.trim());
        if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||
            u.getUserInfo()!=null||u.getFragment()!=null||raw.length()>4096)
            throw new IOException("Expected HTTPS");
        return u.toASCIIString();
    }
    static String base(String manifest)throws Exception{
        String u=checked(manifest);
        if(!u.endsWith("/manifest.json")||u.contains("?"))throw new IOException();
        return u.substring(0,u.length()-14);
    }
    static String part(String s)throws Exception{
        if(s.isEmpty()||s.equals(".")||s.equals("..")||s.length()>250)throw new IOException();
        return URLEncoder.encode(s,"UTF-8").replace("+","%20").replace("%3A",":");
    }
    static String endpoint(String manifest,String resource,String type,String id)throws Exception{
        return base(manifest)+"/"+part(resource)+"/"+part(type)+"/"+part(id)+".json";
    }
    static JSONObject fetch(String url)throws Exception{return new JSONObject(body(url));}
    static JSONArray tvmaze(String date)throws Exception{
        if(!date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))throw new IOException();
        return new JSONArray(body("https://api.tvmaze.com/schedule/web?date="+date));
    }
    private static String body(String url)throws Exception{
        URL endpoint=new URL(checked(url));
        for(InetAddress a:InetAddress.getAllByName(endpoint.getHost())){
            if(a.isAnyLocalAddress()||a.isLoopbackAddress()||a.isLinkLocalAddress()||
                a.isSiteLocalAddress()||a.isMulticastAddress()||(a.getAddress().length==16&&(a.getAddress()[0]&254)==252))
                throw new IOException();
        }
        HttpURLConnection c=(HttpURLConnection)endpoint.openConnection();
        c.setConnectTimeout(6500);c.setReadTimeout(30000);c.setInstanceFollowRedirects(false);
        c.setRequestProperty("Accept","application/json");
        try{
            int code=c.getResponseCode();
            if(code>=300&&code<400&&"v3-cinemeta.strem.io".equals(endpoint.getHost())){
                String target=checked(c.getHeaderField("Location"));
                if("cinemeta-catalogs.strem.io".equals(new URI(target).getHost()))return body(target);
            }
            if(code!=200)throw new IOException();
            try(InputStream in=c.getInputStream()){
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                byte[] buf=new byte[8192];int n;
                while((n=in.read(buf))!=-1){
                    if(out.size()+n>2000000||Thread.currentThread().isInterrupted())throw new IOException();
                    out.write(buf,0,n);
                }
                return out.toString("UTF-8");
            }
        }finally{c.disconnect();}
    }
    static boolean searchable(JSONObject catalog){
        for(String key:new String[]{"extra","extraSupported"}){
            JSONArray extra=catalog.optJSONArray(key);
            if(extra==null)continue;
            for(int i=0;i<extra.length();i++){
                JSONObject field=extra.optJSONObject(i);
                if("search".equals(field==null?extra.optString(i):field.optString("name")))return true;
            }
        }
        return false;
    }
    static String streamLabel(JSONObject row){
        String title=(row.optString("name","")+"  "+row.optString("title",row.optString("description",""))).trim();
        title=title.replaceAll("[\\p{Cntrl}]+"," ");
        if(title.isEmpty())return "Direct stream";
        return title.substring(0,Math.min(110,title.length()));
    }
    static boolean streams(JSONObject m){
        JSONArray a=m.optJSONArray("resources");
        if(a!=null)for(int i=0;i<a.length();i++){
            JSONObject r=a.optJSONObject(i);
            if("stream".equals(r==null?a.optString(i):r.optString("name")))return true;
        }
        return false;
    }
    static List<JSONObject> catalogs(JSONObject m){
        List<JSONObject> out=new ArrayList<>();
        JSONArray a=m.optJSONArray("catalogs");
        if(a!=null)for(int i=0;i<a.length()&&out.size()<80;i++){
            JSONObject o=a.optJSONObject(i);
            if(o!=null&&("movie".equals(o.optString("type"))||"series".equals(o.optString("type")))&&!o.optString("id").isEmpty())out.add(o);
        }
        return out;
    }
    static List<JSONObject> rows(JSONObject response,String key)throws Exception{
        JSONArray a=response.getJSONArray(key);
        List<JSONObject> out=new ArrayList<>();
        for(int i=0;i<a.length()&&out.size()<300;i++){
            JSONObject o=a.optJSONObject(i);if(o==null)continue;
            if(key.equals("streams")){
                try{checked(o.getString("url"));}catch(Exception ignored){continue;}
            }else if(o.optString("id").isEmpty())continue;
            out.add(o);
        }
        return out;
    }
}
