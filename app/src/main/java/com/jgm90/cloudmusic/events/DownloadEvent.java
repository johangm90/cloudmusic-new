package com.jgm90.cloudmusic.events;

public class DownloadEvent {

    public final String url;
    public final String name;
    public final String filename;

    public DownloadEvent(String url, String name, String filename) {
        this.url = url;
        this.name = name;
        this.filename = filename;
    }
}
