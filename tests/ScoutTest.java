package app.tfibanisa;
public class ScoutTest {
 public static void main(String[] args){
    assert Scout.mood("navvali ra").equals("comedy");
    assert Scout.mood("నవ్వు").equals("comedy");
    assert Scout.mood("mass fight").equals("action");
    assert Scout.mood("suspense").equals("thriller");
    assert Scout.mood("prema").equals("romance");
    assert Scout.mood("unknown").isEmpty();
    assert Scout.near("jersey","jersy");
    assert !Scout.near("jersey","hi");
    assert Scout.similarity("family drama","drama family")>.99;
    assert Scout.similarity("action","comedy")==0;
    assert Scout.score("Jersey","drama","jersey","")==100;
    assert Scout.score("Jersey","drama జెర్సీ","జెర్సీ","")>0;
    System.out.println("12 Scout checks passed");
 }
}
