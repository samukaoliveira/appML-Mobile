package com.example.appml.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import com.example.appml.MainActivity;
import java.util.ArrayList;
import java.util.List;

public class MusicService extends Service {
    private static final String CHANNEL = "music_channel";
    private ExoPlayer player;
    private String source, currentName;
    private final List<String> names = new ArrayList<>();
    private final List<PlayerCallback> callbacks = new ArrayList<>();
    public interface PlayerCallback {
        void onMusicChanged(String name, int index);
        void onPlayStateChanged(boolean playing);
        default void onError() {}
    }
    public class LocalBinder extends Binder { public MusicService getService() { return MusicService.this; } }
    private final IBinder binder = new LocalBinder();
    @Override public IBinder onBind(Intent intent) { return binder; }
    @Override public void onCreate() {
        super.onCreate();
        AudioAttributes attributes = new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build();
        player = new ExoPlayer.Builder(this).setAudioAttributes(attributes, true)
                .setHandleAudioBecomingNoisy(true).build();
        player.addListener(new Player.Listener() {
            @Override public void onMediaItemTransition(MediaItem item, int reason) {
                int i = player.getCurrentMediaItemIndex();
                currentName = i >= 0 && i < names.size() ? names.get(i) : null;
                for (PlayerCallback cb : new ArrayList<>(callbacks)) cb.onMusicChanged(currentName, i);
            }
            @Override public void onIsPlayingChanged(boolean playing) {
                for (PlayerCallback cb : new ArrayList<>(callbacks)) cb.onPlayStateChanged(playing);
            }
            @Override public void onPlayerError(PlaybackException error) {
                for (PlayerCallback cb : new ArrayList<>(callbacks)) cb.onError();
                stop();
            }
            @Override public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_ENDED)
                    for (PlayerCallback cb : new ArrayList<>(callbacks)) cb.onPlayStateChanged(false);
            }
        });
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Reprodução", NotificationManager.IMPORTANCE_LOW));
        }
    }
    private void foreground() {
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("Reprodução de música")
                .setContentIntent(open).setOngoing(true).build();
        startForeground(1, n);
    }
    public void addCallback(PlayerCallback cb) { if (cb != null && !callbacks.contains(cb)) callbacks.add(cb); }
    public void removeCallback(PlayerCallback cb) { callbacks.remove(cb); }
    public ExoPlayer getPlayer() { return player; }
    public String getSource() { return source; }
    public int currentRow(String expected) {
        if (!expected.equals(source) || player.getCurrentMediaItem() == null) return -1;
        try { return Integer.parseInt(player.getCurrentMediaItem().mediaId); }
        catch (NumberFormatException e) { return -1; }
    }
    public void playPlaylist(List<MediaItem> items, List<String> titles, int index, String origin) {
        if (items == null || items.isEmpty() || index < 0 || index >= items.size()) return;
        startService(new Intent(this, MusicService.class));
        foreground();
        source = origin; names.clear(); names.addAll(titles);
        player.setMediaItems(items, index, 0); player.prepare(); player.play();
    }
    public void play() { if (player != null && player.getMediaItemCount() > 0) { foreground(); player.play(); } }
    public void pause() { if (player != null) player.pause(); }
    public void next() { if (player != null) player.seekToNext(); }
    public void previous() { if (player != null) player.seekToPrevious(); }
    public void stop() {
        if (player != null) { player.stop(); player.clearMediaItems(); }
        names.clear(); currentName = null; source = null;
        stopForeground(true); stopSelf();
        for (PlayerCallback cb : new ArrayList<>(callbacks)) cb.onPlayStateChanged(false);
    }
    @Override public void onDestroy() { if (player != null) player.release(); super.onDestroy(); }
    public String getNomeMusicaAtual() { return currentName; }
    public boolean isPlaying() { return player != null && player.isPlaying(); }
    public long getCurrentPosition() { return player == null ? 0 : player.getCurrentPosition(); }
    public long getDuration() { return player == null ? 0 : player.getDuration(); }
    public void seekTo(long pos) { if (player != null) player.seekTo(pos); }
    public void seekToDefaultPosition(int index) { if (player != null) player.seekToDefaultPosition(index); }
    public int getRepeatMode() { return player == null ? Player.REPEAT_MODE_OFF : player.getRepeatMode(); }
    public void toggleRepeatMode() {
        int m = getRepeatMode();
        player.setRepeatMode(m == Player.REPEAT_MODE_OFF ? Player.REPEAT_MODE_ONE :
                m == Player.REPEAT_MODE_ONE ? Player.REPEAT_MODE_ALL : Player.REPEAT_MODE_OFF);
    }
}
