package com.jgm90.cloudmusic.activities;

import android.Manifest;
import android.annotation.TargetApi;
import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.res.Resources;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.support.annotation.NonNull;
import android.support.design.widget.NavigationView;
import android.support.design.widget.Snackbar;
import android.support.v4.app.FragmentTransaction;
import android.support.v4.view.GravityCompat;
import android.support.v4.widget.DrawerLayout;
import android.support.v7.app.ActionBarDrawerToggle;
import android.support.v7.app.AlertDialog;
import android.support.v7.widget.Toolbar;
import android.text.Html;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import com.afollestad.materialdialogs.DialogAction;
import com.afollestad.materialdialogs.MaterialDialog;
import com.jgm90.cloudmusic.R;
import com.jgm90.cloudmusic.events.DownloadEvent;
import com.jgm90.cloudmusic.fragments.PlaylistFragment;
import com.jgm90.cloudmusic.fragments.SearchFragment;
import com.jgm90.cloudmusic.interfaces.RestInterface;
import com.jgm90.cloudmusic.models.UpdateModel;
import com.jgm90.cloudmusic.utils.Downloader;
import com.jgm90.cloudmusic.utils.RestClient;
import com.jgm90.cloudmusic.utils.SharedUtils;
import com.karumi.dexter.Dexter;
import com.karumi.dexter.PermissionToken;
import com.karumi.dexter.listener.PermissionDeniedResponse;
import com.karumi.dexter.listener.PermissionGrantedResponse;
import com.karumi.dexter.listener.PermissionRequest;
import com.karumi.dexter.listener.single.PermissionListener;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import butterknife.ButterKnife;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends BaseActivity
        implements NavigationView.OnNavigationItemSelectedListener {

    private final String SF_TAG = "sf_tag";
    private final String PL_TAG = "pl_tag";
    private SearchFragment searchFragment;
    private PlaylistFragment playlistFragment;
    private PackageInfo packageInfo;

    private boolean permissionsGranted;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.AppTheme_NoActionBar);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        DrawerLayout drawer = findViewById(R.id.drawer_layout);
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawer, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        drawer.setDrawerListener(toggle);
        toggle.syncState();
        NavigationView navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this);
        try {
            View headerView = navigationView.inflateHeaderView(R.layout.nav_header_main);
            TextView lbl_version = headerView.findViewById(R.id.lbl_version);
            packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            lbl_version.setText("v" + packageInfo.versionName + " (Beta)");
        } catch (Exception e) {
            e.printStackTrace();
        }
        ButterKnife.bind(this);
        if (savedInstanceState == null) {
            searchFragment = new SearchFragment();
            playlistFragment = new PlaylistFragment();
        } else {
            searchFragment = (SearchFragment) getSupportFragmentManager().findFragmentByTag(SF_TAG);
            if (searchFragment == null) {
                searchFragment = new SearchFragment();
            }
            playlistFragment = (PlaylistFragment) getSupportFragmentManager().findFragmentByTag(PL_TAG);
            if (playlistFragment == null) {
                playlistFragment = new PlaylistFragment();
            }
        }
        EventBus.getDefault().register(this);
        checkForUpdate();
        showChangelog();
    }

    public void checkForUpdate() {
        try {
            RestInterface api = RestClient.build(SharedUtils.server);
            Call<UpdateModel> call = api.checkUpdate();
            call.enqueue(new Callback<UpdateModel>() {
                @Override
                public void onResponse(Call<UpdateModel> call, Response<UpdateModel> response) {
                    if (response.isSuccessful()) {
                        if (response.body() != null) {
                            String version = response.body().getVersion();
                            final String url = response.body().getDownload_url();
                            String date = response.body().getPublished_at();
                            Double local_version = Double.parseDouble(packageInfo.versionName);
                            Double online_version = Double.parseDouble(version);
                            if (online_version > local_version) {
                                new MaterialDialog.Builder(MainActivity.this)
                                        .title("Update available")
                                        .content("Version: " + version + "\nPublished at: " + date)
                                        .cancelable(false)
                                        .positiveText("Descargar")
                                        .onPositive(new MaterialDialog.SingleButtonCallback() {
                                            @Override
                                            public void onClick(@NonNull MaterialDialog dialog, @NonNull DialogAction which) {
                                                Uri uri = Uri.parse(url);
                                                Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                                                startActivity(intent);
                                            }
                                        })
                                        .negativeText("Cancelar")
                                        .show();
                            }
                        }
                    } else {
                        Log.e("App", "Resppnse error");
                    }
                }

                @Override
                public void onFailure(Call<UpdateModel> call, Throwable t) {
                    Log.e("App", "Server error");
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void showChangelog() {
        if (!SharedUtils.get_version(this).equals(packageInfo.versionName)) {
            new MaterialDialog.Builder(this)
                    .title("Changelog")
                    .content(Html.fromHtml(getString(R.string.changelog)))
                    .cancelable(false)
                    .positiveText("Cerrar")
                    .onPositive(new MaterialDialog.SingleButtonCallback() {
                        @Override
                        public void onClick(@NonNull MaterialDialog dialog, @NonNull DialogAction which) {
                            SharedUtils.set_version(MainActivity.this, packageInfo.versionName);
                        }
                    })
                    .contentLineSpacing(1.6f)
                    .show();
        }
    }

    @Override
    public void onBackPressed() {
        DrawerLayout drawer = (DrawerLayout) findViewById(R.id.drawer_layout);
        if (drawer.isDrawerOpen(GravityCompat.START)) {
            drawer.closeDrawer(GravityCompat.START);
        } else {
            moveTaskToBack(true);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        EventBus.getDefault().unregister(this);
        if (isChangingConfigurations()) {
            Log.i("App", "Main Activity is changing configurations");
        } else {
            player_service.stopSelf();
        }
    }

    @Override
    public boolean onNavigationItemSelected(MenuItem item) {
        int unicode = 0x2764;
        String emoji = getEmojiByUnicode(unicode);
        int id = item.getItemId();
        if (id == R.id.nav_buscar) {
            showSearchFragment();
        } else if (id == R.id.nav_playlists) {
            showPlaylistFragment();
        } else if (id == R.id.nav_about) {
            new MaterialDialog.Builder(this)
                    .title(R.string.about)
                    .positiveText("Cerrar")
                    .content(Html.fromHtml("<b>Cloud Music</b>, made with "+ emoji +" by <br/><b>Johan</b> to <b>Yessy</b>."))
                    .contentLineSpacing(1.6f)
                    .show();
        }
        DrawerLayout drawer = (DrawerLayout) findViewById(R.id.drawer_layout);
        drawer.closeDrawer(GravityCompat.START);
        return true;
    }

    public String getEmojiByUnicode(int unicode){
        return new String(Character.toChars(unicode));
    }

    private void showSearchFragment() {
        FragmentTransaction ft = getSupportFragmentManager().beginTransaction();
        if (searchFragment.isAdded()) {
            ft.show(searchFragment);
        } else {
            ft.add(R.id.container_body, searchFragment, SF_TAG);
        }
        if (playlistFragment.isAdded()) {
            ft.hide(playlistFragment);
        }
        ft.commit();
    }

    private void showPlaylistFragment() {
        FragmentTransaction ft = getSupportFragmentManager().beginTransaction();
        if (playlistFragment.isAdded()) {
            ft.show(playlistFragment);
        } else {
            ft.add(R.id.container_body, playlistFragment, PL_TAG);
        }
        if (searchFragment.isAdded()) {
            ft.hide(searchFragment);
        }
        ft.commit();
    }

    @Subscribe(threadMode = ThreadMode.MAIN, sticky = true)
    public void download(DownloadEvent event) {
        if (checkPermissions(this)) {
            Downloader dw = new Downloader();
            dw.download(event.destination, event.visibility, event.url, event.name, event.filename, MainActivity.this);
        }
    }

    public boolean checkPermissions(Activity context) {
        Log.i("App", "Attempt to download");
        Dexter.withActivity(context)
                .withPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                .withListener(new PermissionListener() {
                    @Override
                    public void onPermissionGranted(PermissionGrantedResponse response) {
                        permissionsGranted = true;
                    }

                    @Override
                    public void onPermissionDenied(PermissionDeniedResponse response) {
                        showPermissionDenied(response.isPermanentlyDenied());
                        permissionsGranted = false;
                    }

                    @Override
                    public void onPermissionRationaleShouldBeShown(PermissionRequest permission, PermissionToken token) {
                        showPermissionRationale(token);
                        permissionsGranted = false;
                    }
                }).check();
        return permissionsGranted;
    }

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR1)
    public void showPermissionRationale(final PermissionToken token) {
        new AlertDialog.Builder(this).setTitle("Cloud Music")
                .setMessage("SDCard Persmission is requited to save downloads")
                .setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                        token.cancelPermissionRequest();
                    }
                })
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                        token.continuePermissionRequest();
                    }
                })
                .setOnDismissListener(new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface dialog) {
                        token.cancelPermissionRequest();
                    }
                })
                .show();
    }

    public void showPermissionDenied(boolean isPermanentlyDenied) {
        if (isPermanentlyDenied) {
            Snackbar snackbar = Snackbar.make(findViewById(R.id.content), "Enable SDCard Permission", Snackbar.LENGTH_SHORT);
            snackbar.setAction("OK", new goToPermissionsPage());
            snackbar.show();
        } else {
            Log.w("App", "Permission DENIED");
        }
    }

    private class goToPermissionsPage implements View.OnClickListener {

        @Override
        public void onClick(View v) {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            intent.addCategory(Intent.CATEGORY_DEFAULT);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        }
    }
}
