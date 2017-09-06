package com.jgm90.cloudmusic.adapters;

import android.content.Context;
import android.content.Intent;
import android.support.annotation.NonNull;
import android.support.v7.widget.PopupMenu;
import android.support.v7.widget.RecyclerView;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.afollestad.materialdialogs.DialogAction;
import com.afollestad.materialdialogs.MaterialDialog;
import com.jgm90.cloudmusic.R;
import com.jgm90.cloudmusic.activities.NowPlayingActivity;
import com.jgm90.cloudmusic.data.SongData;
import com.jgm90.cloudmusic.events.DownloadEvent;
import com.jgm90.cloudmusic.interfaces.DialogCaller;
import com.jgm90.cloudmusic.models.SongModel;
import com.jgm90.cloudmusic.utils.SharedUtils;

import org.greenrobot.eventbus.EventBus;

import java.util.List;

import butterknife.BindView;
import butterknife.ButterKnife;

public class SongAdapter extends RecyclerView.Adapter<SongAdapter.ViewHolder> {

    private List<SongModel> model;
    private LayoutInflater inflater;
    private Context context;
    private SongData dao;
    private DialogCaller dialog_listener;

    public SongAdapter(List<SongModel> model, Context context, DialogCaller listener) {
        inflater = LayoutInflater.from(context);
        this.model = model;
        this.context = context;
        this.dao = new SongData(context);
        this.dialog_listener = listener;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = inflater.inflate(R.layout.row_search, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        holder.bind(model.get(position));
    }

    @Override
    public int getItemCount() {
        return model.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder implements View.OnClickListener {

        @BindView(R.id.lbl_title)
        public TextView lbl_title;
        @BindView(R.id.lbl_subtitle)
        public TextView lbl_subtitle;
        @BindView(R.id.btn_menu)
        public ImageView btn_menu;
        private MaterialDialog dialog, loader;
        private LinearLayout dialogLayout;

        public ViewHolder(View itemView) {
            super(itemView);
            ButterKnife.bind(this, itemView);
            itemView.setOnClickListener(this);
            btn_menu.setOnClickListener(this);
        }

        public void bind(SongModel item) {
            lbl_title.setText(item.getName());
            lbl_subtitle.setText(TextUtils.join(",", item.getArtist()));
        }

        @Override
        public void onClick(View v) {
            final SongModel song = model.get(getAdapterPosition());
            if (v.getId() == btn_menu.getId()) {
                PopupMenu popup = new PopupMenu(v.getContext(), v);
                popup.inflate(R.menu.menu_playlist_item);
                popup.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
                    @Override
                    public boolean onMenuItemClick(MenuItem item) {
                        SongModel video = model.get(getAdapterPosition());
                        String url = SharedUtils.server + "play/" + song.getId() + "/320";
                        String filename;
                        filename = song.getName() + ".mp3";
                        filename = filename.replaceAll("\\\\|>|<|\"|\\||\\*|\\?|%|:|#|/", "");
                        switch (item.getItemId()) {
                            case R.id.playlist_item_descargar:
                                EventBus.getDefault().postSticky(new DownloadEvent(url, song.getName(), filename));
                                return true;
                            case R.id.playlist_item_eliminar:
                                delete(video);
                                return true;
                        }
                        return true;
                    }
                });
                popup.show();
            } else {
                Intent intent = new Intent(context, NowPlayingActivity.class);
                intent.putExtra("SONG_INDEX", getAdapterPosition());
                NowPlayingActivity.audioList = model;
                context.startActivity(intent);
            }
        }

        public void delete(final SongModel obj) {
            new MaterialDialog.Builder(context)
                    .title("Eliminar")
                    .content("¿Desea eliminar este item de la lista de reproducción?")
                    .cancelable(false)
                    .positiveText("SI")
                    .onPositive(new MaterialDialog.SingleButtonCallback() {
                        @Override
                        public void onClick(@NonNull MaterialDialog dialog, @NonNull DialogAction which) {
                            dao.delete(obj);
                            dialog_listener.onPositiveCall();
                        }
                    })
                    .negativeText("NO")
                    .show();
        }
    }
}
