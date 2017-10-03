package com.jgm90.cloudmusic.activities;

import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Parcelable;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.support.v7.widget.SearchView;
import android.support.v7.widget.SwitchCompat;
import android.support.v7.widget.Toolbar;
import android.support.v7.widget.helper.ItemTouchHelper;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.RelativeLayout;
import android.widget.Toast;

import com.jgm90.cloudmusic.R;
import com.jgm90.cloudmusic.adapters.SongAdapter;
import com.jgm90.cloudmusic.data.PlaylistData;
import com.jgm90.cloudmusic.data.SongData;
import com.jgm90.cloudmusic.events.DownloadEvent;
import com.jgm90.cloudmusic.interfaces.DialogCaller;
import com.jgm90.cloudmusic.listeners.ItemTouchCallback;
import com.jgm90.cloudmusic.interfaces.OnStartDragListener;
import com.jgm90.cloudmusic.models.PlaylistModel;
import com.jgm90.cloudmusic.models.SongModel;
import com.jgm90.cloudmusic.tables.SongsTable;
import com.jgm90.cloudmusic.utils.Divider;
import com.jgm90.cloudmusic.utils.SharedUtils;
import com.jgm90.cloudmusic.widgets.VulgryMessageView;

import org.greenrobot.eventbus.EventBus;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import icepick.State;
import jp.wasabeef.recyclerview.animators.SlideInUpAnimator;

public class PlaylistDetailActivity extends BaseActivity implements DialogCaller, OnStartDragListener {

    public final static String LIST_STATE_KEY = "recycler_list_state";
    public final static String LIST_ARRAY = "recycler_list_model";

    @BindView(R.id.message_view)
    public VulgryMessageView message_view;
    @BindView(R.id.rv_playlist)
    public RecyclerView mRecyclerView;
    @BindView(R.id.rl_offline)
    public RelativeLayout offlineContainer;
    @BindView(R.id.sb_offline)
    public SwitchCompat switchOffline;
    @State
    public String search_query;
    Parcelable listState;
    private SongAdapter mAdapter;
    private List<SongModel> mModel;
    private RecyclerView.LayoutManager mLayoutManager;
    // unbinder
    private Unbinder unbinder;
    private SearchView searchView;
    private int id;

    private ItemTouchHelper itemTouchHelper;

    private SongData dao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_playlist_detail);
        ButterKnife.bind(this);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        dao = new SongData(this);
        mLayoutManager = new LinearLayoutManager(this);
        mRecyclerView.setLayoutManager(mLayoutManager);
        mRecyclerView.setHasFixedSize(true);
        mRecyclerView.addItemDecoration(new Divider(this));
        mRecyclerView.setItemAnimator(new SlideInUpAnimator());
        mRecyclerView.getItemAnimator().setAddDuration(SharedUtils.rv_anim_duration);
        mRecyclerView.setAdapter(null);
        mModel = new ArrayList<>();
        //setHasOptionsMenu(true);
        if (savedInstanceState != null) {
            listState = savedInstanceState.getParcelable(LIST_STATE_KEY);
            mModel = savedInstanceState.getParcelableArrayList(LIST_ARRAY);
            mAdapter = new SongAdapter(mModel, this, this, this);
            mRecyclerView.setAdapter(mAdapter);
            mAdapter.notifyDataSetChanged();
            setUpTouch();
        }
        Bundle extras = getIntent().getExtras();
        if (extras != null) {
            id = extras.getInt("PLAYLIST_ID");
            String name = extras.getString("PLAYLIST_NAME");
            int count = extras.getInt("PLAYLIST_COUNT");
            int offline = extras.getInt("PLAYLIST_OFFLINE");
            reload(id);
            setTitle(name);
            if (count == 0) {
                offlineContainer.setVisibility(View.GONE);
            } else {
                offlineContainer.setVisibility(View.VISIBLE);
            }
            if (offline == 1) {
                switchOffline.setChecked(true);
            } else {
                switchOffline.setChecked(false);
            }
        }
        switchOffline.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean b) {
                PlaylistData dao = new PlaylistData(getApplicationContext());
                PlaylistModel playlist = dao.getOne("playlist_id=" + id);
                if (b) {
                    playlist.setOffline(1);
                    dao.update(playlist);
                    downloadPlaylist();
                } else {
                    playlist.setOffline(0);
                    dao.update(playlist);
                }
            }
        });
    }

    private void downloadPlaylist() {
        File dir = getDir("Downloads", MODE_PRIVATE);
        List<SongModel> songs = dao.getAllFilter(SongsTable.COL_PLAYLIST_ID + "=" + id);
        if (songs.size() > 0) {
            for (int i=0; i<songs.size(); i++) {
                if (TextUtils.isEmpty(songs.get(i).getLocal_file())) {
                    String song_url = SharedUtils.server + "play/" + songs.get(i).getId() + "/320";
                    String pic_url = SharedUtils.server + "pic/" + songs.get(i).getPic_id();
                    String song_filename = songs.get(i).getId() + ".mp3";
                    String pic_filename = songs.get(i).getPic_id() + ".jpg";
                    EventBus.getDefault().postSticky(new DownloadEvent(dir.toString(), DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED, song_url, songs.get(i).getName(), song_filename));
                    EventBus.getDefault().postSticky(new DownloadEvent(dir.toString(), DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED, pic_url, songs.get(i).getName(), pic_filename));
                    songs.get(i).setLocal_file(dir.toString() + "/" + song_filename);
                    songs.get(i).setLocal_thumbnail(dir.toString() + "/" + pic_filename);
                    dao.update(songs.get(i));
                }
            }
        }
    }

    private void setUpTouch() {
        ItemTouchHelper.Callback callback = new ItemTouchCallback(mAdapter);
        itemTouchHelper = new ItemTouchHelper(callback);
        itemTouchHelper.attachToRecyclerView(mRecyclerView);
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        listState = mLayoutManager.onSaveInstanceState();
        outState.putParcelable(LIST_STATE_KEY, listState);
        outState.putParcelableArrayList(LIST_ARRAY, new ArrayList<>(mModel));
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listState != null) {
            mLayoutManager.onRestoreInstanceState(listState);
        }
    }

    public void reload(int id) {
        message_view.setVisibility(View.GONE);
        mModel.clear();
        mRecyclerView.setAdapter(null);
        getSongs(id);
    }

    public void getSongs(int id) {
        try {
            mModel = dao.getAllFilter(SongsTable.COL_PLAYLIST_ID + "=" + id);
            if (mModel.size() > 0) {
                mAdapter = new SongAdapter(mModel, this, this, this);
                mRecyclerView.setAdapter(mAdapter);
                mAdapter.notifyItemChanged(0);
                setUpTouch();
            } else {
                SharedUtils.showMessage(message_view, R.drawable.ic_info_black_24dp, R.string.no_songs);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                onBackPressed();
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onPositiveCall() {
        reload(id);
    }

    @Override
    public void onDrag(RecyclerView.ViewHolder viewHolder) {
        itemTouchHelper.startDrag(viewHolder);
    }
}
