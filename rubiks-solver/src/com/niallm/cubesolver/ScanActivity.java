package com.niallm.cubesolver;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.Size;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Arrays;

/**
 * Guides the user through photographing all six faces of the cube.
 * Faces are captured in the order F, R, B, L, U, D with on-screen
 * instructions for how to turn the cube between shots.
 */
public class ScanActivity extends Activity {

    private static final int REQ_CAMERA = 1;

    private TextureView textureView;
    private OverlayView overlay;
    private TextView faceLabel, instruction, tapHint;
    private Button btnLeft, btnRight;

    private CameraDevice camera;
    private CameraCaptureSession session;
    private Size previewSize;
    private int sensorOrientation = 90;
    private HandlerThread camThread;
    private Handler camHandler;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean opening;            // an openCamera() call is in flight
    private boolean permissionAsked;    // dialog currently up - don't re-ask
    private volatile boolean frameSeen; // preview has produced at least one frame

    private int texLeft, texTop;

    private final int[][] faces = new int[6][];
    private int faceIdx = 0;
    private int[] pending;         // detected colours awaiting confirmation
    private boolean solving;

    private static final String[] STEP_TITLE = {
            "Face 1 of 6 — FRONT",
            "Face 2 of 6 — RIGHT",
            "Face 3 of 6 — BACK",
            "Face 4 of 6 — LEFT",
            "Face 5 of 6 — TOP",
            "Face 6 of 6 — BOTTOM",
    };

    private static final String[] STEP_TEXT = {
            "Hold the cube with one face flat on top (e.g. WHITE up, GREEN at the camera). Fill the grid with the face and capture.",
            "Keep the same face on top. Turn the whole cube 90° to the LEFT, so the face that was on your right now faces the camera.",
            "Same again: turn the whole cube 90° to the LEFT (top face stays on top).",
            "Once more: turn the whole cube 90° to the LEFT (top face stays on top).",
            "Turn 90° LEFT one last time (you're back at the first face). Now TIP the cube FORWARD so the TOP face points at the camera.",
            "TIP the cube BACKWARD twice, so the BOTTOM face points at the camera.",
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        buildUi();
        textureView.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override
            public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
                tryOpenCamera();
            }
            @Override public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) {}
            @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture st) { return true; }
            @Override
            public void onSurfaceTextureUpdated(SurfaceTexture st) {
                frameSeen = true;
            }
        });
    }

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        textureView = new TextureView(this);
        root.addView(textureView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        overlay = new OverlayView(this);
        root.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setBackgroundColor(0xB0101318);
        top.setPadding(dp(16), dp(26), dp(16), dp(10));

        faceLabel = new TextView(this);
        faceLabel.setTextColor(Color.WHITE);
        faceLabel.setTextSize(19);
        faceLabel.setGravity(Gravity.CENTER);
        top.addView(faceLabel);

        instruction = new TextView(this);
        instruction.setTextColor(0xFFD6E2F5);
        instruction.setTextSize(14);
        instruction.setGravity(Gravity.CENTER);
        instruction.setPadding(0, dp(4), 0, 0);
        top.addView(instruction);

        root.addView(top, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setBackgroundColor(0xB0101318);
        bottom.setPadding(dp(16), dp(10), dp(16), dp(20));

        tapHint = new TextView(this);
        tapHint.setTextColor(0xFFFFD866);
        tapHint.setTextSize(13);
        tapHint.setGravity(Gravity.CENTER);
        tapHint.setText("Check the detected colours — tap any sticker to correct it.");
        tapHint.setVisibility(View.GONE);
        bottom.addView(tapHint);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, dp(8), 0, 0);

        btnLeft = new Button(this);
        btnLeft.setAllCaps(false);
        btnLeft.setTextSize(16);
        btnLeft.setText("Retake");
        btnLeft.setVisibility(View.GONE);
        btnLeft.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { retake(); }
        });

        btnRight = new Button(this);
        btnRight.setAllCaps(false);
        btnRight.setTextSize(16);
        btnRight.setText("📷  Capture");
        btnRight.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (pending == null) capture();
                else confirmFace();
            }
        });

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(4), 0, dp(4), 0);
        row.addView(btnLeft, lp);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.4f);
        lp2.setMargins(dp(4), 0, dp(4), 0);
        row.addView(btnRight, lp2);
        bottom.addView(row);

        root.addView(bottom, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM));

        setContentView(root);
        updateStepUi();
    }

    private void updateStepUi() {
        faceLabel.setText(STEP_TITLE[faceIdx]);
        instruction.setText(solving ? "Solving…  this takes a moment on first run." : STEP_TEXT[faceIdx]);
        boolean captured = pending != null;
        tapHint.setVisibility(captured ? View.VISIBLE : View.GONE);
        btnLeft.setVisibility(captured ? View.VISIBLE : View.GONE);
        btnRight.setText(captured ? "Looks right  ✓" : "📷  Capture");
        btnRight.setEnabled(!solving);
        btnLeft.setEnabled(!solving);
        overlay.invalidate();
    }

    private void retake() {
        pending = null;
        updateStepUi();
    }

    private void capture() {
        if (!frameSeen || camera == null) {
            Toast.makeText(this, "Camera isn't running yet - one moment…", Toast.LENGTH_SHORT).show();
            tryOpenCamera();
            return;
        }
        Bitmap bmp = textureView.getBitmap();
        if (bmp == null) {
            Toast.makeText(this, "Camera not ready yet", Toast.LENGTH_SHORT).show();
            return;
        }
        int[] classes = new int[9];
        for (int i = 0; i < 9; i++) {
            RectF cell = overlay.cellRect(i);
            classes[i] = Palette.classify(sampleAverage(bmp, cell));
        }
        bmp.recycle();
        pending = classes;
        updateStepUi();
    }

    private int sampleAverage(Bitmap bmp, RectF cellInOverlay) {
        // overlay and root share coordinates; convert to textureView-local
        float cx = cellInOverlay.centerX() - texLeft;
        float cy = cellInOverlay.centerY() - texTop;
        float half = cellInOverlay.width() * 0.22f;
        long r = 0, g = 0, bl = 0;
        int n = 0;
        for (int yi = -2; yi <= 2; yi++) {
            for (int xi = -2; xi <= 2; xi++) {
                int px = (int) (cx + xi * half / 2f);
                int py = (int) (cy + yi * half / 2f);
                if (px < 0 || py < 0 || px >= bmp.getWidth() || py >= bmp.getHeight()) continue;
                int c = bmp.getPixel(px, py);
                r += (c >> 16) & 0xFF;
                g += (c >> 8) & 0xFF;
                bl += c & 0xFF;
                n++;
            }
        }
        if (n == 0) return 0xFF808080;
        return 0xFF000000 | ((int) (r / n) << 16) | ((int) (g / n) << 8) | (int) (bl / n);
    }

    private void confirmFace() {
        faces[faceIdx] = pending;
        pending = null;
        if (faceIdx < 5) {
            faceIdx++;
            updateStepUi();
        } else {
            solveScanned();
        }
    }

    private void solveScanned() {
        solving = true;
        updateStepUi();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String err = null;
                String facelets = null, solution = null;
                int[] classes = null;
                try {
                    SolverUtil.CubeInput in = SolverUtil.build(faces);
                    if (in.error != null) {
                        err = in.error;
                    } else {
                        facelets = in.facelets;
                        classes = in.classForFace;
                        solution = SolverUtil.solve(in.facelets);
                    }
                } catch (IllegalStateException e) {
                    err = e.getMessage();
                } catch (Exception e) {
                    err = "Unexpected problem while solving: " + e;
                }
                final String fErr = err, fFacelets = facelets, fSolution = solution;
                final int[] fClasses = classes;
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        solving = false;
                        if (fErr != null) {
                            onSolveFailed(fErr);
                        } else {
                            Intent i = new Intent(ScanActivity.this, SolveActivity.class);
                            i.putExtra(SolveActivity.EXTRA_FACELETS, fFacelets);
                            i.putExtra(SolveActivity.EXTRA_SOLUTION, fSolution);
                            i.putExtra(SolveActivity.EXTRA_CLASSES, fClasses);
                            startActivity(i);
                            finish();
                        }
                    }
                });
            }
        }).start();
    }

    private void onSolveFailed(String msg) {
        updateStepUi();
        new AlertDialog.Builder(this)
                .setTitle("Scan problem")
                .setMessage(msg)
                .setPositiveButton("Re-scan last face", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        faceIdx = 5;
                        pending = null;
                        updateStepUi();
                    }
                })
                .setNegativeButton("Start over", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        faceIdx = 0;
                        pending = null;
                        Arrays.fill(faces, null);
                        updateStepUi();
                    }
                })
                .show();
    }

    // --- camera plumbing --------------------------------------------------

    @Override
    protected void onResume() {
        super.onResume();
        if (camThread == null) {
            camThread = new HandlerThread("camera");
            camThread.start();
            camHandler = new Handler(camThread.getLooper());
        }
        tryOpenCamera();
    }

    @Override
    protected void onPause() {
        closeCamera();
        if (camThread != null) {
            camThread.quitSafely();
            camThread = null;
            camHandler = null;
        }
        super.onPause();
    }

    private void closeCamera() {
        opening = false;
        frameSeen = false;
        if (session != null) { session.close(); session = null; }
        if (camera != null) { camera.close(); camera = null; }
    }

    /**
     * Single entry point for opening the camera. Callable from onResume, the
     * surface-available callback and the permission callback in any order;
     * opens at most once, and only when the surface, the thread and the
     * permission are all ready.
     */
    private void tryOpenCamera() {
        if (camera != null || opening) return;
        if (camHandler == null || !textureView.isAvailable()) return;
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            if (!permissionAsked) {
                permissionAsked = true;
                requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
            }
            return;
        }
        CameraManager mgr = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        try {
            String camId = null;
            for (String id : mgr.getCameraIdList()) {
                CameraCharacteristics cc = mgr.getCameraCharacteristics(id);
                Integer facing = cc.get(CameraCharacteristics.LENS_FACING);
                if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    camId = id;
                    Integer so = cc.get(CameraCharacteristics.SENSOR_ORIENTATION);
                    if (so != null) sensorOrientation = so;
                    StreamConfigurationMap map =
                            cc.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
                    previewSize = chooseSize(map.getOutputSizes(SurfaceTexture.class));
                    break;
                }
            }
            if (camId == null) {
                Toast.makeText(this, "No back camera found", Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            layoutTexture();
            opening = true;
            mgr.openCamera(camId, new CameraDevice.StateCallback() {
                @Override
                public void onOpened(CameraDevice cd) {
                    opening = false;
                    camera = cd;
                    startPreview();
                }
                @Override
                public void onDisconnected(CameraDevice cd) {
                    opening = false;
                    cd.close();
                    if (camera == cd) camera = null;
                }
                @Override
                public void onError(CameraDevice cd, final int error) {
                    opening = false;
                    cd.close();
                    if (camera == cd) camera = null;
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(ScanActivity.this,
                                    "Camera error (" + error + ") - is another app using it?",
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }, camHandler);
        } catch (CameraAccessException | SecurityException e) {
            opening = false;
            Toast.makeText(this, "Cannot open camera: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static Size chooseSize(Size[] sizes) {
        Size best = null;
        long bestScore = Long.MAX_VALUE;
        for (Size s : sizes) {
            int min = Math.min(s.getWidth(), s.getHeight());
            long area = (long) s.getWidth() * s.getHeight();
            if (min >= 700 && area < bestScore) {
                bestScore = area;
                best = s;
            }
        }
        if (best == null) {
            long largest = 0;
            for (Size s : sizes) {
                long area = (long) s.getWidth() * s.getHeight();
                if (area > largest) { largest = area; best = s; }
            }
        }
        return best;
    }

    /** Sizes and centres the TextureView so the preview keeps square pixels (centre-crop). */
    private void layoutTexture() {
        final View root = (View) textureView.getParent();
        Runnable task = new Runnable() {
            @Override
            public void run() {
                int sw = root.getWidth(), sh = root.getHeight();
                if (sw == 0 || sh == 0 || previewSize == null) return;
                boolean swap = sensorOrientation == 90 || sensorOrientation == 270;
                float cw = swap ? previewSize.getHeight() : previewSize.getWidth();
                float ch = swap ? previewSize.getWidth() : previewSize.getHeight();
                float scale = Math.max(sw / cw, sh / ch);
                int vw = Math.round(cw * scale), vh = Math.round(ch * scale);
                texLeft = (sw - vw) / 2;
                texTop = (sh - vh) / 2;
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(vw, vh);
                lp.leftMargin = texLeft;
                lp.topMargin = texTop;
                textureView.setLayoutParams(lp);
            }
        };
        if (root.getWidth() > 0) ui.post(task);
        else root.post(task);
    }

    private void startPreview() {
        try {
            SurfaceTexture st = textureView.getSurfaceTexture();
            if (camera == null) return;
            if (st == null) {
                ui.postDelayed(new Runnable() {
                    @Override
                    public void run() { startPreview(); }
                }, 120);
                return;
            }
            st.setDefaultBufferSize(previewSize.getWidth(), previewSize.getHeight());
            final Surface surface = new Surface(st);
            final CaptureRequest.Builder req =
                    camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            req.addTarget(surface);
            req.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO);
            camera.createCaptureSession(Arrays.asList(surface),
                    new CameraCaptureSession.StateCallback() {
                        @Override
                        public void onConfigured(CameraCaptureSession s) {
                            if (camera == null) return;
                            session = s;
                            try {
                                s.setRepeatingRequest(req.build(), null, camHandler);
                            } catch (CameraAccessException e) {
                                // camera went away; onResume will retry next time
                            }
                        }
                        @Override
                        public void onConfigureFailed(CameraCaptureSession s) {
                            ui.post(new Runnable() {
                                @Override
                                public void run() {
                                    Toast.makeText(ScanActivity.this,
                                            "Could not start camera preview", Toast.LENGTH_LONG).show();
                                }
                            });
                        }
                    }, camHandler);
        } catch (CameraAccessException e) {
            Toast.makeText(this, "Camera error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] grants) {
        if (code == REQ_CAMERA) {
            permissionAsked = false;
            if (grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) {
                // onResume runs after this callback and will start the camera
                // thread; try here too in case we're already resumed.
                tryOpenCamera();
            } else {
                Toast.makeText(this,
                        "Camera permission is needed to scan the cube", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    // --- overlay ----------------------------------------------------------

    private class OverlayView extends View {
        private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint chipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint chipEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        OverlayView(Context c) {
            super(c);
            gridPaint.setStyle(Paint.Style.STROKE);
            gridPaint.setStrokeWidth(dp(2));
            gridPaint.setColor(0xCCFFFFFF);
            chipEdge.setStyle(Paint.Style.STROKE);
            chipEdge.setStrokeWidth(dp(2));
            chipEdge.setColor(0x66000000);
        }

        RectF gridRect() {
            int w = getWidth(), h = getHeight();
            float side = Math.min(w, h) * 0.72f;
            float cx = w / 2f, cy = h * 0.44f;
            return new RectF(cx - side / 2, cy - side / 2, cx + side / 2, cy + side / 2);
        }

        RectF cellRect(int i) {
            RectF g = gridRect();
            float cell = g.width() / 3f;
            int row = i / 3, col = i % 3;
            float pad = cell * 0.06f;
            return new RectF(g.left + col * cell + pad, g.top + row * cell + pad,
                    g.left + (col + 1) * cell - pad, g.top + (row + 1) * cell - pad);
        }

        @Override
        protected void onDraw(Canvas c) {
            RectF g = gridRect();
            float cell = g.width() / 3f;
            c.drawRoundRect(g, dp(6), dp(6), gridPaint);
            for (int i = 1; i < 3; i++) {
                c.drawLine(g.left + i * cell, g.top, g.left + i * cell, g.bottom, gridPaint);
                c.drawLine(g.left, g.top + i * cell, g.right, g.top + i * cell, gridPaint);
            }
            if (pending != null) {
                for (int i = 0; i < 9; i++) {
                    RectF r = cellRect(i);
                    chipPaint.setColor(Palette.COLORS[pending[i]]);
                    c.drawRoundRect(r, dp(8), dp(8), chipPaint);
                    c.drawRoundRect(r, dp(8), dp(8), chipEdge);
                }
            }
            // progress dots for captured faces
            float dr = dp(6);
            float y = g.bottom + dp(26);
            for (int k = 0; k < 6; k++) {
                float x = getWidth() / 2f + (k - 2.5f) * dp(22);
                if (faces[k] != null) {
                    dotPaint.setColor(Palette.COLORS[faces[k][4]]);
                } else {
                    dotPaint.setColor(k == faceIdx ? 0xFFFFFFFF : 0x44FFFFFF);
                }
                c.drawCircle(x, y, dr, dotPaint);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (pending == null || e.getActionMasked() != MotionEvent.ACTION_DOWN) return false;
            for (int i = 0; i < 9; i++) {
                if (cellRect(i).contains(e.getX(), e.getY())) {
                    pending[i] = (pending[i] + 1) % 6;
                    invalidate();
                    return true;
                }
            }
            return false;
        }
    }
}
