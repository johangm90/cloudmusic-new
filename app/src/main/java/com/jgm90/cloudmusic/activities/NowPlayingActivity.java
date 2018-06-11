package com.jgm90.cloudmusic.activities;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.support.animation.DynamicAnimation;
import android.support.animation.SpringAnimation;
import android.support.animation.SpringForce;
import android.support.design.widget.CoordinatorLayout;
import android.support.design.widget.FloatingActionButton;
import android.support.v4.content.ContextCompat;
import android.support.v4.view.ViewPager;
import android.support.v7.app.ActionBar;
import android.support.v7.graphics.Palette;
import android.support.v7.widget.Toolbar;
import android.text.TextUtils;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.Animation;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.animation.GlideAnimation;
import com.bumptech.glide.request.target.SimpleTarget;
import com.jgm90.cloudmusic.R;
import com.jgm90.cloudmusic.adapters.SlideAdapter;
import com.jgm90.cloudmusic.events.IsPlayingEvent;
import com.jgm90.cloudmusic.events.OnSourceChangeEvent;
import com.jgm90.cloudmusic.events.PlayPauseEvent;
import com.jgm90.cloudmusic.interfaces.RestInterface;
import com.jgm90.cloudmusic.models.LyricModel;
import com.jgm90.cloudmusic.models.SongModel;
import com.jgm90.cloudmusic.services.MediaPlayerService;
import com.jgm90.cloudmusic.utils.AnimationUtils;
import com.jgm90.cloudmusic.utils.LyricLine;
import com.jgm90.cloudmusic.utils.Lyrics;
import com.jgm90.cloudmusic.utils.RestClient;
import com.jgm90.cloudmusic.utils.SharedUtils;
import com.jgm90.cloudmusic.widgets.PlayPauseDrawable;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.List;

import app.minimize.com.seek_bar_compat.SeekBarCompat;
import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import icepick.State;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NowPlayingActivity extends BaseActivity {

    public static final String Broadcast_PLAY_NEW_AUDIO = "com.jgm90.cloudmusic.PlayNewAudio";
    public final static String SONG_OBJECT = "song_model";
    public final static String LYRICS_OBJECT = "lyrics_model";
    public static List<SongModel> audioList;
    // views
    //@BindView(R.id.album_art)
    //public GlideImageView albumart;
    @BindView(R.id.pager)
    ViewPager pager;
    @BindView(R.id.lyrics_view)
    public RelativeLayout lyricsView;
    @BindView(R.id.lbl_currect_line)
    public TextView lbl_current_line;
    @BindView(R.id.lbl_next_line)
    public TextView lbl_next_line;
    @BindView(R.id.song_title)
    public TextView songtitle;
    @BindView(R.id.song_artist)
    public TextView songartist;
    @BindView(R.id.song_progress)
    public SeekBarCompat mProgress;
    @BindView(R.id.song_elapsed_time)
    public TextView elapsedtime;
    @BindView(R.id.song_duration)
    public TextView songduration;
    @BindView(R.id.shuffle)
    public ImageView shuffle;
    @BindView(R.id.previous)
    public ImageView previous;
    @BindView(R.id.playpausefloating)
    public FloatingActionButton playPauseFloating;
    @BindView(R.id.next)
    public ImageView next;
    @BindView(R.id.repeat)
    public ImageView repeat;
    @BindView(R.id.headerViewA)
    public CoordinatorLayout header_view;
    public Call<List<SongModel>> song_call;
    public Call<LyricModel> lyrics_call;
    //seekbar
    public Runnable mUpdateProgress = new Runnable() {

        @Override
        public void run() {
            if (player_service != null && player_service.isPlaying() && mProgress != null) {
                songduration.setText(SharedUtils.makeShortTimeString(getApplicationContext(), player_service.duration() / 1000));
                mProgress.setMax((int) player_service.duration());
                long position = player_service.getPosition();
                mProgress.setProgress((int) position);
                //Log.i("Progress", String.valueOf(SharedUtils.makeShortTimeString(getApplicationContext(), getPosition / 1000)));
                if (elapsedtime != null && getApplicationContext() != null)
                    elapsedtime.setText(SharedUtils.makeShortTimeString(getApplicationContext(), position / 1000));
            }
            progress_handler.postDelayed(mUpdateProgress, 50);
        }
    };
    private SlideAdapter slideAdapter;
    @State
    public int song_index;
    private SongModel song;
    private PlayPauseDrawable playPauseDrawable = new PlayPauseDrawable();
    private LyricModel lyricModel;
    private List<LyricLine> lyrics;
    private int current_line;
    public Runnable mUpdateLyrics = new Runnable() {
        @Override
        public void run() {
            if (player_service.isPlaying() && lbl_current_line != null) {
                long position = player_service.getPosition();
                if (getApplicationContext() != null && position > 0 && lyrics != null) {
                    for (int i = 0; i < lyrics.size(); i++) {
                        int pos = (int) lyrics.get(i).getTime() * 1000;
                        if (pos <= position && current_line == 0) {
                            if (!lyrics.get(i).getLyric().equals("")) {
                                lbl_current_line.setText(lyrics.get(i).getLyric().replace("&apos;", "'"));
                                anim_lbl();
                            }
                            lbl_next_line.setText(lyrics.get(i + 1).getLyric().replace("&apos;", "'"));
                        }
                        if (pos <= position && i > current_line) {
                            if (!lyrics.get(i).getLyric().equals("")) {
                                lbl_current_line.setText(lyrics.get(i).getLyric().replace("&apos;", "'"));
                                anim_lbl();
                            }
                            current_line = i;
                            if (i + 1 < lyrics.size()) {
                                lbl_next_line.setText(lyrics.get(i + 1).getLyric().replace("&apos;", "'"));
                            } else {
                                lbl_next_line.setText("");
                            }
                        }
                    }
                }
            }
            lyrics_handler.postDelayed(mUpdateLyrics, 50);
        }
    };
    private Handler main_handler, progress_handler, lyrics_handler;
    //Binding this Client to the AudioPlayer Service
    private ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            // We've bound to LocalService, cast the IBinder and get LocalService instance
            MediaPlayerService.LocalBinder binder = (MediaPlayerService.LocalBinder) service;
            player_service = binder.getService();
            serviceBound = true;
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            serviceBound = false;
        }
    };
    private Runnable loadInfo = new Runnable() {
        @Override
        public void run() {
            getDetail(audioList.get(song_index).getId());
            getLyrics(audioList.get(song_index).getId());
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_now_playing);
        setupToolbar();
        ButterKnife.bind(this);
        /*albumart.setOnTouchListener(new SwipeTouchListener(this) {
            @Override
            public void onSwipeRight(float velocity) {
                skipToPrevious();
                anim_swipe(albumart, velocity);
            }

            @Override
            public void onSwipeLeft(float velocity) {
                skipToNext();
                anim_swipe(albumart, velocity);
            }
        });*/
        Bundle extras = getIntent().getExtras();
        main_handler = new Handler();
        progress_handler = new Handler();
        lyrics_handler = new Handler();
        if (SharedUtils.isMyServiceRunning(this, MediaPlayerService.class)) {
            Intent playerIntent = new Intent(this, MediaPlayerService.class);
            bindService(playerIntent, serviceConnection, Context.BIND_AUTO_CREATE);
        }
        supportPostponeEnterTransition();
        if (savedInstanceState != null) {
            song = savedInstanceState.getParcelable(SONG_OBJECT);
            lyricModel = savedInstanceState.getParcelable(LYRICS_OBJECT);
            if (song != null) {
                setDetails();
            } else {
                getDetail(audioList.get(song_index).getId());
            }
            if (lyricModel != null) {
                if (lyricModel.getLyric() != null) {
                    lyrics = Lyrics.parse(lyricModel.getLyric());
                    if (lyrics.size() > 0) {
                        lyrics_handler.postDelayed(mUpdateLyrics, 10);
                    } else {
                        lbl_current_line.setText("No lyrics found");
                        lbl_next_line.setText("");
                    }
                } else {
                    lbl_current_line.setText("No lyrics found");
                    lbl_next_line.setText("");
                }
            } else {
                getLyrics(audioList.get(song_index).getId());
            }
            lyricsView.setVisibility(View.VISIBLE);
        } else {
            if (extras != null) {
                song_index = extras.getInt("SONG_INDEX");
                playAudio();
                MediaPlayerService.audioList = audioList;
                MediaPlayerService.audioIndex = song_index;
                main_handler.post(loadInfo);
            } else {
                song_index = MediaPlayerService.audioIndex;
                song = MediaPlayerService.song;
                setDetails();
                getLyrics(audioList.get(song_index).getId());
            }
        }
        slideAdapter = new SlideAdapter(this, audioList);
        pager.setAdapter(slideAdapter);
        pager.setCurrentItem(song_index);
        pager.addOnPageChangeListener(new ViewPager.OnPageChangeListener() {
            @Override
            public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {

            }

            @Override
            public void onPageSelected(int position) {
                if (song_index > position) {
                    skipToPrevious();
                } else if (song_index < position) {
                    skipToNext();
                }
            }

            @Override
            public void onPageScrollStateChanged(int state) {

            }
        });
        EventBus.getDefault().removeStickyEvent(OnSourceChangeEvent.class);
        EventBus.getDefault().register(this);
        init();
    }

    public void setupToolbar() {
        Toolbar toolbar = (Toolbar) findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            final ActionBar ab = getSupportActionBar();
            if (ab != null) {
                ab.setDisplayHomeAsUpEnabled(true);
                ab.setTitle("");
            }
            toolbar.setNavigationIcon(R.drawable.ic_keyboard_arrow_down_24dp);
        }
    }

    public void init() {
        if (SharedUtils.getShuffle(this)) {
            shuffle.setAlpha(1f);
        } else {
            shuffle.setAlpha(0.4f);
        }
        switch (SharedUtils.getRepeatMode(this)) {
            case 0:
                repeat.setImageResource(R.drawable.ic_repeat_black_24dp);
                repeat.setAlpha(0.4f);
                break;
            case 1:
                repeat.setImageResource(R.drawable.ic_repeat_black_24dp);
                repeat.setAlpha(1f);
                break;
            case 2:
                repeat.setImageResource(R.drawable.ic_repeat_one_black_24dp);
                repeat.setAlpha(1f);
                break;
        }
    }

    private void anim_lbl() {
        Animation a = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.slide_up);
        a.reset();
        lbl_current_line.clearAnimation();
        lbl_current_line.startAnimation(a);
    }

    private void anim_swipe(View view, float velocity) {
        SpringAnimation animation = new SpringAnimation(view, DynamicAnimation.X);
        SpringForce force = new SpringForce();
        force.setFinalPosition(view.getX());
        force.setDampingRatio(SpringForce.DAMPING_RATIO_LOW_BOUNCY);
        force.setStiffness(SpringForce.STIFFNESS_LOW);
        animation.setSpring(force);
        animation.setStartVelocity(velocity);
        animation.start();
    }

    @OnClick(R.id.playpausefloating)
    public void playOrPause() {
        main_handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                player_service.eventPlayOrPause(new PlayPauseEvent("From Now Playing Activity"));
            }
        }, 250);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (song != null) {
            outState.putParcelable(SONG_OBJECT, song);
        } else {
            if (song_call != null) {
                song_call.cancel();
            }
        }
        if (lyricModel != null) {
            outState.putParcelable(LYRICS_OBJECT, lyricModel);
        } else {
            if (lyrics_call != null) {
                lyrics_call.cancel();
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        progress_handler.removeCallbacks(mUpdateProgress);
        lyrics_handler.removeCallbacks(mUpdateLyrics);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (player_service != null && player_service.isPlaying()) {
            progress_handler.post(mUpdateProgress);
        }
        if (lyricModel != null && lyricModel.getLyric() != null) {
            lyrics_handler.post(mUpdateLyrics);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (song_call != null) {
            song_call.cancel();
        }
        progress_handler.removeCallbacks(mUpdateProgress);
        lyrics_handler.removeCallbacks(mUpdateLyrics);
        EventBus.getDefault().unregister(this);
        unbindService(serviceConnection);
    }

    @Subscribe(threadMode = ThreadMode.MAIN, sticky = true)
    public void setIcon(IsPlayingEvent event) {
        if (event.isPlaying) {
            playPauseDrawable.transformToPause(true);
        } else {
            playPauseDrawable.transformToPlay(true);
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN, sticky = true)
    public void setInfo(OnSourceChangeEvent event) {
        Log.d("Event", event.message);
        resetLyricsView();
        song_index = player_service.current_index();
        main_handler.post(loadInfo);
    }

    private void resetLyricsView() {
        current_line = 0;
        lbl_current_line.setText("");
        lbl_next_line.setText("");
    }

    public void getDetail(String id) {
        song = audioList.get(song_index);
        if (song != null) {
            setDetails();
        }
    }

    public void getLyrics(String id) {
        song = audioList.get(song_index);
        if (!TextUtils.isEmpty(song.getLocal_lyric())) {
            lyricModel = new LyricModel(1, 1, song.getLocal_lyric(), 200);
            lyrics = Lyrics.parse(lyricModel.getLyric());
            if (lyrics != null && lyrics.size() > 0) {
                lyrics_handler.postDelayed(mUpdateLyrics, 10);
                lyricsView.setVisibility(View.VISIBLE);
            }
        } else {
            RestInterface api = RestClient.build(SharedUtils.server);
            lyrics_call = api.getLyrics(id);
            lyrics_call.enqueue(new Callback<LyricModel>() {
                @Override
                public void onResponse(Call<LyricModel> call, Response<LyricModel> response) {
                    if (response.isSuccessful()) {
                        lyricModel = response.body();
                        if (lyricModel.getLyric() != null) {
                            Log.i("Lyrics", lyricModel.getLyric());
                            lyrics = Lyrics.parse(lyricModel.getLyric());
                            lyrics_handler.postDelayed(mUpdateLyrics, 10);
                        } else {
                            lbl_current_line.setText("No lyrics found");
                            lbl_next_line.setText("");
                        }
                        lyricsView.setVisibility(View.VISIBLE);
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

    Palette.Swatch getMostPopulousSwatch(Palette palette) {
        Palette.Swatch mostPopulous = null;
        if (palette != null) {
            for (Palette.Swatch swatch : palette.getSwatches()) {
                if (mostPopulous == null || swatch.getPopulation() > mostPopulous.getPopulation()) {
                    mostPopulous = swatch;
                }
            }
        }
        return mostPopulous;
    }

    private void setUpBackgroundColor(CoordinatorLayout fl, Palette palette) {
        Palette.Swatch swatch = getMostPopulousSwatch(palette);
        if (swatch != null) {
            int startColor = ContextCompat.getColor(fl.getContext(), R.color.grey_800);
            int endColor = swatch.getRgb();
            AnimationUtils.animColorChange(fl, startColor, endColor);
        }
    }

    public void setDetails() {
        song = audioList.get(song_index);
        String picUrl;
        if (!TextUtils.isEmpty(song.getLocal_thumbnail())) {
            picUrl = song.getLocal_thumbnail();
        } else {
            picUrl = SharedUtils.server + "pic/" + song.getPic_id();
        }
        /*albumart.setImageUrl(picUrl, new GlideImageView.LoadListener() {
            @Override
            public void onImageLoaded(GlideImageView imageView) {
                scheduleStartPostponedTransition(imageView);
            }
        });*/
        if (SharedUtils.getShuffle(this)) {
            pager.setCurrentItem(song_index, false);
        } else {
            pager.setCurrentItem(song_index);
        }
        scheduleStartPostponedTransition(pager);
        Glide.with(getApplicationContext())
                .load(picUrl)
                .asBitmap()
                .into(new SimpleTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(Bitmap resource, GlideAnimation<? super Bitmap> glideAnimation) {
                        Palette.from(resource).generate(new Palette.PaletteAsyncListener() {
                            public void onGenerated(Palette palette) {
                                setUpBackgroundColor(header_view, palette);

                            }
                        });
                    }
                });
        songtitle.setText(song.getName());
        songtitle.setSelected(true);
        songartist.setText(TextUtils.join(", ", song.getArtist()));
        if (playPauseFloating != null) {
            //playPauseDrawable.setColorFilter(SharedUtils.getBlackWhiteColor(accentColor), PorterDuff.Mode.MULTIPLY);
            playPauseFloating.setImageDrawable(playPauseDrawable);
            //if (player_service.isPlaying())
            playPauseDrawable.transformToPause(false);
            //else playPauseDrawable.transformToPlay(false);
        }
        if (songduration != null && getApplicationContext() != null) {
            if (player_service != null && player_service.isPlaying()) {
                songduration.setText(SharedUtils.makeShortTimeString(getApplicationContext(), player_service.duration() / 1000));
            }
        }
        if (mProgress != null) {
            if (player_service != null && player_service.isPlaying()) {
                mProgress.setMax((int) player_service.duration());
            }
            if (mUpdateProgress != null) {
                progress_handler.removeCallbacks(mUpdateProgress);
            }
            progress_handler.postDelayed(mUpdateProgress, 10);
        }
        setSeekBarListener();
    }

    @OnClick(R.id.previous)
    public void skipToPrevious() {
        main_handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                player_service.skipToPrevious();
                song_index = player_service.current_index();
                main_handler.postDelayed(loadInfo, 10);
            }
        }, 200);
    }

    @OnClick(R.id.next)
    public void skipToNext() {
        main_handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                player_service.skipToNext();
                song_index = player_service.current_index();
                main_handler.postDelayed(loadInfo, 10);
            }
        }, 200);
    }

    @OnClick(R.id.shuffle)
    public void setShuffle() {
        if (SharedUtils.getShuffle(this)) {
            shuffle.setAlpha(0.4f);
            SharedUtils.setShuffle(this, false);
        } else {
            shuffle.setAlpha(1f);
            SharedUtils.setShuffle(this, true);
        }
    }

    @OnClick(R.id.repeat)
    public void setRepeatMode() {
        switch (SharedUtils.getRepeatMode(this)) {
            case 0:
                repeat.setImageResource(R.drawable.ic_repeat_black_24dp);
                repeat.setAlpha(1f);
                SharedUtils.setRepeatMode(this, 1);
                player_service.setLoop(false);
                break;
            case 1:
                repeat.setImageResource(R.drawable.ic_repeat_one_black_24dp);
                repeat.setAlpha(1f);
                SharedUtils.setRepeatMode(this, 2);
                player_service.setLoop(true);
                break;
            case 2:
                repeat.setImageResource(R.drawable.ic_repeat_black_24dp);
                repeat.setAlpha(0.4f);
                SharedUtils.setRepeatMode(this, 0);
                player_service.setLoop(false);
                break;
        }
    }

    private void setSeekBarListener() {
        if (mProgress != null)
            mProgress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int i, boolean b) {
                    if (b) {
                        resetLyricsView();
                        player_service.seek(i);
                    }
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                }
            });
    }

    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        serviceBound = savedInstanceState.getBoolean("serviceStatus");
    }

    @Override
    protected void onServiceAttached(MediaPlayerService service) {
        super.onServiceAttached(service);
        serviceBound = true;
    }

    private void playAudio() {
        if (!serviceBound) {
            startService(new Intent(this, MediaPlayerService.class));
        } else {
            Intent broadcastIntent = new Intent(Broadcast_PLAY_NEW_AUDIO);
            sendBroadcast(broadcastIntent);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            supportFinishAfterTransition();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void scheduleStartPostponedTransition(final View sharedElement) {
        sharedElement.getViewTreeObserver().addOnPreDrawListener(
                new ViewTreeObserver.OnPreDrawListener() {
                    @Override
                    public boolean onPreDraw() {
                        sharedElement.getViewTreeObserver().removeOnPreDrawListener(this);
                        supportStartPostponedEnterTransition();
                        return true;
                    }
                }
        );
    }
}
