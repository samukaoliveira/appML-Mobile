package com.example.appml.services;

import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import com.example.appml.models.musica.Musica;
import com.example.appml.models.musica.Versao;
import java.util.ArrayList;
import java.util.List;

public final class Playlist {
    private Playlist() {}
    public static void playScale(MusicService service, List<Musica> songs, int row, String source) {
        List<String> urls = new ArrayList<>(), names = new ArrayList<>();
        for (Musica m : songs) { urls.add(m == null ? null : m.getArquivoAudio()); names.add(m == null ? "" : m.getNome()); }
        play(service, urls, names, row, source);
    }
    public static void playVersions(MusicService service, List<Versao> versions, int row, String source) {
        List<String> urls = new ArrayList<>(), names = new ArrayList<>();
        for (Versao v : versions) { urls.add(v == null ? null : v.getArquivoAudio()); names.add(v == null ? "" : v.getNome()); }
        play(service, urls, names, row, source);
    }
    private static void play(MusicService service, List<String> urls, List<String> names, int row, String source) {
        if (service == null) return;
        List<MediaItem> items = new ArrayList<>();
        List<String> titles = new ArrayList<>();
        int index = -1;
        for (int i = 0; i < urls.size(); i++) {
            String url = MediaLinks.audio(urls.get(i));
            if (url == null) continue;
            if (i == row) index = items.size();
            items.add(new MediaItem.Builder().setUri(url).setMediaId(String.valueOf(i))
                    .setMediaMetadata(new MediaMetadata.Builder().setTitle(names.get(i)).build()).build());
            titles.add(names.get(i));
        }
        if (index < 0) return;
        service.playPlaylist(items, titles, index, source);
    }
}
