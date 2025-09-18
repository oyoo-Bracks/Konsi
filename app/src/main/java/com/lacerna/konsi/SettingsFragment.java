package com.lacerna.konsi; // Adjust to your package name

import android.os.Bundle;
import android.widget.Toast;

import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.Preference;
import androidx.preference.SeekBarPreference;
import androidx.preference.SwitchPreferenceCompat;

public class SettingsFragment extends PreferenceFragmentCompat {

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        // Load the preferences from an XML resource
        setPreferencesFromResource(R.xml.root_preferences, rootKey);

        // Optional: Add listeners to handle preference changes
        // For the Notification Toggle:
        SwitchPreferenceCompat notificationsEnabledPref = findPreference("notifications_enabled");
        if (notificationsEnabledPref != null) {
            notificationsEnabledPref.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newValue) {
                    boolean isEnabled = (boolean) newValue;
                    if (isEnabled) {
                        Toast.makeText(getContext(), "Notifications Enabled", Toast.LENGTH_SHORT).show();
                        // Here you might enable actual notification channels or services
                    } else {
                        Toast.makeText(getContext(), "Notifications Disabled", Toast.LENGTH_SHORT).show();
                        // Here you might disable actual notification channels or services
                    }
                    return true; // Return true to allow the preference to be saved
                }
            });
        }

        // For the Notification Volume:
        SeekBarPreference notificationVolumePref = findPreference("notification_volume");
        if (notificationVolumePref != null) {
            notificationVolumePref.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newValue) {
                    int volume = (int) newValue;
                    Toast.makeText(getContext(), "Notification Volume: " + volume, Toast.LENGTH_SHORT).show();
                    // Here you would integrate with your app's actual sound/notification management
                    // For example, if you control media volume for app sounds:
                    // AudioManager audioManager = (AudioManager) getContext().getSystemService(Context.AUDIO_SERVICE);
                    // if (audioManager != null) {
                    //     int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION);
                    //     int adjustedVolume = (int) (volume / 100.0 * maxVolume);
                    //     audioManager.setStreamVolume(AudioManager.STREAM_NOTIFICATION, adjustedVolume, 0);
                    // }
                    return true; // Return true to allow the preference to be saved
                }
            });
        }
    }

    // Optional: Override methods for lifecycle, toolbar title, etc.
    @Override
    public void onResume() {
        super.onResume();
        if (getActivity() != null) {
            getActivity().setTitle("Settings");
        }
    }
}