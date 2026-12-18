package it.giuseppe.bibbia;

import android.app.Application;
import java.io.IOException;

/** Bible and playback survive window recreation. UI access stays on the main thread. */
public final class BibleApp extends Application {
    @Override public void onCreate(){
        super.onCreate();
        // Only private cache copies imported by v1.5. Files in Downloads belong to the user.
        for(String name:new String[]{"Classiche","Giovanni-Anna"}){
            for(String suffix:new String[]{".bin",".part"}){
                java.io.File copy=new java.io.File(getNoBackupFilesDir(),name+suffix);
                if(copy.exists())copy.delete();
            }
        }
    }
    private Bible bible;
    Speech speech;
    PlaybackService service;
    synchronized Bible loadBible() throws IOException {
        if(bible==null)bible=new Bible(getAssets().open("verses.tsv"));
        return bible;
    }
    Speech player(Bible data){
        if(speech==null)speech=new Speech(this,data);
        return speech;
    }
    void discardIdlePlayer(){
        if(speech!=null && speech.ui==null && speech.current<0 && service==null){
            speech.release();
            speech=null;
        }
    }
}
