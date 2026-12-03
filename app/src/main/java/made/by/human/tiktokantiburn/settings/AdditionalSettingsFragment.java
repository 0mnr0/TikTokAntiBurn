package made.by.human.tiktokantiburn.settings;

import static made.by.human.tiktokantiburn.R.string.ThankYou;

import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;
import com.google.firebase.crashlytics.FirebaseCrashlytics;
import com.google.firebase.perf.FirebasePerformance;

import made.by.human.tiktokantiburn.LogSystem;
import made.by.human.tiktokantiburn.R;

public class AdditionalSettingsFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings_additional, container, false);
    }

    TextView afkTimerValues;
    ConstraintLayout afkTimerBarView;
    private void UpdateAfkTimerTitles(boolean timerEnabled, int value) {
        afkTimerValues.setText(getString(R.string.LockTimerTitle_Format, getString(R.string.LockTimerTitle), value));
        UpdateAfkTimerView(timerEnabled);
    }
    private void UpdateAfkTimerView(boolean timerEnabled) {
        afkTimerBarView.setVisibility(timerEnabled ? View.VISIBLE : View.GONE);
    }


    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        final Context ctx = requireContext();


        MaterialSwitch EnableLogging = view.findViewById(R.id.EnableLogging);
        EnableLogging.setChecked(Settings.Service.getBool(ctx, ".enable_logging", false));
        EnableLogging.setOnCheckedChangeListener(((buttonView, isChecked) -> {
            Settings.Service.setBool(ctx, ".enable_logging", isChecked);
            if (!isChecked) {
                LogSystem.getInstance().clear();
            }
        }));

        MaterialSwitch Compatibility_MODE = view.findViewById(R.id.Compatibility_MODE);
        Compatibility_MODE.setChecked(Settings.Service.getBool(ctx, "Compatibility_MODE", false));
        Compatibility_MODE.setOnCheckedChangeListener(((buttonView, isChecked) -> {
            Settings.Service.setBool(ctx, "Compatibility_MODE", isChecked);
        }));


        MaterialSwitch FullScreenAPISwitch = view.findViewById(R.id.FullScreenAPISwitch);
        FullScreenAPISwitch.setChecked(Settings.Service.getBool(ctx, "FullScreenAPISwitch", false));
        FullScreenAPISwitch.setOnCheckedChangeListener(((buttonView, isChecked) -> {
            Settings.Service.setBool(ctx, "FullScreenAPISwitch", isChecked);
        }));

        MaterialSwitch ToggleBlocksButtonSwitch = view.findViewById(R.id.ToggleBlocksButtonSwitch);
        ConstraintLayout toggleBlocksSnapContainer = view.findViewById(R.id.ToggleBlocksSnapContainer);
        MaterialSwitch ToggleBlocksSnapSwitch = view.findViewById(R.id.ToggleBlocksSnapSwitch);
        ConstraintLayout toggleBlocksAutoShowContainer = view.findViewById(R.id.ToggleBlocksAutoShowContainer);
        MaterialSwitch ToggleBlocksAutoShowSwitch = view.findViewById(R.id.ToggleBlocksAutoShowSwitch);
        ConstraintLayout toggleBlocksHideDurationContainer = view.findViewById(R.id.ToggleBlocksHideDurationContainer);
        TextView toggleBlocksHideDurationTitle = view.findViewById(R.id.ToggleBlocksHideDurationTitle);
        Slider toggleBlocksHideDurationSlider = view.findViewById(R.id.ToggleBlocksHideDurationSlider);

        boolean toggleButtonEnabled = Settings.Service.getBool(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_BUTTON, false);
        ToggleBlocksButtonSwitch.setChecked(toggleButtonEnabled);
        toggleBlocksSnapContainer.setVisibility(toggleButtonEnabled ? View.VISIBLE : View.GONE);
        toggleBlocksAutoShowContainer.setVisibility(toggleButtonEnabled ? View.VISIBLE : View.GONE);
        ToggleBlocksButtonSwitch.setOnCheckedChangeListener(((buttonView, isChecked) -> {
            Settings.Service.setBool(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_BUTTON, isChecked);
            toggleBlocksSnapContainer.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            toggleBlocksAutoShowContainer.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        }));

        ToggleBlocksSnapSwitch.setChecked(Settings.Service.getBool(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_SNAP_TO_EDGES, false));
        ToggleBlocksSnapSwitch.setOnCheckedChangeListener(((buttonView, isChecked) -> {
            Settings.Service.setBool(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_SNAP_TO_EDGES, isChecked);
        }));

        boolean autoShowEnabled = Settings.Service.getBool(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_AUTO_SHOW, false);
        ToggleBlocksAutoShowSwitch.setChecked(autoShowEnabled);
        toggleBlocksHideDurationContainer.setVisibility(autoShowEnabled ? View.VISIBLE : View.GONE);

        int savedHideDuration = Settings.Service.getInt(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_HIDE_DURATION, 60);
        int clampedDuration = Math.max(30, Math.min(300, savedHideDuration));
        int snappedDuration = 30 + Math.round((clampedDuration - 30) / 15f) * 15;
        toggleBlocksHideDurationSlider.setValue(snappedDuration);
        toggleBlocksHideDurationTitle.setText(getString(
                R.string.ToggleBlocksHideDurationTitle_Format,
                getString(R.string.ToggleBlocksHideDurationTitle),
                snappedDuration
        ));

        ToggleBlocksAutoShowSwitch.setOnCheckedChangeListener(((buttonView, isChecked) -> {
            Settings.Service.setBool(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_AUTO_SHOW, isChecked);
            toggleBlocksHideDurationContainer.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        }));

        toggleBlocksHideDurationSlider.addOnChangeListener((slider, value, fromUser) -> {
            int durationSec = Math.round(value);
            Settings.Service.setInt(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_HIDE_DURATION, durationSec);
            toggleBlocksHideDurationTitle.setText(getString(
                    R.string.ToggleBlocksHideDurationTitle_Format,
                    getString(R.string.ToggleBlocksHideDurationTitle),
                    durationSec
            ));
        });


        MaterialSwitch LockPhoneIfAfk = view.findViewById(R.id.LockPhoneIfAfk);
        LockPhoneIfAfk.setChecked(Settings.Service.getBool(ctx, "LockAfterAFKTime", false));
        LockPhoneIfAfk.setOnCheckedChangeListener(((buttonView, isChecked) -> {
            Settings.Service.setBool(ctx, "LockAfterAFKTime", isChecked);
            UpdateAfkTimerView(isChecked);
        }));




        afkTimerValues = view.findViewById(R.id.LockTimerTitle);
        afkTimerBarView = view.findViewById(R.id.AFKTimer);
        Slider AFKTimer = view.findViewById(R.id.LockTimerSlider);
        int startAfkTimer = Settings.Service.getInt(ctx, "LockTimer", 8);
        AFKTimer.setValue(startAfkTimer <= 0 ? 1 : startAfkTimer);
        UpdateAfkTimerTitles(LockPhoneIfAfk.isChecked(), startAfkTimer);

        AFKTimer.addOnChangeListener((slider, progress, fromUser) -> {
            int targetValue = (int) progress;
            if (targetValue <= 0) targetValue = 1; // на всякий случай
            Settings.Service.setInt(ctx, "LockTimer", targetValue);
            UpdateAfkTimerTitles(LockPhoneIfAfk.isChecked(), targetValue);
        });



        if (!(Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)) {
            FullScreenAPISwitch.setChecked(false);
            Settings.Service.setBool(ctx, "FullScreenAPISwitch", false);
            FullScreenAPISwitch.setEnabled(false);
            FullScreenAPISwitch.setAlpha(0.5f);

            TextView FullScreenDesc = view.findViewById(R.id.FullScreenAPIText);
            FullScreenDesc.setText(getString(R.string.Settings_ADD_FULLSCREEN_API_NotSupported));
        }



        MaterialSwitch GoogleHelpers = view.findViewById(R.id.GoogleHelpers);
        GoogleHelpers.setChecked(Settings.Iternal.getBool(ctx, "GoogleHelpers", true));
        GoogleHelpers.setOnCheckedChangeListener(((buttonView, isChecked) -> {
            if (isChecked) {
                Toast.makeText(ctx, getString(ThankYou), Toast.LENGTH_SHORT).show();
            }

            Settings.Iternal.setBool(ctx, "GoogleHelpers", isChecked);
            FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(isChecked);
            FirebasePerformance.getInstance().setPerformanceCollectionEnabled(isChecked);
        }));

    }
}