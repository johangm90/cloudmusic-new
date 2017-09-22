package com.jgm90.cloudmusic.activities;

import android.os.Bundle;
import android.os.Parcelable;
import android.support.v7.app.AppCompatActivity;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.support.v7.widget.SearchView;
import android.support.v7.widget.Toolbar;
import android.support.v7.widget.helper.ItemTouchHelper;
import android.view.MenuItem;
import android.view.View;

import com.jgm90.cloudmusic.R;
import com.jgm90.cloudmusic.adapters.SongAdapter;
import com.jgm90.cloudmusic.data.SongData;
import com.jgm90.cloudmusic.interfaces.DialogCaller;
import com.jgm90.cloudmusic.interfaces.ItemTouchCallback;
import com.jgm90.cloudmusic.interfaces.OnStartDragListener;
import com.jgm90.cloudmusic.models.SongModel;
import com.jgm90.cloudmusic.models.VideoModel;
import com.jgm90.cloudmusic.tables.SongsTable;
import com.jgm90.cloudmusic.utils.Divider;
import com.jgm90.cloudmusic.utils.SharedUtils;
import com.jgm90.cloudmusic.widgets.VulgryMessageView;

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
            reload(id);
            setTitle(name);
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
            SongData dao = new SongData(this);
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
