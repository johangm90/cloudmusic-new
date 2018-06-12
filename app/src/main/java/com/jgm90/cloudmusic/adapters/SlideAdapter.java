package com.jgm90.cloudmusic.adapters;

import android.content.Context;
import android.support.annotation.NonNull;
import android.support.v4.view.PagerAdapter;
import android.support.v7.widget.AppCompatImageView;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import com.jgm90.cloudmusic.GlideApp;
import com.jgm90.cloudmusic.R;
import com.jgm90.cloudmusic.interfaces.RestInterface;
import com.jgm90.cloudmusic.models.LyricModel;
import com.jgm90.cloudmusic.models.SongModel;
import com.jgm90.cloudmusic.utils.LyricLine;
import com.jgm90.cloudmusic.utils.Lyrics;
import com.jgm90.cloudmusic.utils.RestClient;
import com.jgm90.cloudmusic.utils.SharedUtils;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SlideAdapter extends PagerAdapter {

    private Context context;
    private LayoutInflater inflater;
    private List<SongModel> items;

    private SongModel song;
    private LyricModel lyricModel;
    private List<LyricLine> lyrics;

    private RelativeLayout lyricsView;
    private TextView currentLine;
    private TextView nextLine;

    public SlideAdapter(Context context, List<SongModel> items) {
        this.context = context;
        this.items = items;
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public boolean isViewFromObject(@NonNull View view, @NonNull Object object) {
        return (view == object);
    }

    @Override
    public void setPrimaryItem(@NonNull ViewGroup container, int position, @NonNull Object object) {
        lyricsView = container.findViewById(R.id.lyrics_view);
        currentLine = container.findViewById(R.id.lbl_currect_line);
        nextLine = container.findViewById(R.id.lbl_next_line);
        if (lyricsView != null) {
            //getLyrics();
        }
        Log.d("Slide", String.valueOf(position));
        super.setPrimaryItem(container, position, object);
    }

    public void getLyrics() {
        if (!TextUtils.isEmpty(song.getLocal_lyric())) {
            lyricModel = new LyricModel(1, 1, song.getLocal_lyric(), 200);
            lyrics = Lyrics.parse(lyricModel.getLyric());
            if (lyrics != null && lyrics.size() > 0) {
                lyricsView.setVisibility(View.VISIBLE);
                //lyrics_handler.postDelayed(mUpdateLyrics, 10);
            }
        } else {
            RestInterface api = RestClient.build(SharedUtils.server);
            Call<LyricModel> lyrics_call = api.getLyrics(song.getId());
            lyrics_call.enqueue(new Callback<LyricModel>() {
                @Override
                public void onResponse(Call<LyricModel> call, Response<LyricModel> response) {
                    if (response.isSuccessful()) {
                        lyricModel = response.body();
                        if (lyricModel != null && !TextUtils.isEmpty(lyricModel.getLyric())) {
                            Log.i("Lyrics", "SI - " + song.getName());
                            lyrics = Lyrics.parse(lyricModel.getLyric());
                            //lyrics_handler.postDelayed(mUpdateLyrics, 10);
                        } else {
                            //lbl_current_line.setText("No lyrics found");
                            //lbl_next_line.setText("");
                            Log.i("Lyrics", "NO - " + song.getName());
                        }
                        //lyricsView.setVisibility(View.VISIBLE);
                    } else {
                        //RestClient.getErrorMessage(NowPlayingActivity.this, response.message());
                        Log.e("App", "Bad response");
                    }
                }

                @Override
                public void onFailure(Call<LyricModel> call, Throwable t) {
                    //RestClient.getErrorMessage(NowPlayingActivity.this, t.getMessage());
                    Log.e("App", "Fail to get lyrics");
                }
            });
        }
    }

    @NonNull
    @Override
    public Object instantiateItem(@NonNull ViewGroup container, int position) {
        inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        View view = inflater.inflate(R.layout.slide, container, false);
        AppCompatImageView albumArt = view.findViewById(R.id.album_art);
        albumArt.setImageResource(R.drawable.default_cover);
        String picUrl;
        song = items.get(position);
        if (!TextUtils.isEmpty(song.getLocal_thumbnail())) {
            picUrl = song.getLocal_thumbnail();
        } else {
            picUrl = SharedUtils.server + "pic/" + song.getPic_id();
        }
        GlideApp
                .with(context)
                .load(picUrl)
                .centerCrop()
                .placeholder(R.drawable.default_cover)
                .into(albumArt);
        container.addView(view);
        return view;
    }

    @Override
    public void destroyItem(@NonNull ViewGroup container, int position, @NonNull Object object) {
        container.removeView((FrameLayout) object);
    }
}
