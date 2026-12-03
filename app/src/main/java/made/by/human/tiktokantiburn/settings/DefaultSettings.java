package made.by.human.tiktokantiburn.settings;

import static android.content.Context.MODE_PRIVATE;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

import made.by.human.tiktokantiburn.BlockInfo;

public class DefaultSettings {
    private static boolean isEmpty(Context context, String fileName) {
        SharedPreferences prefs = context.getSharedPreferences(fileName, MODE_PRIVATE);
        return prefs.getAll().isEmpty();
    }


    public static void Setup(Context ctx) {
        SetupService(ctx);
        SetupModule(ctx);
        SetupIternal(ctx);
    }


    private static void SetupService(Context ctx){
        if (!Settings.Service.contains(ctx, "TriggerPacketName")) {
            Settings.Service.setString(ctx, "TriggerPacketName", "com.zhiliaoapp.musically");
        }

        if (!Settings.Service.contains(ctx, "HideWhenKeyboardIsOpen")) {
            Settings.Service.setBool(ctx, "HideWhenKeyboardIsOpen", true);
        }

        if (!Settings.Service.contains(ctx, "HideOnTouch")) {
            Settings.Service.setBool(ctx, "HideOnTouch", true);
        }

        if (!Settings.Service.contains(ctx, "touchThroughMode")) {
            Settings.Service.setBool(ctx, "touchThroughMode", true);
        }

        if (!Settings.Service.contains(ctx, "ShowDefaultElement")) {
            Settings.Service.setBool(ctx, "ShowDefaultElement", true);
        }

        if (!Settings.Service.contains(ctx, Settings.Service.KEY_DEFAULT_VISIBILITY_TIMER)) {
            Settings.Service.setInt(
                    ctx,
                    Settings.Service.KEY_DEFAULT_VISIBILITY_TIMER,
                    BlockInfo.DEFAULT_HIDE_TIME
            );
        }


        if (!Settings.Service.contains(ctx, "DefaultElementHeight")) {
            int screenHeight = ctx.getResources().getDisplayMetrics().heightPixels;
            int savedValue = (int) (screenHeight * 0.09);
            savedValue = (savedValue + 40) / 2;
            Settings.Service.setInt(ctx, "DefaultElementHeight", savedValue);
        }


        // -- Additional --


        if (!Settings.Service.contains(ctx, ".enable_logging")) {
            Settings.Service.setBool(ctx, ".enable_logging", true);
        }

        if (!Settings.Service.contains(ctx, "FullScreenAPISwitch")) {
            Settings.Service.setBool(ctx, "FullScreenAPISwitch", true);
        }

        if (!Settings.Service.contains(ctx, "Compatibility_MODE")) {
            Settings.Service.setBool(ctx, "Compatibility_MODE", false);
        }

        if (!Settings.Service.contains(ctx, "GoogleHelpers")) {
            Settings.Service.setBool(ctx, "GoogleHelpers", true);
        }

        if (!Settings.Service.contains(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_BUTTON)) {
            Settings.Service.setBool(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_BUTTON, false);
        }

        if (!Settings.Service.contains(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_SNAP_TO_EDGES)) {
            Settings.Service.setBool(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_SNAP_TO_EDGES, false);
        }

        if (!Settings.Service.contains(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_AUTO_SHOW)) {
            Settings.Service.setBool(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_AUTO_SHOW, false);
        }

        if (!Settings.Service.contains(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_HIDE_DURATION)) {
            Settings.Service.setInt(ctx, Settings.Service.KEY_TOGGLE_BLOCKS_HIDE_DURATION, 60);
        }
    }

    private static void SetupModule(Context ctx){
        if (!Settings.Module.contains(ctx, "isModuleEnabled")) {
            Settings.Module.setBool(ctx, "isModuleEnabled", true);
        }
    }

    private static void SetupIternal(Context ctx){
        if (!Settings.Iternal.contains(ctx, "GitVerseAPI")) {
            if (Locale.getDefault().getLanguage().equals("ru")) {
                Settings.Iternal.setBool(ctx, "GitVerseAPI", true);
            }
        }
    }
}
