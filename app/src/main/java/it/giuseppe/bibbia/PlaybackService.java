package it.giuseppe.bibbia;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.media.*;
import android.media.session.*;
import android.os.*;
import static android.media.session.PlaybackState.*;

/** One media session for both Android TTS and the on-device narrators. */
public final class PlaybackService extends Service {
    private static final String CHANNEL="audiolibro";
    private static final int NOTICE=23;
    private static final String PLAY="play", PAUSE="pause", PREV="previous", NEXT="next", STOP="stop";
    private BibleApp app;
    private MediaSession session;
    private PendingIntent open;
    private PowerManager.WakeLock cpu;
    private Bitmap art;
    private boolean foreground;
    private int shown=-1;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable demote=()->{
        if(foreground && app.speech!=null && !app.speech.playing){
            stopForeground(STOP_FOREGROUND_DETACH);
            foreground=false;
        }
    };
    private final BroadcastReceiver unplugged=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){
            if(AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(i.getAction()))command(PAUSE);
        }
    };
    @Override public IBinder onBind(Intent i){return null;}
    @Override public void onCreate(){
        super.onCreate();
        app=(BibleApp)getApplication();
        app.service=this;
        NotificationChannel channel=new NotificationChannel(CHANNEL,"Ascolto della Bibbia",NotificationManager.IMPORTANCE_LOW);
        channel.setShowBadge(false);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
        cpu=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Bibbia:Ascolto");
        cpu.setReferenceCounted(false);
        open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE);
        art=Bitmap.createBitmap(384,384,Bitmap.Config.ARGB_8888);
        android.graphics.drawable.Drawable cover=getDrawable(R.drawable.ic_launcher);
        cover.setBounds(0,0,384,384);cover.draw(new Canvas(art));
        session=new MediaSession(this,"Bibbia CEI 2008");
        session.setSessionActivity(open);
        session.setCallback(new MediaSession.Callback(){
            @Override public void onPlay(){command(PLAY);}
            @Override public void onPause(){command(PAUSE);}
            @Override public void onStop(){command(STOP);}
            @Override public void onSkipToPrevious(){command(PREV);}
            @Override public void onSkipToNext(){command(NEXT);}
        },handler);
        session.setPlaybackToLocal(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
        session.setActive(true);
        IntentFilter filter=new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(unplugged,filter,RECEIVER_NOT_EXPORTED);
        else registerReceiver(unplugged,filter);
    }
    private void command(String action){
        Speech s=app.speech;
        if(s==null||s.current<0){finish();return;}
        if(STOP.equals(action)){s.end();return;}
        if(s.picker!=null)return;
        switch(action){
            case PLAY:
                if(!s.playing&&!s.loading){
                    if(!foreground)promote(notification(s));
                    s.resume();
                }
                break;
            case PAUSE:s.pause();break;
            case NEXT:s.move(1);break;
            case PREV:s.move(-1);break;
        }
    }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        Speech s=app.speech;
        if(s==null||s.current<0){finish();return START_NOT_STICKY;}
        if(intent!=null&&intent.getAction()!=null)command(intent.getAction());
        else publish(s);
        return START_NOT_STICKY;
    }
    private Notification.Action action(int icon,String name,String cmd){
        Intent i=new Intent(this,PlaybackService.class).setAction(cmd);
        PendingIntent tap=PendingIntent.getService(this,0,i,PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this,icon),name,tap).build();
    }
    private Notification notification(Speech s){
        boolean running=s.playing||s.loading;
        return new Notification.Builder(this,CHANNEL)
                .setSmallIcon(R.drawable.ic_book).setLargeIcon(art).setColor(0xff185747)
                .setContentTitle(s.at(s.current).ref()).setContentText("La Sacra Bibbia · CEI 2008")
                .setContentIntent(open).setCategory(Notification.CATEGORY_TRANSPORT)
                .setVisibility(Notification.VISIBILITY_PUBLIC).setOnlyAlertOnce(true)
                .setOngoing(running).setShowWhen(false)
                .addAction(action(R.drawable.ic_prev,"Versetto precedente",PREV))
                .addAction(running?action(R.drawable.ic_pause,"Pausa",PAUSE):action(R.drawable.ic_play,"Riprendi",PLAY))
                .addAction(action(R.drawable.ic_next,"Versetto successivo",NEXT))
                .addAction(action(R.drawable.ic_close,"Termina",STOP))
                .setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0,1,2))
                .build();
    }
    private void promote(Notification n){
        if(Build.VERSION.SDK_INT>=29)startForeground(NOTICE,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        else startForeground(NOTICE,n);
        foreground=true;
    }
    void publish(Speech s){
        if(s.current<0||s.current>=s.count()){finish();return;}
        handler.removeCallbacks(demote);
        boolean running=s.playing||s.loading;
        if(running){
            // Renew at verse boundaries. A stalled engine cannot hold the device indefinitely.
            cpu.acquire(10*60_000L);
        }else{
            if(cpu.isHeld())cpu.release();
            handler.postDelayed(demote,10*60_000L);
        }
        if(shown!=s.current){
            shown=s.current;
            session.setMetadata(new MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE,s.at(shown).ref())
                    .putString(MediaMetadata.METADATA_KEY_ARTIST,"La Sacra Bibbia · CEI 2008")
                    .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART,art).build());
        }
        long actions=ACTION_PLAY_PAUSE|ACTION_STOP|(running?ACTION_PAUSE:ACTION_PLAY);
        if(shown>0)actions|=ACTION_SKIP_TO_PREVIOUS;
        if(shown+1<s.count())actions|=ACTION_SKIP_TO_NEXT;
        session.setPlaybackState(new PlaybackState.Builder().setActions(actions)
                .setState(running?STATE_PLAYING:STATE_PAUSED,PLAYBACK_POSITION_UNKNOWN,running?s.speeds[s.rate]:0).build());
        Notification n=notification(s);
        if(!foreground&&running)promote(n);
        else getSystemService(NotificationManager.class).notify(NOTICE,n);
    }
    void finish(){
        if(cpu.isHeld())cpu.release();
        handler.removeCallbacks(demote);
        foreground=false;
        session.setActive(false);
        stopForeground(STOP_FOREGROUND_REMOVE);
        getSystemService(NotificationManager.class).cancel(NOTICE);
        stopSelf();
    }
    @Override public void onDestroy(){
        app.service=null;
        unregisterReceiver(unplugged);
        handler.removeCallbacksAndMessages(null);
        if(cpu.isHeld())cpu.release();
        session.release();
        if(app.speech!=null&&app.speech.playing)app.speech.pause();
        app.discardIdlePlayer();
        super.onDestroy();
    }
}
