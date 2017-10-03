package com.jgm90.cloudmusic.utils;

import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.util.Log;
import android.widget.Toast;

public class Downloader {

    private String destination;
    private int visibility;
    private String url;
    private String name;
    private String filename;
    private Context context;

    public void download(String destination, int visibility, String link, String name, String filename, Context context) {
        this.destination = destination;
        this.visibility = visibility;
        this.url = link;
        this.name = name;
        this.filename = filename;
        this.context = context;
        perform_download();
    }

    public void perform_download() {
        Log.i("Url", url);
        try {
            Toast.makeText(context, "Downloading", Toast.LENGTH_LONG).show();
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            request.setDescription("Cloud Music");
            request.setTitle(name);
            request.allowScanningByMediaScanner();
            request.setDestinationInExternalPublicDir(destination, filename);
            request.setNotificationVisibility(visibility);
            DownloadManager manager = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
            manager.enqueue(request);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
