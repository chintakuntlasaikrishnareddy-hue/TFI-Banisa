package app.tfibanisa;

// Only include additional encodes checked against the source.
final class Renditions {
    static int target(long bps){
        return bps>=5500000?1080:bps>=2600000?720:bps>=950000?480:360;
    }
    static int[] heights(String url){
        switch(url){
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/3/3c/Missamma_Full_Length_Telugu_Movie_--_N._T._Rama_Rao%2C_A._Nageswara_Rao%2C_Jamuna%2C_Savitri.webm/Missamma_Full_Length_Telugu_Movie_--_N._T._Rama_Rao%2C_A._Nageswara_Rao%2C_Jamuna%2C_Savitri.webm.480p.vp9.webm": return new int[]{240,480};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/a/a4/Jayasimha_%281955%29.webm/Jayasimha_%281955%29.webm.480p.vp9.webm": return new int[]{240,480};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/5/51/Kanyasulkam_%281955%29.webm/Kanyasulkam_%281955%29.webm.480p.vp9.webm": return new int[]{240,480};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/1/1f/Bhoo_Kailas_%281940%29.webm/Bhoo_Kailas_%281940%29.webm.480p.vp9.webm": return new int[]{240,480};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/f/fb/Swarga_Seema_%281945%29.webm/Swarga_Seema_%281945%29.webm.480p.vp9.webm": return new int[]{240,480};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/a/a5/Spring_-_Blender_Open_Movie.webm/Spring_-_Blender_Open_Movie.webm.480p.vp9.webm": return new int[]{360,480,720,1080};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/7/7a/Charge_-_Blender_Open_Movie-full_movie.webm/Charge_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm": return new int[]{480,720,1080};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/7/76/Sprite_Fright_-_Blender_Open_Movie-full_movie.webm/Sprite_Fright_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm": return new int[]{360,480,720,1080};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/3/3f/Coffee_Run_-_Blender_Open_Movie-full_movie.webm/Coffee_Run_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm": return new int[]{480,720,1080};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/1/10/Tears_of_Steel_in_4k_-_Official_Blender_Foundation_release.webm/Tears_of_Steel_in_4k_-_Official_Blender_Foundation_release.webm.480p.vp9.webm": return new int[]{360,480,720,1080};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/c/c0/Big_Buck_Bunny_4K.webm/Big_Buck_Bunny_4K.webm.480p.vp9.webm": return new int[]{480,720,1080};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/3/38/WING_IT%21_-_Blender_Open_Movie-full_movie.webm/WING_IT%21_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm": return new int[]{360,480,720,1080};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/0/02/Glass_Half_-_Blender_Open_Movie-full_movie.webm/Glass_Half_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm": return new int[]{480,1080};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/b/b2/The_Daily_Dweebs_-_Blender_Open_Movie-full_movie.webm/The_Daily_Dweebs_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm": return new int[]{360,480,720,1080};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/d/d0/Caminandes-_Llama_Drama_-_Short_Movie.ogv/Caminandes-_Llama_Drama_-_Short_Movie.ogv.480p.vp9.webm": return new int[]{480,720,1080};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/7/7c/Caminandes_-_Gran_Dillama_-_Blender_Foundation%27s_new_Open_Movie.webm/Caminandes_-_Gran_Dillama_-_Blender_Foundation%27s_new_Open_Movie.webm.480p.vp9.webm": return new int[]{480,720,1080};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/a/a9/HERO_-_Blender_Open_Movie-full_movie.webm/HERO_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm": return new int[]{480,1080};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/3/36/Cosmos_Laundromat_-_First_Cycle_-_Official_Blender_Foundation_release.webm/Cosmos_Laundromat_-_First_Cycle_-_Official_Blender_Foundation_release.webm.480p.vp9.webm": return new int[]{480,720,1080};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/2/28/Elephants_Dream_%282006%29_1080p24.webm/Elephants_Dream_%282006%29_1080p24.webm.480p.vp9.webm": return new int[]{480,720,1080};
            case "https://upload.wikimedia.org/wikipedia/commons/transcoded/f/f2/SINGULARITY_-_Blender_Open_Movie-full_movie.webm/SINGULARITY_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm": return new int[]{480,1080};
            default:return null;
        }
    }
}
