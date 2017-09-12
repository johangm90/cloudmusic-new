package com.jgm90.cloudmusic.listeners;

import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import com.jgm90.cloudmusic.activities.NowPlayingActivity;

public class GestureListener extends GestureDetector.SimpleOnGestureListener {

    private static final int SWIPE_THRESHOLD = 100;
    private static final int SWIPE_VELOCITY_THRESHOLD = 100;
    private NowPlayingActivity activity;
    private View view;

    public GestureListener(NowPlayingActivity activity, View view) {
        this.activity = activity;
        this.view = view;
    }

    @Override
    public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
        boolean result = false;
        try {
            float diffY = e2.getY() - e1.getY();
            float diffX = e2.getX() - e1.getX();
            if (Math.abs(diffX) > Math.abs(diffY)) {
                if (Math.abs(diffX) > SWIPE_THRESHOLD && Math.abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {
                    if (diffX > 0) {
                        onSwipeRight();
                    } else {
                        onSwipeLeft();
                    }
                    result = true;
                }
            } else if (Math.abs(diffY) > SWIPE_THRESHOLD && Math.abs(velocityY) > SWIPE_VELOCITY_THRESHOLD) {
                if (diffY > 0) {
                    onSwipeBottom();
                } else {
                    onSwipeTop();
                }
                result = true;
            }
        } catch (Exception exception) {
            exception.printStackTrace();
        }
        return result;
    }

    public void onSwipeRight() {
        if (view.getId() == activity.header_view.getId()) {
            activity.skipToPrevious();
            //animateView();
        }
    }

    public void onSwipeLeft() {
        if (view.getId() == activity.header_view.getId()) {
            activity.skipToNext();
            //animateView();
        }
    }

    public void onSwipeTop() {
    }

    public void onSwipeBottom() {
        activity.supportFinishAfterTransition();
    }

    public void animateView() {
        view.animate().translationX(500).alpha(0).setDuration(300).start();
    }
}
