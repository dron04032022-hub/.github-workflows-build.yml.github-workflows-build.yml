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
        if (ln != null) {
          ln.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
          startActivity(ln);
        }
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
    if (u == null) {
      showParseError();
      return;
    }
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
    if (!ok(apk)) {
      showParseError();
      return;
    }
    showInstalling();
    new Thread(() -> {
      PackageInstaller pi = getPackageManager().getPackageInstaller();
      PackageInstaller.Session s = null;
      try {
        sid = pi.createSession(new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL));
        s = pi.openSession(sid);
        long total = apk.length();
        long done = 0L;
        try (InputStream in = new FileInputStream(apk);
             OutputStream out = s.openWrite("base.apk", 0, total)) {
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
        PendingIntent cb = PendingIntent.getBroadcast(
            this, sid, new Intent(this, Result.class), PendingIntent.FLAG_UPDATE_CURRENT);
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

  private boolean ok(File f) {
    return f != null && f.exists() && f.isFile() && f.length() > 0;
  }

  private File obtain(Uri u) {
    String name = null;
    String data = null;
    long size = -1L;
    if ("content".equals(u.getScheme())) {
      try (Cursor c = getContentResolver().query(u, null, null, null, null)) {
        if (c != null && c.moveToFirst()) {
          int di = c.getColumnIndex("_data");
          if (di >= 0) data = c.getString(di);
          int ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
          if (ni >= 0) name = c.getString(ni);
          int si = c.getColumnIndex(OpenableColumns.SIZE);
          if (si >= 0 && !c.isNull(si)) size = c.getLong(si);
        }
      } catch (Exception ignored) {}
    }
    File local = findLocal(u, data, name, size);
    if (local != null) return local;
    File dir = getExternalCacheDir();
    if (dir == null) return null;
    File cached = new File(dir, Integer.toHexString(u.toString().hashCode()) + ".apk");
    if (ok(cached) && (size <= 0 || cached.length() == size)) return cached;
    try (InputStream in = getContentResolver().openInputStream(u);
         OutputStream out = new FileOutputStream(cached)) {
      byte[] buf = new byte[524288];
      int n;
      while (in != null && (n = in.read(buf)) != -1) out.write(buf, 0, n);
      out.flush();
      return cached;
    } catch (Exception e) {
      return null;
    }
  }

  private File findLocal(Uri u, String data, String name, long size) {
    if ("file".equals(u.getScheme()) && u.getPath() != null) return new File(u.getPath());
    if (data != null) {
      File f = new File(data);
      if (ok(f)) return f;
    }
    String[] bases = {
      Environment.getExternalStorageDirectory().getAbsolutePath(),
      "/storage/emulated/0",
      "/sdcard"
    };
    String raw = Uri.decode(u.getPath() != null ? u.getPath() : "");
    if (!raw.isEmpty()) {
      int sIdx = raw.indexOf("/storage/");
      if (sIdx >= 0) {
        File f = new File(raw.substring(sIdx));
        if (ok(f)) return f;
      }
      for (String p : new String[]{"/files/", "/external_files/", "/external/", "/root/"}) {
        int idx = raw.indexOf(p);
        if (idx >= 0) {
          String tail = raw.substring(idx + p.length());
          if (tail.startsWith("storage/")) {
            File f = new File("/" + tail);
            if (ok(f)) return f;
          }
          for (String b : bases) {
            File f = new File(b, tail);
            if (ok(f)) return f;
          }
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
      for (File r : roots) {
        File h = scan(r, name, size, 3);
        if (h != null) return h;
      }
    }
    return null;
  }

  private File scan(File d, String name, long size, int depth) {
    if (d == null || depth < 0 || !d.isDirectory()) return null;
    if (name != null) {
      File f = new File(d, name);
      if (ok(f) && (size <= 0 || f.length() == size)) return f;
    }
    File[] ls = d.listFiles();
    if (ls == null) return null;
    for (File f : ls) {
      if (ok(f) && size > 100000L && f.length() == size) return f;
    }
    for (File f : ls) {
      if (f.isDirectory()) {
        File h = scan(f, name, size, depth - 1);
        if (h != null) return h;
      }
    }
    return null;
  }
}
