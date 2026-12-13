package com.airmouseremote;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PointF;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Vibrator;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

public class TrackpadView extends View {
    
    private static final String TAG = "TrackpadView";
    private static final int MAX_TOUCH_POINTS = 10;
    private static final float SCROLL_THRESHOLD = 50f;
    private static final long TAP_TIMEOUT = ViewConfiguration.getTapTimeout();
    private static final long DOUBLE_TAP_TIMEOUT = ViewConfiguration.getDoubleTapTimeout();
    
    // Touch tracking
    private List<PointF> touchPoints;
    private List<PointF> previousTouchPoints;
    private PointF lastSingleTouch;
    private long lastTapTime;
    private int tapCount;
    private boolean isDragging;
    private boolean isScrolling;
    private int activePointerCount;
    
    // Settings
    private float sensitivity = 0.5f;
    private float scrollSensitivity = 0.3f;
    private boolean soundEnabled = true;
    private boolean vibrationEnabled = true;
    private boolean twoFingerScrollEnabled = true;
    private boolean tapToClickEnabled = true;
    
    // Visual feedback
    private Paint touchPaint;
    private Paint trailPaint;
    private boolean showVisualFeedback = true;
    
    // Services
    private NetworkService networkService;
    private Vibrator vibrator;
    private ToneGenerator toneGenerator;
    
    // Callback interface
    public interface TrackpadListener {
        void onTouch(float x, float y);
        void onRelease();
    }
    
    private TrackpadListener listener;
    
    public TrackpadView(Context context) {
        super(context);
        init(context);
    }
    
    public TrackpadView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }
    
    public TrackpadView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }
    
    private void init(Context context) {
        touchPoints = new ArrayList<>();
        previousTouchPoints = new ArrayList<>();
        
        // Initialize paint for visual feedback
        touchPaint = new Paint();
        touchPaint.setColor(ContextCompat.getColor(context, R.color.trackpad_touch_indicator));
        touchPaint.setStyle(Paint.Style.FILL);
        touchPaint.setAntiAlias(true);
        
        trailPaint = new Paint();
        trailPaint.setColor(ContextCompat.getColor(context, R.color.trackpad_touch_indicator));
        trailPaint.setAlpha(100);
        trailPaint.setStyle(Paint.Style.STROKE);
        trailPaint.setStrokeWidth(4f);
        trailPaint.setAntiAlias(true);
        
        // Initialize services
        vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        try {
            toneGenerator = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 50);
        } catch (RuntimeException e) {
            toneGenerator = null;
        }
        
        setFocusable(true);
        setClickable(true);
    }
    
    public void setNetworkService(NetworkService networkService) {
        this.networkService = networkService;
    }
    
    public void setTrackpadListener(TrackpadListener listener) {
        this.listener = listener;
    }
    
    public void setSensitivity(float sensitivity) {
        this.sensitivity = Math.max(0.1f, Math.min(2.0f, sensitivity));
    }
    
    public void setScrollSensitivity(float scrollSensitivity) {
        this.scrollSensitivity = Math.max(0.1f, Math.min(2.0f, scrollSensitivity));
    }
    
    public void setSoundEnabled(boolean enabled) {
        this.soundEnabled = enabled;
    }
    
    public void setVibrationEnabled(boolean enabled) {
        this.vibrationEnabled = enabled;
    }
    
    public void setTwoFingerScrollEnabled(boolean enabled) {
        this.twoFingerScrollEnabled = enabled;
    }
    
    public void setTapToClickEnabled(boolean enabled) {
        this.tapToClickEnabled = enabled;
    }
    
    public void setShowVisualFeedback(boolean show) {
        this.showVisualFeedback = show;
        invalidate();
    }
    
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        
        if (showVisualFeedback && !touchPoints.isEmpty()) {
            // Draw touch points
            for (PointF point : touchPoints) {
                canvas.drawCircle(point.x, point.y, 30f, touchPaint);
            }
            
            // Draw trails between previous and current points
            if (touchPoints.size() == previousTouchPoints.size()) {
                for (int i = 0; i < touchPoints.size(); i++) {
                    PointF current = touchPoints.get(i);
                    PointF previous = previousTouchPoints.get(i);
                    canvas.drawLine(previous.x, previous.y, current.x, current.y, trailPaint);
                }
            }
        }
    }
    
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int pointerIndex = event.getActionIndex();
        int pointerId = event.getPointerId(pointerIndex);
        
        // Update touch points
        updateTouchPoints(event);
        
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                handleTouchDown(event);
                break;
                
            case MotionEvent.ACTION_POINTER_DOWN:
                handlePointerDown(event, pointerIndex);
                break;
                
            case MotionEvent.ACTION_MOVE:
                handleTouchMove(event);
                break;
                
            case MotionEvent.ACTION_UP:
                handleTouchUp(event);
                break;
                
            case MotionEvent.ACTION_POINTER_UP:
                handlePointerUp(event, pointerIndex);
                break;
                
            case MotionEvent.ACTION_CANCEL:
                handleTouchCancel();
                break;
        }
        
        if (showVisualFeedback) {
            invalidate();
        }
        
        return true;
    }
    
    private void updateTouchPoints(MotionEvent event) {
        // Save previous points
        previousTouchPoints.clear();
        previousTouchPoints.addAll(touchPoints);
        
        // Update current points
        touchPoints.clear();
        activePointerCount = event.getPointerCount();
        
        for (int i = 0; i < Math.min(activePointerCount, MAX_TOUCH_POINTS); i++) {
            touchPoints.add(new PointF(event.getX(i), event.getY(i)));
        }
        
        // Notify listener
        if (listener != null && !touchPoints.isEmpty()) {
            PointF firstTouch = touchPoints.get(0);
            listener.onTouch(firstTouch.x, firstTouch.y);
        }
    }
    
    private void handleTouchDown(MotionEvent event) {
        lastSingleTouch = new PointF(event.getX(), event.getY());
        isDragging = false;
        isScrolling = false;
        
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastTapTime < DOUBLE_TAP_TIMEOUT) {
            tapCount++;
        } else {
            tapCount = 1;
        }
        lastTapTime = currentTime;
        
        provideFeedback();
    }
    
    private void handlePointerDown(MotionEvent event, int pointerIndex) {
        if (activePointerCount == 2 && twoFingerScrollEnabled) {
            isScrolling = true;
            isDragging = false;
        }
        provideFeedback();
    }
    
    private void handleTouchMove(MotionEvent event) {
        if (activePointerCount == 1) {
            handleSingleFingerMove(event);
        } else if (activePointerCount == 2 && twoFingerScrollEnabled) {
            handleTwoFingerMove(event);
        }
    }
    
    private void handleSingleFingerMove(MotionEvent event) {
        if (lastSingleTouch == null) return;
        
        float deltaX = event.getX() - lastSingleTouch.x;
        float deltaY = event.getY() - lastSingleTouch.y;
        
        // Apply sensitivity
        deltaX *= sensitivity;
        deltaY *= sensitivity;
        
        // Send mouse movement
        if (networkService != null && networkService.isConnected()) {
            networkService.sendMouseMove((int) deltaX, (int) deltaY);
        }
        
        lastSingleTouch.set(event.getX(), event.getY());
        isDragging = true;
    }
    
    private void handleTwoFingerMove(MotionEvent event) {
        if (event.getPointerCount() < 2 || previousTouchPoints.size() < 2) return;
        
        // Calculate average movement of both fingers
        float deltaX1 = event.getX(0) - previousTouchPoints.get(0).x;
        float deltaY1 = event.getY(0) - previousTouchPoints.get(0).y;
        float deltaX2 = event.getX(1) - previousTouchPoints.get(1).x;
        float deltaY2 = event.getY(1) - previousTouchPoints.get(1).y;
        
        float avgDeltaX = (deltaX1 + deltaX2) / 2.0f;
        float avgDeltaY = (deltaY1 + deltaY2) / 2.0f;
        
        // Apply scroll sensitivity
        avgDeltaX *= scrollSensitivity;
        avgDeltaY *= scrollSensitivity;
        
        // Send scroll command
        if (networkService != null && networkService.isConnected()) {
            networkService.sendMouseScroll((int) avgDeltaX, (int) avgDeltaY);
        }
    }
    
    private void handleTouchUp(MotionEvent event) {
        if (tapToClickEnabled && !isDragging && !isScrolling && tapCount == 1) {
            // Single tap - left click
            if (networkService != null && networkService.isConnected()) {
                networkService.sendMouseClick("left");
            }
            provideFeedback();
        } else if (tapToClickEnabled && !isDragging && !isScrolling && tapCount == 2) {
            // Double tap - double click
            if (networkService != null && networkService.isConnected()) {
                networkService.sendMouseClick("left");
                // Small delay for double click
                postDelayed(() -> {
                    if (networkService != null && networkService.isConnected()) {
                        networkService.sendMouseClick("left");
                    }
                }, 50);
            }
            provideFeedback();
        }
        
        if (listener != null) {
            listener.onRelease();
        }
        
        reset();
    }
    
    private void handlePointerUp(MotionEvent event, int pointerIndex) {
        if (activePointerCount == 2 && isScrolling) {
            isScrolling = false;
        }
    }
    
    private void handleTouchCancel() {
        reset();
        if (listener != null) {
            listener.onRelease();
        }
    }
    
    private void reset() {
        touchPoints.clear();
        previousTouchPoints.clear();
        lastSingleTouch = null;
        isDragging = false;
        isScrolling = false;
        activePointerCount = 0;
        
        if (showVisualFeedback) {
            invalidate();
        }
    }
    
    public void performLeftClick() {
        if (networkService != null && networkService.isConnected()) {
            networkService.sendMouseClick("left");
        }
        provideFeedback();
    }
    
    public void performRightClick() {
        if (networkService != null && networkService.isConnected()) {
            networkService.sendMouseClick("right");
        }
        provideFeedback();
    }
    
    public void performMiddleClick() {
        if (networkService != null && networkService.isConnected()) {
            networkService.sendMouseClick("middle");
        }
        provideFeedback();
    }
    
    private void provideFeedback() {
        // Haptic feedback
        if (vibrationEnabled && vibrator != null && vibrator.hasVibrator()) {
            vibrator.vibrate(25);
        }
        
        // Audio feedback
        if (soundEnabled && toneGenerator != null) {
            try {
                toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 50);
            } catch (RuntimeException e) {
                // Ignore
            }
        }
    }
    
    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (toneGenerator != null) {
            toneGenerator.release();
            toneGenerator = null;
        }
    }
}
