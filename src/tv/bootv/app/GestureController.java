package tv.bootv.app;

import android.app.Activity;
import android.content.Context;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.WindowManager;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.Locale;

public class GestureController {

    public interface VideoActionListener {
        void onSeek(int secondsDelta);
        void onPlaybackControl(boolean shouldPlay);
        void onSpeedChange(float speed);
        void onAspectRatioChange(int mode);
        void onMinimize();
    }

    private final Activity mActivity;
    private final AudioManager mAudioManager;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final VideoActionListener mListener;

    private final View mTouchView;
    private final View mTopBar;
    private View mBottomBar;
    private View mCenterControls;
    private final View mHudBrightness;
    private final TextView mTxtBrightness;
    private final ProgressBar mPbBrightness;
    private final View mHudVolume;
    private final TextView mTxtVolume;
    private final ProgressBar mPbVolume;
    private final View mHudSeek;
    private final TextView mTxtSeekDelta;
    private final TextView mHudFeedback;

    private View mSeekZoneLeft;
    private View mSeekZoneRight;
    private View mBadgeSpeedBoost;
    private TextView mTxtSeekTarget;
    private TextView mTxtVolumeIcon;
    private long mCurrentVideoPosition = 0;
    private long mCurrentVideoDuration = 0;

    private View mCustomView; // Active video view reference

    private boolean mIsLocked = false;
    private int mCurrentAspectMode = 0; // 0: Fit, 1: Fill (Notch Zoom), 2: Stretch
    private float mCurrentSpeed = 1.0f;
    private boolean mIsLongPressSpeedBoost = false;
    private float mPreBoostSpeed = 1.0f;

    // Gesture tracking state
    private static final int GESTURE_NONE = 0;
    private static final int GESTURE_BRIGHTNESS = 1;
    private static final int GESTURE_VOLUME = 2;
    private static final int GESTURE_SEEK = 3;
    private static final int GESTURE_SWIPE_DOWN = 4;
    private int mActiveGesture = GESTURE_NONE;

    private float mInitialBrightness = 0.5f;
    private int mInitialVolume = 0;
    private int mMaxVolume = 15;
    private int mCurrentSeekDelta = 0;

    private final GestureDetector mGestureDetector;
    private final ScaleGestureDetector mScaleDetector;

    private final TextView mBtnPlayPause;
    private boolean mIsPlaying = true;

    public GestureController(Activity activity,
                             View touchView,
                             View topBar,
                             View btnRewind10,
                             TextView btnPlayPause,
                             View btnForward10,
                             View hudBrightness, TextView txtBrightness, ProgressBar pbBrightness,
                             View hudVolume, TextView txtVolume, ProgressBar pbVolume,
                             View hudSeek, TextView txtSeekDelta,
                             TextView hudFeedback,
                             VideoActionListener listener) {
        mActivity = activity;
        mListener = listener;
        mBtnPlayPause = btnPlayPause;
        mAudioManager = (AudioManager) activity.getSystemService(Context.AUDIO_SERVICE);
        if (mAudioManager != null) {
            mMaxVolume = mAudioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        }

        mTouchView = touchView;
        mTopBar = topBar;
        mHudBrightness = hudBrightness;
        mTxtBrightness = txtBrightness;
        mPbBrightness = pbBrightness;
        mHudVolume = hudVolume;
        mTxtVolume = txtVolume;
        mPbVolume = pbVolume;
        mHudSeek = hudSeek;
        mTxtSeekDelta = txtSeekDelta;
        mHudFeedback = hudFeedback;

        if (btnRewind10 != null) {
            btnRewind10.setOnClickListener(new View.OnClickListener() {
                private long mLastClick = 0;
                @Override
                public void onClick(View v) {
                    long now = System.currentTimeMillis();
                    if (now - mLastClick < 180) return;
                    mLastClick = now;
                    if (mListener != null) mListener.onSeek(-10);
                    showFeedback("⏪ -10s");
                    scheduleAutoHideControls();
                }
            });
        }

        if (mBtnPlayPause != null) {
            mBtnPlayPause.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    togglePlayPause();
                    scheduleAutoHideControls();
                }
            });
        }

        if (btnForward10 != null) {
            btnForward10.setOnClickListener(new View.OnClickListener() {
                private long mLastClick = 0;
                @Override
                public void onClick(View v) {
                    long now = System.currentTimeMillis();
                    if (now - mLastClick < 180) return;
                    mLastClick = now;
                    if (mListener != null) mListener.onSeek(10);
                    showFeedback("⏩ +10s");
                    scheduleAutoHideControls();
                }
            });
        }

        mGestureDetector = new GestureDetector(activity, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                mActiveGesture = GESTURE_NONE;
                mCurrentSeekDelta = 0;

                // Capture initial brightness
                float curBrightness = mActivity.getWindow().getAttributes().screenBrightness;
                if (curBrightness < 0) curBrightness = 0.5f;
                mInitialBrightness = curBrightness;

                // Capture initial volume
                if (mAudioManager != null) {
                    mInitialVolume = mAudioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
                }
                return true;
            }

            @Override
            public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
                if (mIsLocked || e1 == null || e2 == null) return false;

                float width = mTouchView.getWidth();
                float height = mTouchView.getHeight();
                if (width <= 0 || height <= 0) return false;

                float deltaX = e2.getX() - e1.getX();
                float deltaY = e2.getY() - e1.getY();

                if (mActiveGesture == GESTURE_NONE) {
                    if (Math.abs(deltaY) > Math.abs(deltaX) && Math.abs(deltaY) > 20) {
                        if (deltaY > 40 && e1.getX() >= width * 0.25f && e1.getX() <= width * 0.75f) {
                            mActiveGesture = GESTURE_SWIPE_DOWN;
                        } else if (e1.getX() < width * 0.45f) {
                            mActiveGesture = GESTURE_BRIGHTNESS;
                        } else if (e1.getX() > width * 0.55f) {
                            mActiveGesture = GESTURE_VOLUME;
                        }
                    } else if (Math.abs(deltaX) > Math.abs(deltaY) && Math.abs(deltaX) > 20) {
                        mActiveGesture = GESTURE_SEEK;
                    }
                }

                if (mActiveGesture == GESTURE_SWIPE_DOWN) {
                    if (deltaY > 100) {
                        mActiveGesture = GESTURE_NONE;
                        if (mListener != null) {
                            mListener.onMinimize();
                        }
                        return true;
                    }
                    return true;
                } else if (mActiveGesture == GESTURE_BRIGHTNESS) {
                    handleBrightnessScroll(deltaY, height);
                    return true;
                } else if (mActiveGesture == GESTURE_VOLUME) {
                    handleVolumeScroll(deltaY, height);
                    return true;
                } else if (mActiveGesture == GESTURE_SEEK) {
                    handleSeekScroll(deltaX, width);
                    return true;
                }

                return false;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (mIsLocked || e1 == null || e2 == null) return false;
                float deltaY = e2.getY() - e1.getY();
                float deltaX = e2.getX() - e1.getX();
                if (velocityY > 800 && deltaY > 80 && Math.abs(deltaY) > Math.abs(deltaX) * 1.2f) {
                    if (mListener != null) {
                        mListener.onMinimize();
                        return true;
                    }
                }
                return false;
            }

            private long mLastDoubleTapTime = 0;

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (mIsLocked) return false;
                long now = System.currentTimeMillis();
                if (now - mLastDoubleTapTime < 240) return true;
                mLastDoubleTapTime = now;

                // Reset any active scroll gesture to avoid accidental duplicate seek on touch up
                mActiveGesture = GESTURE_NONE;
                mCurrentSeekDelta = 0;

                float width = mTouchView.getWidth();
                if (width <= 0) return false;

                if (e.getX() < width * 0.35f) {
                    triggerSeekZone(mSeekZoneLeft);
                    if (mListener != null) mListener.onSeek(-10);
                    showFeedback("⏪ -10s");
                    return true;
                } else if (e.getX() > width * 0.65f) {
                    triggerSeekZone(mSeekZoneRight);
                    if (mListener != null) mListener.onSeek(10);
                    showFeedback("⏩ +10s");
                    return true;
                } else {
                    togglePlayPause();
                    return true;
                }
            }

            @Override
            public void onLongPress(MotionEvent e) {
                if (mIsLocked) return;
                mIsLongPressSpeedBoost = true;
                mPreBoostSpeed = mCurrentSpeed;
                if (mListener != null) {
                    mListener.onSpeedChange(2.0f);
                }
                if (mBadgeSpeedBoost != null) {
                    mBadgeSpeedBoost.setVisibility(View.VISIBLE);
                    mBadgeSpeedBoost.bringToFront();
                    mBadgeSpeedBoost.setAlpha(0f);
                    mBadgeSpeedBoost.animate().alpha(1f).setDuration(160).start();
                } else {
                    showFeedback("⚡ 2x Speed (Hold)");
                }
            }

            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                if (mTopBar != null && mTopBar.getVisibility() == View.VISIBLE) {
                    hideControls();
                } else {
                    showControls();
                }
                return true;
            }
        });

        mScaleDetector = new ScaleGestureDetector(activity, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                if (mIsLocked) return false;
                float factor = detector.getScaleFactor();
                if (factor > 1.12f) {
                    if (mCurrentAspectMode != 1) {
                        mCurrentAspectMode = 1;
                        showFeedback("⤢ Zoom to Notch (Fill)");
                        if (mListener != null) mListener.onAspectRatioChange(mCurrentAspectMode);
                    }
                    return true;
                } else if (factor < 0.88f) {
                    if (mCurrentAspectMode != 0) {
                        mCurrentAspectMode = 0;
                        showFeedback("⤢ Fit to Screen");
                        if (mListener != null) mListener.onAspectRatioChange(mCurrentAspectMode);
                    }
                    return true;
                }
                return false;
            }
        });

        mTouchView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getPointerCount() > 1) {
                    mScaleDetector.onTouchEvent(event);
                    return true;
                }

                boolean handled = mGestureDetector.onTouchEvent(event);
                if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    if (mIsLongPressSpeedBoost) {
                        mIsLongPressSpeedBoost = false;
                        if (mListener != null) {
                            mListener.onSpeedChange(mPreBoostSpeed);
                        }
                        if (mBadgeSpeedBoost != null) {
                            mBadgeSpeedBoost.animate().alpha(0f).setDuration(200).withEndAction(new Runnable() {
                                @Override
                                public void run() {
                                    mBadgeSpeedBoost.setVisibility(View.GONE);
                                    mBadgeSpeedBoost.setAlpha(1f);
                                }
                            }).start();
                        } else {
                            showFeedback("⚡ Speed: " + mPreBoostSpeed + "x");
                        }
                    }
                    if (mActiveGesture == GESTURE_SEEK && mCurrentSeekDelta != 0) {
                        if (mListener != null) {
                            mListener.onSeek(mCurrentSeekDelta);
                        }
                        showFeedback((mCurrentSeekDelta > 0 ? "⏩ +" : "⏪ ") + Math.abs(mCurrentSeekDelta) + "s");
                    }
                    mActiveGesture = GESTURE_NONE;
                    mCurrentSeekDelta = 0;
                    scheduleAutoHideHuds();
                }
                return true;
            }
        });
    }

    public void setSeekZones(View left, View right) {
        mSeekZoneLeft = left;
        mSeekZoneRight = right;
    }

    public void setSpeedBoostBadge(View badge) {
        mBadgeSpeedBoost = badge;
    }

    public void setSeekTargetView(TextView txtSeekTarget) {
        mTxtSeekTarget = txtSeekTarget;
    }

    public void setVolumeIconView(TextView txtVolumeIcon) {
        mTxtVolumeIcon = txtVolumeIcon;
    }

    public void updatePlaybackTime(long positionSec, long durationSec) {
        mCurrentVideoPosition = positionSec;
        mCurrentVideoDuration = durationSec;
    }

    public void updatePlaybackState(boolean isPlaying) {
        mIsPlaying = isPlaying;
        if (mBtnPlayPause != null) {
            mBtnPlayPause.setText(isPlaying ? "⏸" : "▶");
        }
    }

    private void triggerSeekZone(final View zone) {
        if (zone == null) return;
        zone.setVisibility(View.VISIBLE);
        zone.bringToFront();
        zone.setAlpha(0f);
        zone.setScaleX(0.85f);
        zone.setScaleY(0.85f);
        zone.animate().alpha(1f).scaleX(1.0f).scaleY(1.0f).setDuration(160).start();
        mHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (zone != null && zone.getVisibility() == View.VISIBLE) {
                    zone.animate().alpha(0f).scaleX(0.9f).scaleY(0.9f).setDuration(220).withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            zone.setVisibility(View.GONE);
                            zone.setAlpha(1f);
                            zone.setScaleX(1f);
                            zone.setScaleY(1f);
                        }
                    }).start();
                }
            }
        }, 550);
    }

    private String formatTime(long totalSec) {
        if (totalSec < 0) totalSec = 0;
        long h = totalSec / 3600;
        long m = (totalSec % 3600) / 60;
        long s = totalSec % 60;
        if (h > 0) {
            return String.format(Locale.getDefault(), "%d:%02d:%02d", h, m, s);
        } else {
            return String.format(Locale.getDefault(), "%02d:%02d", m, s);
        }
    }

    public void setCustomView(View customView) {
        mCustomView = customView;
    }

    private void handleBrightnessScroll(float deltaY, float height) {
        float percentChange = -(deltaY / height) * 1.2f;
        float newBrightness = Math.max(0.01f, Math.min(1.0f, mInitialBrightness + percentChange));

        WindowManager.LayoutParams lp = mActivity.getWindow().getAttributes();
        lp.screenBrightness = newBrightness;
        mActivity.getWindow().setAttributes(lp);

        int percent = (int) (newBrightness * 100);
        mTxtBrightness.setText(percent + "%");
        mPbBrightness.setProgress(percent);
        mHudBrightness.setVisibility(View.VISIBLE);
        mHudBrightness.bringToFront();
        mHudVolume.setVisibility(View.GONE);
        mHudSeek.setVisibility(View.GONE);
    }

    private void handleVolumeScroll(float deltaY, float height) {
        if (mAudioManager == null || mMaxVolume <= 0) return;

        float percentChange = -(deltaY / height) * 1.5f;
        int deltaVol = (int) (percentChange * mMaxVolume);
        int newVolume = Math.max(0, Math.min(mMaxVolume, mInitialVolume + deltaVol));

        mAudioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVolume, 0);

        int percent = (int) (((float) newVolume / mMaxVolume) * 100);
        mTxtVolume.setText(percent + "%");
        mPbVolume.setProgress(percent);
        if (mTxtVolumeIcon != null) {
            mTxtVolumeIcon.setText(newVolume == 0 ? "🔇" : (newVolume < mMaxVolume / 2 ? "🔉" : "🔊"));
        }
        mHudVolume.setVisibility(View.VISIBLE);
        mHudVolume.bringToFront();
        mHudBrightness.setVisibility(View.GONE);
        mHudSeek.setVisibility(View.GONE);
    }

    private void handleSeekScroll(float deltaX, float width) {
        float density = mActivity.getResources().getDisplayMetrics().density;
        if (density <= 0.1f) density = 1.0f;

        float dpX = deltaX / density;
        float absDp = Math.abs(dpX);
        float sign = deltaX >= 0 ? 1.0f : -1.0f;

        // Subtle deadzone to eliminate touch jitter
        if (absDp < 10.0f) {
            mCurrentSeekDelta = 0;
            return;
        }

        float netDp = absDp - 10.0f;
        // Linear accurate seek: 8.0 dp per second of video seek (matches VLC and MX Player feel)
        float rawSeconds = netDp / 8.0f;

        // Bound maximum single-gesture seek to 120s (or max 25% of duration if available)
        float maxSeekLimit = (mCurrentVideoDuration > 0)
                ? Math.min(120.0f, Math.max(30.0f, (float) mCurrentVideoDuration * 0.25f))
                : 120.0f;
        rawSeconds = Math.min(maxSeekLimit, rawSeconds);

        // Quantize steps: 1s steps below 20s; 2s steps between 20s and 60s; 5s steps above 60s
        int quantizedSeconds;
        if (rawSeconds < 20.0f) {
            quantizedSeconds = Math.max(1, Math.round(rawSeconds));
        } else if (rawSeconds < 60.0f) {
            quantizedSeconds = Math.round(rawSeconds / 2.0f) * 2;
        } else {
            quantizedSeconds = Math.round(rawSeconds / 5.0f) * 5;
        }

        mCurrentSeekDelta = (int) (sign * quantizedSeconds);
        if (mCurrentSeekDelta == 0) return;

        long target = mCurrentVideoPosition + mCurrentSeekDelta;
        if (target < 0) target = 0;
        if (mCurrentVideoDuration > 0 && target > mCurrentVideoDuration) {
            target = mCurrentVideoDuration;
        }

        if (mTxtSeekTarget != null) {
            mTxtSeekTarget.setText(formatTime(target));
        }

        String signStr = mCurrentSeekDelta >= 0 ? "+" : "-";
        long absDelta = Math.abs(mCurrentSeekDelta);
        long deltaM = absDelta / 60;
        long deltaS = absDelta % 60;
        String deltaFormatted = String.format(Locale.getDefault(), "[%s%02d:%02d]", signStr, deltaM, deltaS);
        mTxtSeekDelta.setText(deltaFormatted);

        mHudSeek.setVisibility(View.VISIBLE);
        mHudSeek.bringToFront();
        if (mCenterControls != null && mCenterControls.getVisibility() == View.VISIBLE) {
            mCenterControls.setVisibility(View.INVISIBLE);
        }
        mHudBrightness.setVisibility(View.GONE);
        mHudVolume.setVisibility(View.GONE);
    }

    private void scheduleAutoHideHuds() {
        mHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                fadeOutHud(mHudBrightness);
                fadeOutHud(mHudVolume);
                fadeOutHud(mHudSeek);
                if (mCenterControls != null && mTopBar != null && mTopBar.getVisibility() == View.VISIBLE) {
                    mCenterControls.setVisibility(View.VISIBLE);
                }
            }
        }, 700);
    }

    private void fadeOutHud(final View hud) {
        if (hud != null && hud.getVisibility() == View.VISIBLE) {
            hud.animate().alpha(0f).setDuration(200).withEndAction(new Runnable() {
                @Override
                public void run() {
                    hud.setVisibility(View.GONE);
                    hud.setAlpha(1f);
                }
            }).start();
        }
    }

    public void setBottomBar(View bottomBar) {
        mBottomBar = bottomBar;
    }

    private final Runnable mAutoHideRunnable = new Runnable() {
        @Override
        public void run() {
            hideControls();
        }
    };

    public void scheduleAutoHideTopBar() {
        scheduleAutoHideControls();
    }

    public void cancelAutoHideControls() {
        mHandler.removeCallbacks(mAutoHideRunnable);
    }

    public void scheduleAutoHideControls() {
        mHandler.removeCallbacks(mAutoHideRunnable);
        mHandler.postDelayed(mAutoHideRunnable, 4500);
    }

    public void setCenterControls(View centerControls) {
        mCenterControls = centerControls;
    }

    public void showControls() {
        if (mTopBar != null) {
            mTopBar.setAlpha(0f);
            mTopBar.setVisibility(View.VISIBLE);
            mTopBar.animate().alpha(1f).setDuration(220).start();
        }
        if (mBottomBar != null) {
            mBottomBar.setAlpha(0f);
            mBottomBar.setVisibility(View.VISIBLE);
            mBottomBar.animate().alpha(1f).setDuration(220).start();
        }
        if (mCenterControls != null) {
            mCenterControls.setAlpha(0f);
            mCenterControls.setVisibility(View.VISIBLE);
            mCenterControls.animate().alpha(1f).setDuration(220).start();
        }
        scheduleAutoHideControls();
    }

    public void hideControls() {
        if (mTopBar != null && mTopBar.getVisibility() == View.VISIBLE) {
            mTopBar.animate().alpha(0f).setDuration(220).withEndAction(new Runnable() {
                @Override
                public void run() {
                    mTopBar.setVisibility(View.GONE);
                    mTopBar.setAlpha(1f);
                }
            }).start();
        }
        if (mBottomBar != null && mBottomBar.getVisibility() == View.VISIBLE) {
            mBottomBar.animate().alpha(0f).setDuration(220).withEndAction(new Runnable() {
                @Override
                public void run() {
                    mBottomBar.setVisibility(View.GONE);
                    mBottomBar.setAlpha(1f);
                }
            }).start();
        }
        if (mCenterControls != null && mCenterControls.getVisibility() == View.VISIBLE) {
            mCenterControls.animate().alpha(0f).setDuration(220).withEndAction(new Runnable() {
                @Override
                public void run() {
                    mCenterControls.setVisibility(View.GONE);
                    mCenterControls.setAlpha(1f);
                }
            }).start();
        }
    }

    public void showFeedback(String message) {
        mHudFeedback.setText(message);
        mHudFeedback.setAlpha(0f);
        mHudFeedback.setVisibility(View.VISIBLE);
        mHudFeedback.bringToFront();
        mHudFeedback.animate().alpha(1f).setDuration(160).start();
        mHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (mHudFeedback != null && mHudFeedback.getVisibility() == View.VISIBLE) {
                    mHudFeedback.animate().alpha(0f).setDuration(220).withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            mHudFeedback.setVisibility(View.GONE);
                            mHudFeedback.setAlpha(1f);
                        }
                    }).start();
                }
            }
        }, 1500);
    }

    public boolean toggleLock() {
        mIsLocked = !mIsLocked;
        showFeedback(mIsLocked ? "🔒 Gestures Locked" : "🔓 Gestures Unlocked");
        return mIsLocked;
    }

    public int cycleAspectRatio() {
        mCurrentAspectMode = (mCurrentAspectMode + 1) % 3;
        String modeName;
        switch (mCurrentAspectMode) {
            case 1: modeName = "⤢ Zoom to Notch (Fill)"; break;
            case 2: modeName = "⤢ Stretch"; break;
            default: modeName = "⤢ Fit to Screen"; break;
        }
        showFeedback(modeName);
        if (mListener != null) {
            mListener.onAspectRatioChange(mCurrentAspectMode);
        }
        return mCurrentAspectMode;
    }

    public float cycleSpeed() {
        if (mCurrentSpeed == 1.0f) mCurrentSpeed = 1.25f;
        else if (mCurrentSpeed == 1.25f) mCurrentSpeed = 1.5f;
        else if (mCurrentSpeed == 1.5f) mCurrentSpeed = 2.0f;
        else if (mCurrentSpeed == 2.0f) mCurrentSpeed = 3.0f;
        else if (mCurrentSpeed == 3.0f) mCurrentSpeed = 0.5f;
        else if (mCurrentSpeed == 0.5f) mCurrentSpeed = 0.75f;
        else mCurrentSpeed = 1.0f;

        showFeedback("⚡ Speed: " + mCurrentSpeed + "x");
        if (mListener != null) {
            mListener.onSpeedChange(mCurrentSpeed);
        }
        return mCurrentSpeed;
    }

    public void restoreDefaultBrightness() {
        WindowManager.LayoutParams lp = mActivity.getWindow().getAttributes();
        lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        mActivity.getWindow().setAttributes(lp);
    }

    public void togglePlayPause() {
        mIsPlaying = !mIsPlaying;
        if (mListener != null) {
            mListener.onPlaybackControl(mIsPlaying);
        }
        if (mBtnPlayPause != null) {
            mBtnPlayPause.setText(mIsPlaying ? "⏸" : "▶");
        }
        showFeedback(mIsPlaying ? "▶ Playing" : "⏸ Paused");
    }

    public void reset() {
        mIsLocked = false;
        mIsPlaying = true;
        if (mBtnPlayPause != null) {
            mBtnPlayPause.setText("⏸");
        }
        mActiveGesture = GESTURE_NONE;
        mCurrentSeekDelta = 0;
        mHudBrightness.setVisibility(View.GONE);
        mHudVolume.setVisibility(View.GONE);
        mHudSeek.setVisibility(View.GONE);
        mHudFeedback.setVisibility(View.GONE);
        mTopBar.setVisibility(View.VISIBLE);
        if (mBottomBar != null) mBottomBar.setVisibility(View.VISIBLE);
        if (mCenterControls != null) mCenterControls.setVisibility(View.VISIBLE);
        scheduleAutoHideControls();
    }
}
