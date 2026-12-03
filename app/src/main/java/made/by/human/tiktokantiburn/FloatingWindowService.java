package made.by.human.tiktokantiburn;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;
import android.view.Display;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.Toast;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import made.by.human.tiktokantiburn.settings.Settings;

public class FloatingWindowService extends Service {
    final int AnimationLength = 225;
    private WindowManager windowManager;
    private LayoutInflater inflater;
    private final List<View> floatingViews = new ArrayList<>();
    private final Map<View, Float> blockAlphas = new HashMap<>();
    private ImageView toggleButtonView;
    private ValueAnimator snapAnimator;
    private boolean blocksHidden = false;
    private boolean WindowsOpened = false;
    boolean useFullScreenAPI, touchThroughMode = true;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable autoShowBlocksRunnable = () -> {
        if (blocksHidden) {
            toggleBlocksVisibility();
        }
    };

    private WindowManager getTargetWindowManager() {
        MainAccessibilityService MAS = MainAccessibilityService.getInstance();
        if (MAS != null) {
            return (WindowManager) MAS.getSystemService(WINDOW_SERVICE);
        }
        return (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    private int getWindowType() {
        MainAccessibilityService MAS = MainAccessibilityService.getInstance();
        if (MAS != null) {
            return WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY;
        }
        return WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
    }



    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private WindowManager.LayoutParams createOverlayParams(int width, int height, int x, int y, boolean touchable) {
        int displayMode = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;

        if (useFullScreenAPI) {
            displayMode |= WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
            displayMode |= WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
            displayMode |= WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR;
        }

        if (!touchable) {
            displayMode |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        }

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                width,
                height,
                getWindowType(),
                displayMode,
                PixelFormat.TRANSLUCENT
        );
        if (useFullScreenAPI && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }

        params.gravity = Gravity.TOP | Gravity.START;
        params.x = x;
        params.y = y;
        return params;
    }

    @SuppressLint("InflateParams")
    public void CreateElement(int x, int y, int width, int height, long radius, float alpha, boolean canBeHidden, int hideTime) {
        View floatingView = inflater.inflate(R.layout.blockburn_quad, null);

        if (touchThroughMode) {
            floatingView.setClickable(false);
            floatingView.setFocusable(false);
        }

        WindowManager.LayoutParams params = createOverlayParams(width, height, x, y, !touchThroughMode);

        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(Color.BLACK);
        drawable.setCornerRadius(radius);
        floatingView.setBackground(drawable);


        floatingView.setAlpha(0f);
        floatingView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        windowManager.addView(floatingView, params);
        floatingViews.add(floatingView);
        blockAlphas.put(floatingView, alpha);
        floatingView.animate().alpha(alpha).setDuration(AnimationLength).start();

        if (canBeHidden && !touchThroughMode) {
            floatingView.setOnClickListener(v -> {
                floatingView.animate().alpha(0f).setDuration(AnimationLength).start();
                mainHandler.postDelayed(() ->
                                floatingView.setVisibility(View.GONE),
                AnimationLength);

                mainHandler.postDelayed(() -> {
                    if (floatingView != null && floatingView.getParent() != null && !blocksHidden) {
                        floatingView.setVisibility(View.VISIBLE);
                        floatingView.animate().alpha(alpha).setDuration(AnimationLength).start();
                    }
                }, hideTime);
            });
        }
    }

    public boolean GetBoolean(String settingName) {
        return Settings.Service.getBool(this, settingName, false);
    }

    private int getDefaultHideTime() {
        int saved = Settings.Service.getInt(
                this,
                Settings.Service.KEY_DEFAULT_VISIBILITY_TIMER,
                BlockInfo.DEFAULT_HIDE_TIME
        );
        return saved > 0 ? saved : BlockInfo.DEFAULT_HIDE_TIME;
    }



    private static final Gson GSON = new Gson();
    private static final Type BLOCK_LIST_TYPE = new TypeToken<List<BlockInfo>>(){}.getType();
    public void LoadCustomBurns(boolean canBeHidden) {
        String json = Settings.Service.getString(this, "block_list", null);
        int maxWindows = Settings.Service.getInt(this, "MaxFloatWindows", 20);

        List<BlockInfo> blockList = GSON.fromJson(json, BLOCK_LIST_TYPE);

        if (blockList == null || blockList.isEmpty()) {
            return;
        }

        for (int i = 0; i < blockList.size(); i++) {
            if (i >= maxWindows) {return;}
            BlockInfo blockInfo = blockList.get(i);
            int hideTime = blockInfo.hideTime > 0 ? blockInfo.hideTime : getDefaultHideTime();
            CreateElement(blockInfo.x, blockInfo.y, blockInfo.width, blockInfo.height, blockInfo.radius, blockInfo.alpha, canBeHidden, hideTime);
        }

    }

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = getTargetWindowManager();
        inflater = LayoutInflater.from(this);
        useFullScreenAPI = GetBoolean("FullScreenAPISwitch");
        touchThroughMode = GetBoolean("touchThroughMode");
    }


    private void animateAndStopSelf() {
        if (floatingViews.isEmpty() && toggleButtonView == null) {
            WindowsOpened = false;
            stopSelf();
            return;
        }

        for (View view : floatingViews) {
            if (view != null) {
                view.animate().alpha(0f).setDuration(AnimationLength).start();
            }
        }
        if (snapAnimator != null) {
            snapAnimator.cancel();
            snapAnimator = null;
        }

        if (toggleButtonView != null) {
            toggleButtonView.animate().alpha(0f).setDuration(AnimationLength).start();
        }

        mainHandler.postDelayed(() -> {
            destroyAllImmediate();
            WindowsOpened = false;
            stopSelf();
        }, AnimationLength);
    }

    private void destroyAllImmediate() {
        for (View view : floatingViews) {
            if (view != null && view.getParent() != null) {
                try {
                    if (windowManager != null) {
                        windowManager.removeView(view);
                    }
                } catch (Exception e) {
                    Log.e("FloatingWindowService", "Ошибка при удалении Window: ", e);
                }
            }
        }
        floatingViews.clear();
        blockAlphas.clear();
        blocksHidden = false;
        mainHandler.removeCallbacks(autoShowBlocksRunnable);

        if (snapAnimator != null) {
            snapAnimator.cancel();
            snapAnimator = null;
        }

        if (toggleButtonView != null) {
            if (toggleButtonView.getParent() != null && windowManager != null) {
                try {
                    windowManager.removeView(toggleButtonView);
                } catch (Exception e) {
                    Log.e("FloatingWindowService", "Ошибка при удалении ToggleButton: ", e);
                }
            }
            toggleButtonView = null;
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mainHandler.removeCallbacksAndMessages(null);
        destroyAllImmediate();
    }


    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            String action = intent.getAction();

            if ("ACTION_CLOSE_WINDOW_IMMEDIATE".equals(action)) {
                destroyAllImmediate();
                WindowsOpened = false;
                stopSelf();
                return START_NOT_STICKY;
            }

            if ("ACTION_CLOSE_WINDOW".equals(action)) {
                animateAndStopSelf();
                return START_NOT_STICKY;
            }
        }
        if (WindowsOpened) { return START_NOT_STICKY; }

        final boolean canBeHidden = GetBoolean("HideOnTouch");
        useFullScreenAPI = GetBoolean("FullScreenAPISwitch");
        touchThroughMode = GetBoolean("touchThroughMode");
        windowManager = getTargetWindowManager();
        WindowsOpened = true;

        if (GetBoolean("ShowDefaultElement")) {
            Display display = windowManager.getDefaultDisplay();
            Point size = new Point();
            display.getSize(size);
            final int elementWidth = (size.x) / 5 - 30;
            int savedValue = Settings.Service.getInt(this, "DefaultElementHeight", 80);
            CreateElement((size.x / 2) - (elementWidth / 2), size.y - savedValue, elementWidth, savedValue, 25, 1f, canBeHidden, getDefaultHideTime());
        }
        LoadCustomBurns(canBeHidden);
        createToggleButton();

        return START_NOT_STICKY;
    }

    @SuppressLint("ClickableViewAccessibility")
    private void createToggleButton() {
        if (!GetBoolean(Settings.Service.KEY_TOGGLE_BLOCKS_BUTTON) || toggleButtonView != null) {
            return;
        }

        Display display = windowManager.getDefaultDisplay();
        Point screenSize = new Point();
        display.getSize(screenSize);

        final int buttonSize = dpToPx(44);
        final int maxX = Math.max(0, screenSize.x - buttonSize);
        final int maxY = Math.max(0, screenSize.y - buttonSize);

        int defaultX = Math.max(0, screenSize.x - buttonSize - dpToPx(16));
        int defaultY = Math.max(0, screenSize.y / 3);

        final boolean snapToEdges = GetBoolean(Settings.Service.KEY_TOGGLE_BLOCKS_SNAP_TO_EDGES);
        int savedX = Settings.Service.getInt(this, Settings.Service.KEY_TOGGLE_BLOCKS_BUTTON_X, defaultX);
        int savedY = Settings.Service.getInt(this, Settings.Service.KEY_TOGGLE_BLOCKS_BUTTON_Y, defaultY);
        int startX = Math.max(0, Math.min(savedX, maxX));
        int startY = Math.max(0, Math.min(savedY, maxY));
        if (snapToEdges) {
            startX = getSnappedEdgeX(startX, buttonSize, screenSize.x, maxX);
        }

        WindowManager.LayoutParams params = createOverlayParams(buttonSize, buttonSize, startX, startY, true);

        toggleButtonView = new ImageView(this);
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.OVAL);
        background.setColor(Color.parseColor("#B3191B23"));
        toggleButtonView.setBackground(background);

        int padding = dpToPx(10);
        toggleButtonView.setPadding(padding, padding, padding, padding);
        toggleButtonView.setImageResource(R.drawable.ic_blocks_visible);
        toggleButtonView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        toggleButtonView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        toggleButtonView.setAlpha(0f);

        final int touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        toggleButtonView.setOnTouchListener(new View.OnTouchListener() {
            private int initialX;
            private int initialY;
            private float initialTouchX;
            private float initialTouchY;
            private boolean isDragging;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        if (snapAnimator != null) {
                            snapAnimator.cancel();
                            snapAnimator = null;
                        }
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        isDragging = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - initialTouchX;
                        float dy = event.getRawY() - initialTouchY;
                        if (!isDragging && (dx * dx + dy * dy > touchSlop * touchSlop)) {
                            isDragging = true;
                        }
                        if (isDragging) {
                            params.x = Math.max(0, Math.min(initialX + (int) dx, maxX));
                            params.y = Math.max(0, Math.min(initialY + (int) dy, maxY));
                            if (toggleButtonView != null && toggleButtonView.getParent() != null && windowManager != null) {
                                windowManager.updateViewLayout(toggleButtonView, params);
                            }
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                        if (isDragging) {
                            finishDrag(params, buttonSize, screenSize.x, maxX, snapToEdges);
                        } else {
                            v.performClick();
                            toggleBlocksVisibility();
                        }
                        return true;

                    case MotionEvent.ACTION_CANCEL:
                        if (isDragging) {
                            finishDrag(params, buttonSize, screenSize.x, maxX, snapToEdges);
                        }
                        return true;
                }
                return false;
            }
        });

        windowManager.addView(toggleButtonView, params);
        toggleButtonView.animate().alpha(0.85f).setDuration(AnimationLength).start();
    }

    private int getSnappedEdgeX(int currentX, int buttonSize, int screenWidth, int maxX) {
        return (currentX + buttonSize / 2 < screenWidth / 2) ? 0 : maxX;
    }

    private void finishDrag(WindowManager.LayoutParams params, int buttonSize, int screenWidth, int maxX, boolean snapToEdges) {
        int finalX = params.x;
        if (snapToEdges) {
            finalX = getSnappedEdgeX(params.x, buttonSize, screenWidth, maxX);
            snapToggleButtonToEdge(params, finalX);
        }
        Settings.Service.setInt(this, Settings.Service.KEY_TOGGLE_BLOCKS_BUTTON_X, finalX);
        Settings.Service.setInt(this, Settings.Service.KEY_TOGGLE_BLOCKS_BUTTON_Y, params.y);
    }

    private void snapToggleButtonToEdge(WindowManager.LayoutParams params, int targetX) {
        if (snapAnimator != null) {
            snapAnimator.cancel();
        }
        if (params.x == targetX) {
            return;
        }
        snapAnimator = ValueAnimator.ofInt(params.x, targetX);
        snapAnimator.setDuration(AnimationLength);
        snapAnimator.setInterpolator(new DecelerateInterpolator());
        snapAnimator.addUpdateListener(animation -> {
            params.x = (int) animation.getAnimatedValue();
            if (toggleButtonView != null && toggleButtonView.getParent() != null && windowManager != null) {
                windowManager.updateViewLayout(toggleButtonView, params);
            }
        });
        snapAnimator.start();
    }

    private void toggleBlocksVisibility() {
        mainHandler.removeCallbacks(autoShowBlocksRunnable);
        blocksHidden = !blocksHidden;

        if (blocksHidden && GetBoolean(Settings.Service.KEY_TOGGLE_BLOCKS_AUTO_SHOW)) {
            int hideDurationSec = Settings.Service.getInt(this, Settings.Service.KEY_TOGGLE_BLOCKS_HIDE_DURATION, 60);
            if (hideDurationSec < 30) {
                hideDurationSec = 30;
            }
            mainHandler.postDelayed(autoShowBlocksRunnable, hideDurationSec * 1000L);
        }

        if (toggleButtonView != null) {
            toggleButtonView.setImageResource(blocksHidden ? R.drawable.ic_blocks_hidden : R.drawable.ic_blocks_visible);
            toggleButtonView.animate().alpha(blocksHidden ? 0.55f : 0.85f).setDuration(AnimationLength).start();
        }

        for (View view : floatingViews) {
            if (view == null || view.getParent() == null) {
                continue;
            }
            view.animate().cancel();
            if (blocksHidden) {
                view.animate()
                        .alpha(0f)
                        .setDuration(AnimationLength)
                        .withEndAction(() -> view.setVisibility(View.GONE))
                        .start();
            } else {
                Float savedAlpha = blockAlphas.get(view);
                float targetAlpha = savedAlpha != null ? savedAlpha : 1f;
                view.setVisibility(View.VISIBLE);
                view.animate()
                        .alpha(targetAlpha)
                        .setDuration(AnimationLength)
                        .start();
            }
        }
    }




    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
