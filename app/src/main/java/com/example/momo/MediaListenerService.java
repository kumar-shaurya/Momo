package com.example.momo;

import android.app.Notification;
import android.content.Intent;
import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class MediaListenerService extends NotificationListenerService {

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        updateMediaInfo(sbn);
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        Notification notification = sbn.getNotification();
        if (notification.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) {
            // Send empty state when the notification is swiped away
            Intent intent = new Intent("com.example.momo.UPDATE_MUSIC");
            intent.putExtra("title", "No music playing");
            intent.putExtra("artist", "");
            intent.putExtra("isPlaying", false);
            sendBroadcast(intent);
        }
    }

    private void updateMediaInfo(StatusBarNotification sbn) {
        Notification notification = sbn.getNotification();

        if (notification.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) {
            Bundle extras = notification.extras;

            CharSequence titleChars = extras.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence artistChars = extras.getCharSequence(Notification.EXTRA_TEXT);

            String title = titleChars != null ? titleChars.toString() : "Unknown Title";
            String artist = artistChars != null ? artistChars.toString() : "Unknown Artist";

            boolean isPlaying = false;

            // Extract the actual Playback State from the OS
            MediaSession.Token token = extras.getParcelable(Notification.EXTRA_MEDIA_SESSION);
            if (token != null) {
                MediaController controller = new MediaController(this, token);
                PlaybackState state = controller.getPlaybackState();
                if (state != null) {
                    isPlaying = state.getState() == PlaybackState.STATE_PLAYING;
                }
            }

            Intent intent = new Intent("com.example.momo.UPDATE_MUSIC");
            intent.putExtra("title", title);
            intent.putExtra("artist", artist);
            intent.putExtra("isPlaying", isPlaying); // Send state to HTML
            sendBroadcast(intent);
        }
    }
}