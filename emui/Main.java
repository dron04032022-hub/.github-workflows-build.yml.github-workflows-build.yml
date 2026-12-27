package e;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.OpenableColumns;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class Main extends Activity {
  private ImageView hIcon;
  private TextView hTitle;
  private FrameLayout body;
  private LinearLayout footer;
  private ProgressBar bar;
  private File apk;
  private String pkg;
  private String label;
  private Drawable icon;
  private volatile boolean cancelled;
  private int sid = -1;
  private final Handler ui = new Handler(Looper.getMainLooper());

  private final BroadcastReceiver rx = new BroadcastReceiver() {
    @Override
    public void onReceive(Context c, Intent i) {
      int st = i.getIntExtra("st", -999);
      if (st == PackageInstaller.STATUS_SUCCESS) {
        showDone(true, null);
      } else if (st == PackageInstaller.STATUS_FAILURE_ABORTED) {
        finish();
      } else {
        showDone(false, i.getStringExtra("msg"));
      }
    }
  };

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().setStatusBarColor(0xFFEDEDED);
    getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackgroundColor(0xFFFFFFFF);
    LinearLayout hdr = new LinearLayout(this);
    hdr.setGravity(Gravity.CENTER_VERTICAL);
    hdr.setBackgroundColor(0xFFF5F5F5);
    hdr.setPadding(dp(14), dp(10), dp(14), dp(10));
    hIcon = new ImageView(this);
    hdr.addView(hIcon, new LinearLayout.LayoutParams(dp(28), dp(28)));
    hTitle = new TextView(this);
    hTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
    hTitle.setTextColor(0xFF212121);
    hTitle.setSingleLine(true);
    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1f);
    tp.leftMargin = dp(12);
    hdr.addView(hTitle, tp);
    root.addView(hdr, new LinearLayout.LayoutParams(-1, dp(52)));
    View line = new View(this);
    line.setBackgroundColor(0xFFDCDCDC);
    root.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
    body = new FrameLayout(this);
    root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1f));
    footer = new LinearLayout(this);
    footer.setGravity(Gravity.CENTER_VERTICAL);
    footer.setBackgroundColor(0xFFF7F7F7);
    footer.setPadding(dp(12), dp(10), dp(12), dp(10));
    root.addView(footer, new LinearLayout.LayoutParams(-1, dp(64)));
    setContentView(root);
    registerReceiver(rx, new IntentFilter(Result.ACT));
    handle(getIntent());
  }

  @Override
  protected void onNewIntent(Intent i) {
    super.onNewIntent(i);
    setIntent(i);
    handle(i);
  }

  @Override
  protected void onDestroy() {
    cancelled = true;
    try { unregisterReceiver(rx); } catch (Exception ignored) {}
    super.onDestroy();
  }

  private int dp(int v) {
    return (int) TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
  }

  private Button btn(String t) {
    GradientDrawable n = new GradientDrawable();
    n.setColor(0xFFEAEAEA);
    n.setCornerRadius(dp(4));
    n.setStroke(dp(1), 0xFFD2D2D2);
    GradientDrawable p = new GradientDrawable();
    p.setColor(0xFFDADADA);
    p.setCornerRadius(dp(4));
    p.setStroke(dp(1), 0xFFC0C0C0);
    StateListDrawable s = new StateListDrawable();
    s.addState(new int[]{android.R.attr.state_pressed}, p);
    s.addState(new int[]{}, n);
    Button b = new Button(this);
    b.setText(t);
    b.setAllCaps(true);
    b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
    b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
    b.setTextColor(0xFF0B57D0);
    b.setBackground(s);
    b.setStateListAnimator(null);
    return b;
  }

  private View glyph(final boolean check) {
    return new View(this) {
      private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
      @Override
      protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        p.setColor(0xFFBDBDBD);
        if (check) {
          p.setStyle(Paint.Style.STROKE);
          p.setStrokeWidth(dp(8));
          p.setStrokeCap(Paint.Cap.SQUARE);
          Path pt = new Path();
          pt.moveTo(cx - dp(28), cy + dp(2));
          pt.lineTo(cx - dp(8), cy + dp(22));
          pt.lineTo(cx + dp(30), cy - dp(20));
          c.drawPath(pt, p);
        } else {
          p.setStyle(Paint.Style.FILL);
          c.drawRect(cx - dp(8), dp(4), cx + dp(8), dp(36), p);
          Path pt = new Path();
          pt.moveTo(cx - dp(26), dp(34));
          pt.lineTo(cx + dp(26), dp(34));
          pt.lineTo(cx, dp(62));
          pt.close();
          c.drawPath(pt, p);
          c.drawRect(cx - dp(26), dp(68), cx + dp(26), dp(74), p);
        }
      }
    };
  }

  private LinearLayout box(int topDp) {
    body.removeAllViews();
    LinearLayout b = new LinearLayout(this);
    b.setOrientation(LinearLayout.VERTICAL);
    b.setGravity(Gravity.CENTER_HORIZONTAL);
    b.setPadding(dp(24), dp(topDp), dp(24), dp(24));
    body.addView(b, new FrameLayout.LayoutParams(-1, -1));
    return b;
  }

  private void putMsg(LinearLayout b, String s) {
    TextView tv = new TextView(this);
    tv.setText(s);
    tv.setGravity(Gravity.CENTER_HORIZONTAL);
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
    tv.setTextColor(0xFF212121);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
    lp.topMargin = dp(12);
    b.addView(tv, lp);
  }

  private void showWaiting() {
    hIcon.setImageResource(android.R.drawable.stat_sys_download);
    hIcon.setColorFilter(0xFF1976D2);
    hTitle.setText("Неизвестное приложение");
    LinearLayout b = box(140);
    b.addView(glyph(false), new LinearLayout.LayoutParams(dp(80), dp(80)));
    LinearLayout segs = new LinearLayout(this);
    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(230), dp(6));
    sp.topMargin = dp(18);
    for (int k = 0; k < 5; k++) {
      View s = new View(this);
      s.setBackgroundColor(0xFF39B5BE);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
      if (k < 4) lp.rightMargin = dp(3);
      segs.addView(s, lp);
    }
    b.addView(segs, sp);
    putMsg(b, "Подождите...");
    footer.removeAllViews();
    Button c = btn("ОТМЕНА");
    c.setOnClickListener(v -> { cancelled = true; finish(); });
    footer.addView(c, new LinearLayout.LayoutParams(-1, dp(44)));
  }

  private void showParseError() {
    AlertDialog d = new AlertDialog.Builder(this)
        .setMessage("Ошибка при синтаксическом анализе пакета.")
        .setCancelable(false)
        .setPositiveButton("ОК", (x, w) -> finish())
        .create();
    d.show();
    Button ok = d.getButton(DialogInterface.BUTTON_POSITIVE);
    if (ok != null) {
      ok.setTextColor(0xFF0B57D0);
      ok.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
    }
  }

  private void showConfirm() {
    hIcon.clearColorFilter();
    if (icon != null) hIcon.setImageDrawable(icon);
    else hIcon.setImageResource(android.R.drawable.sym_def_app_icon);
    hTitle.setText(label != null ? label : "Приложение");
    body.removeAllViews();
    TextView tv = new TextView(this);
    tv.setText("Это приложение не требует специальных разрешений. Установить его?");
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
    tv.setTextColor(0xFF212121);
    tv.setPadding(dp(16), dp(22), dp(16), dp(16));
    body.addView(tv, new FrameLayout.LayoutParams(-1, -2));
    footer.removeAllViews();
    Button c = btn("ОТМЕНА");
    c.setOnClickListener(v -> finish());
    LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, dp(44), 1f);
    l1.rightMargin = dp(10);
    footer.addView(c, l1);
    Button ok = btn("УСТАНОВИТЬ");
    ok.setOnClickListener(v -> startInstall());
    footer.addView(ok, new LinearLayout.LayoutParams(0, dp(44), 1f));
  }

  private void showInstalling() {
    LinearLayout b = box(140);
    b.addView(glyph(false), new LinearLayout.LayoutParams(dp(80), dp(80)));
    bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    bar.setMax(100);
    bar.setProgress(15);
    bar.setProgressTintList(ColorStateList.valueOf(0xFF1E88E5));
    bar.setProgressBackgroundTintList(ColorStateList.valueOf(0xFFE0E0E0));
    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(230), dp(6));
    bp.topMargin = dp(18);
    b.addView(bar, bp);
    putMsg(b, "Установка...");
    footer.removeAllViews();
    Button c = btn("ОТМЕНА");
    c.setOnClickListener(v -> {
      cancelled = true;
      if (sid >= 0) {
        try { getPackageManager().getPackageInstaller().abandonSession(sid); } catch (Exception ignored) {}
      }
      finish();
    });
