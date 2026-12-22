package app.tfibanisa;

import java.util.*;

/** Local search and a small multinomial naive Bayes mood classifier. */
public final class Scout {
    static final String[] genres={"comedy","action","romance","thriller","drama","fantasy"};
    static final String[] corpus={
        "funny laugh happy light feel good fun comedy navvu navvali navvinche comedy కామెడీ సరదా నవ్వు",
        "fight mass punch action chase police hero revenge powerful stunts మాస్ యాక్షన్",
        "romantic romance cute love couple prema songs date ప్రేమ లవ్",
        "suspense twist mystery dark scary crime horror thriller tension థ్రిల్లర్ భయం",
        "emotional sad tear family drama parents sentiment edupu కుటుంబం ఫ్యామిలీ",
        "magic epic fantasy adventure myth kingdom folklore superhero ఫాంటసీ సాహసం"};
    static final Set<String> vocab=new HashSet<>();
    static final List<Map<String,Integer>> counts=new ArrayList<>();
    static final int[] totals=new int[genres.length];
    static {
        for(int i=0;i<genres.length;i++){
            Map<String,Integer> m=new HashMap<>();
            counts.add(m);
            for(String w:corpus[i].split(" ")){
                m.put(w,m.getOrDefault(w,0)+1); totals[i]++; vocab.add(w);
            }
        }
    }
    static String clean(String s){
        return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{M}\\p{N}]+"," ").trim();
    }
    static String mood(String q){
        double best=Double.NEGATIVE_INFINITY;
        String label="";
        for(int i=0;i<genres.length;i++){
            double score=0; int known=0;
            for(String w:clean(q).split(" ")) if(vocab.contains(w)){
                known++; score+=Math.log((counts.get(i).getOrDefault(w,0)+1.0)/(totals[i]+vocab.size()));
            }
            if(known>0 && score>best){ best=score; label=genres[i]; }
        }
        return label;
    }
    static boolean near(String a,String b){
        if(a.length()<4 || Math.abs(a.length()-b.length())>1)return false;
        if(a.length()>b.length())return nearShort(b,a);
        return nearShort(a,b);
    }
    private static boolean nearShort(String a,String b){
        int i=0,j=0,errors=0;
        while(i<a.length() && j<b.length()){
            if(a.charAt(i)==b.charAt(j)){i++;j++;}
            else {if(++errors>1)return false; if(a.length()==b.length())i++; j++;}
        }
        return errors+b.length()-j<=1;
    }
    static int score(String name,String tags,String q,String mood){
        String title=clean(name), meta=clean(tags);
        if(q.isEmpty())return 1;
        if(title.equals(q))return 100;
        if(title.contains(q))return 80;
        int n=0;
        for(String w:q.split(" ")){
            if(w.length()<2)continue;
            if((" "+title+" ").contains(" "+w+" "))n+=20;
            else if((" "+meta+" ").contains(" "+w+" "))n+=8;
            else for(String token:title.split(" "))if(near(w,token)){n+=12;break;}
        }
        return n+(!mood.isEmpty() && meta.contains(mood)?6:0);
    }
    // Cosine similarity of binary tag vectors.
    static double similarity(String a,String b){
        Set<String> x=new HashSet<>(Arrays.asList(clean(a).split(" ")));
        Set<String> y=new HashSet<>(Arrays.asList(clean(b).split(" ")));
        x.remove("");y.remove("");
        double scale=Math.sqrt(x.size()*y.size());
        x.retainAll(y);
        return scale==0?0:x.size()/scale;
    }
}
