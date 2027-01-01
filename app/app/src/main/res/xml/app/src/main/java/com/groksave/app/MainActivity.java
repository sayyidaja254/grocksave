package com.groksave.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import androidx.core.content.FileProvider;
import com.yausername.ffmpeg.FFmpeg;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;
import java.io.File;

public class MainActivity extends Activity {
    EditText input;
    TextView status;
    boolean ready = false;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 80, 48, 48);

        TextView title = new TextView(this);
        title.setText("GrockSave");
        title.setTextSize(32);
        root.addView(title);

        input = new EditText(this);
        input.setHint("Paste link video di sini");
        root.addView(input);

        Button mp4 = new Button(this);
        mp4.setText("Download MP4");
        mp4.setOnClickListener(v -> download(false));
        root.addView(mp4);

        Button mp3 = new Button(this);
        mp3.setText("Download MP3");
        mp3.setOnClickListener(v -> download(true));
        root.addView(mp3);

        status = new TextView(this);
        status.setText("Nyiapin mesin download...");
        root.addView(status);
        setContentView(root);

        if (Intent.ACTION_SEND.equals(getIntent().getAction())) {
            String shared = getIntent().getStringExtra(Intent.EXTRA_TEXT);
            if (shared != null) input.setText(shared);
        }

        new Thread(() -> {
            try {
                YoutubeDL.getInstance().init(this);
                FFmpeg.getInstance().init(this);
                ready = true;
                runOnUiThread(() -> status.setText("Siap. Paste link terus pencet download."));
            } catch (Exception e) {
                runOnUiThread(() -> status.setText("Gagal siap: " + e.getMessage()));
            }
        }).start();
    }

    void download(boolean audio) {
        String url = input.getText().toString().trim();
        if (!ready) { status.setText("Tunggu bentar, belum siap."); return; }
        if (url.isEmpty()) { status.setText("Linknya kosong cok."); return; }

        File dir = new File(getExternalFilesDir(null), "downloads");
        dir.mkdirs();
        status.setText("Download jalan... 0%");

        new Thread(() -> {
            try {
                YoutubeDLRequest req = new YoutubeDLRequest(url);
                req.addOption("-o", dir.getAbsolutePath() + "/%(title).80s.%(ext)s");
                req.addOption("--no-playlist");
                if (audio) {
                    req.addOption("-x");
                    req.addOption("--audio-format", "mp3");
                } else {
                    req.addOption("-f", "best[ext=mp4]/best");
                }
                YoutubeDL.getInstance().execute(req, (progress, eta, line) ->
                    runOnUiThread(() -> status.setText("Download jalan... " + (int) progress + "%")));

                File[] files = dir.listFiles();
                File newest = null;
                if (files != null) for (File f : files)
                    if (newest == null || f.lastModified() > newest.lastModified()) newest = f;

                File result = newest;
                runOnUiThread(() -> {
                    status.setText("Beres: " + (result == null ? "?" : result.getName()));
                    if (result != null) share(result, audio);
                });
            } catch (Exception e) {
                runOnUiThread(() -> status.setText("Gagal: " + e.getMessage()));
            }
        }).start();
    }

    void share(File file, boolean audio) {
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".provider", file);
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType(audio ? "audio/*" : "video/*");
        i.putExtra(Intent.EXTRA_STREAM, uri);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(i, "Simpan / kirim ke"));
    }
}
