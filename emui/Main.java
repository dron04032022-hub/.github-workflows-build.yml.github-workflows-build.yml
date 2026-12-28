package e;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.io.*;

public class Main extends Activity {
  private ImageView hIcon;
  private TextView hTitle;
  private FrameLayout body;
  private LinearLayout footer;
  private ProgressBar bar;
  private File apk;
  private String pkg, label;
  private Drawable icon;
  private volatile boolean cancelled;
  private int sid = -1;
  private final Handler ui = new Handler(Looper.getMainLooper());

  private final BroadcastReceiver rx = new BroadcastReceiver() {
    @Override
    public void onReceive(Context c, Intent i) {
      int st = i.getIntExtra("st", -999);
      if (st == PackageInstaller.STATUS_SUCCESS) showDone(true, null);
      else if (st == PackageInstaller.STATUS_FAILURE_ABORTED) finish();
      else showDone(false, i.getStringExtra("msg"));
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
    return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
  }

  private Button btn(String t) {
    GradientDrawable n = new GradientDrawable();
    n.setColor(0xFFEAEAEA); n.setCornerRadius(dp(4)); n.setStroke(dp(1), 0xFFD2D2D2);
    GradientDrawable p = new GradientDrawable();
    p.setColor(0xFFDADADA); p.setCornerRadius(dp(4)); p.setStroke(dp(1), 0xFFC0C0C0);
    StateListDrawable s = new StateListDrawable();
    s.addState(new int[]{android.R.attr.state_pressed}, p);
    s.addState(new int[]{}, n);
    Button b = new Button(this);
    b.setText(t); b.setAllCaps(true); b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
    b.setTypeface(Typeface.DEFAULT, Typeface.BOLD); b.setTextColor(0xFF0B57D0);
    b.setBackground(s); b.setStateListAnimator(null);
    return b;
  }

  private View glyph(final boolean check) {
    return new View(this) {
      private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
      @Override
      protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        p.setColor(0xFFBDBDBD);
        if (check) {
          p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(8)); p.setStrokeCap(Paint.Cap.SQUARE);
          Path pt = new Path();
          pt.moveTo(cx - dp(28), cy + dp(2)); pt.lineTo(cx - dp(8), cy + dp(22)); pt.lineTo(cx + dp(30), cy - dp(20));
          c.drawPath(pt, p);
        } else {
          p.setStyle(Paint.Style.FILL);
          c.drawRect(cx - dp(8), dp(4), cx + dp(8), dp(36), p);
          Path pt = new Path();
          pt.moveTo(cx - dp(26), dp(34)); pt.lineTo(cx + dp(26), dp(34)); pt.lineTo(cx, dp(62)); pt.close();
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
    tv.setText(s); tv.setGravity(Gravity.CENTER_HORIZONTAL);
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16); tv.setTextColor(0xFF212121);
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
    if (ok != null) { ok.setTextColor(0xFF0B57D0); ok.setTypeface(Typeface.DEFAULT, Typeface.BOLD); }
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
    bar.setMax(100); bar.setProgress(15);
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
      if (sid >= 0) { try { getPackageManager().getPackageInstaller().abandonSession(sid); } catch (Exception ignored) {} }
      finish();
    });
    footer.addView(c, new LinearLayout.LayoutParams(-1, dp(44)));
  }

  private void showDone(boolean ok, String err) {
    LinearLayout b = box(155);
    if (ok) b.addView(glyph(true), new LinearLayout.LayoutParams(dp(80), dp(72)));
    putMsg(b, ok ? "Приложение установлено." : ("Приложение не установлено." + (err != null ? "\n" + err : "")));
    footer.removeAllViews();
    Button done = btn("ГОТОВО");
    done.setOnClickListener(v -> finish());
    if (ok) {
      LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, dp(44), 1f);
      l1.rightMargin = dp(10);
      footer.addView(done, l1);
      Button open = btn("ОТКРЫТЬ");
      Intent ln = pkg != null ? getPackageManager().getLaunchIntentForPackage(pkg) : null;
      open.setEnabled(ln != null);
      open.setTextColor(ln != null ? 0xFF0B57D0 : 0xFF9E9E9E);
      open.setOnClickListener(v -> {
        if (ln != null) { ln.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(ln); }
        finish();
      });
      footer.addView(open, new LinearLayout.LayoutParams(0, dp(44), 1f));
    } else {
      footer.addView(done, new LinearLayout.LayoutParams(-1, dp(44)));
    }
  }

    private void handle(Intent intent) {
    cancelled = false;
    showWaiting();
    Uri u = intent != null ? intent.getData() : null;
    if (u == null) { showParseError(); return; }
    long t0 = SystemClock.uptimeMillis();
    new Thread(() -> {
      File f = obtain(u);
      PackageInfo pi = null;
      if (ok(f)) {
        PackageManager pm = getPackageManager();
        pi = pm.getPackageArchiveInfo(f.getAbsolutePath(), 0);
        if (pi != null && pi.applicationInfo != null) {
          pi.applicationInfo.sourceDir = f.getAbsolutePath();
          pi.applicationInfo.publicSourceDir = f.getAbsolutePath();
          CharSequence cs = pm.getApplicationLabel(pi.applicationInfo);
          label = cs != null ? cs.toString() : pi.packageName;
          icon = pm.getApplicationIcon(pi.applicationInfo);
          pkg = pi.packageName;
        }
      }
      long wait = 450L - (SystemClock.uptimeMillis() - t0);
      if (wait > 0) SystemClock.sleep(wait);
      if (cancelled) return;
      boolean valid = pi != null;
      ui.post(() -> {
        if (!cancelled) {
          if (!valid) showParseError();
          else { apk = f; showConfirm(); }
        }
      });
    }).start();
  }

  private void startInstall() {
    if (!ok(apk)) { showParseError(); return; }
    showInstalling();
    new Thread(() -> {
      PackageInstaller pi = getPackageManager().getPackageInstaller();
      PackageInstaller.Session s = null;
      try {
        sid = pi.createSession(new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL));
        s = pi.openSession(sid);
        long total = apk.length(), done = 0L;
        try (InputStream in = new FileInputStream(apk); OutputStream out = s.openWrite("base.apk", 0, total)) {
          byte[] buf = new byte[262144];
          int n;
          while ((n = in.read(buf)) != -1) {
            if (cancelled) { s.abandon(); return; }
            out.write(buf, 0, n);
            done += n;
            int pct = total > 0 ? (int) Math.min(85, 15 + (done * 70L) / total) : 50;
            ui.post(() -> { if (bar != null) bar.setProgress(pct); });
          }
          s.fsync(out);
        }
        PendingIntent cb = PendingIntent.getBroadcast(this, sid, new Intent(this, Result.class), PendingIntent.FLAG_UPDATE_CURRENT);
        s.commit(cb.getIntentSender());
      } catch (Exception e) {
        if (s != null) { try { s.abandon(); } catch (Exception ignored) {} }
        String msg = e.getMessage();
        ui.post(() -> { if (!cancelled) showDone(false, msg); });
      } finally {
        if (s != null) { try { s.close(); } catch (Exception ignored) {} }
      }
    }).start();
  }

  private boolean ok(File f) { return f != null && f.exists() && f.isFile() && f.length() > 0; }

  private File obtain(Uri u) {
    String name = null, data = null;
    long size = -1L;
    if ("content".equals(u.getScheme())) {
      try (Cursor c = getContentResolver().query(u, null, null, null, null)) {
        if (c != null && c.moveToFirst()) {
          int di = c.getColumnIndex("_data"); if (di >= 0) data = c.getString(di);
          int ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (ni >= 0) name = c.getString(ni);
          int si = c.getColumnIndex(OpenableColumns.SIZE); if (si >= 0 && !c.isNull(si)) size = c.getLong(si);
        }
      } catch (Exception ignored) {}
    }
    File local = findLocal(u, data, name, size);
    if (local != null) return local;
    File dir = getExternalCacheDir();
    if (dir == null) return null;
    File cached = new File(dir, Integer.toHexString(u.toString().hashCode()) + ".apk");
    if (ok(cached) && (size <= 0 || cached.length() == size)) return cached;
    try (InputStream in = getContentResolver().openInputStream(u); OutputStream out = new FileOutputStream(cached)) {
      byte[] buf = new byte[524288];
      int n;
      while (in != null && (n = in.read(buf)) != -1) out.write(buf, 0, n);
      out.flush();
      return cached;
    } catch (Exception e) { return null; }
  }

  private File findLocal(Uri u, String data, String name, long size) {
    if ("file".equals(u.getScheme()) && u.getPath() != null) return new File(u.getPath());
    if (data != null) { File f = new File(data); if (ok(f)) return f; }
    String[] bases = { Environment.getExternalStorageDirectory().getAbsolutePath(), "/storage/emulated/0", "/sdcard" };
    String raw = Uri.decode(u.getPath() != null ? u.getPath() : "");
    if (!raw.isEmpty()) {
      int sIdx = raw.indexOf("/storage/");
      if (sIdx >= 0) { File f = new File(raw.substring(sIdx)); if (ok(f)) return f; }
      for (String p : new String[]{"/files/", "/external_files/", "/external/", "/root/"}) {
        int idx = raw.indexOf(p);
        if (idx >= 0) {
          String tail = raw.substring(idx + p.length());
          if (tail.startsWith("storage/")) { File f = new File("/" + tail); if (ok(f)) return f; }
          for (String b : bases) { File f = new File(b, tail); if (ok(f)) return f; }
        }
      }
    }
    for (String b : bases) {
      File ext = new File(b);
      File[] roots = {
        new File(ext, "Download"),
        new File(ext, "Android/data/org.thunderdog.challegram/files/documents"),
        new File(ext, "Android/data/org.thunderdog.challegram/files"),
        new File(ext, "Telegram/Telegram Documents")
      };
      for (File r : roots) { File h = scan(r, name, size, 3); if (h != null) return h; }
    }
    return null;
  }

  private File scan(File d, String name, long size, int depth) {
    if (d == null || depth < 0 || !d.isDirectory()) return null;
    if (name != null) { File f = new File(d, name); if (ok(f) && (size <= 0 || f.length() == size)) return f; }
    File[] ls = d.listFiles();
    if (ls == null) return null;
    for (File f : ls) { if (ok(f) && size > 100000L && f.length() == size) return f; }
    for (File f : ls) { if (f.isDirectory()) { File h = scan(f, name, size, depth - 1); if (h != null) return h; } }
    return null;
  }
}

