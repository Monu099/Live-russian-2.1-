package com.multirium.mobile.launcher.fragments;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;

import com.multirium.mobile.R;
import com.multirium.mobile.launcher.Utils;
import com.multirium.mobile.databinding.LauncherDownloadBinding;
import com.liulishuo.filedownloader.BaseDownloadTask;
import com.liulishuo.filedownloader.FileDownloadSampleListener;
import com.liulishuo.filedownloader.FileDownloader;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class DownloadFilesFragment extends Fragment {

    private LauncherDownloadBinding binding;

    private static final String URL =
            "https://drive.usercontent.google.com/download?id=1R5NAFu41A4aLTwxFl2VdOXpCmXrNDdsm&export=download&confirm=t";

    @Override
    public View onCreateView(
            LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {
        binding = LauncherDownloadBinding.inflate(inflater, container, false);
        ConstraintLayout root = binding.getRoot();

        FileDownloader.setup(requireContext());
        startDownload();

        return root;
    }

    private void startDownload() {
        Context context = requireContext();
        if (Utils.isGameInstalled()) {
            binding.loadingText.setText("Game files are already installed.");
            return;
        }

        File downloads = context.getExternalFilesDir(null);
        if (downloads == null || (!downloads.isDirectory() && !downloads.mkdirs())) {
            showFailure("Could not open the game files folder.");
            return;
        }

        File zipFile = new File(downloads, "cache.zip");
        if (zipFile.exists() && !zipFile.delete()) {
            showFailure("Could not remove the previous download.");
            return;
        }

        FileDownloader.getImpl()
                .create(URL)
                .setPath(zipFile.getAbsolutePath())
                .setCallbackProgressTimes(100)
                .setMinIntervalUpdateSpeed(100)
                .setListener(new FileDownloadSampleListener() {

                    @Override
                    protected void progress(
                            BaseDownloadTask task,
                            int soFarBytes,
                            int totalBytes
                    ) {
                        LauncherDownloadBinding current = binding;
                        if (current == null) return;

                        int percent = totalBytes > 0
                                ? (int) (soFarBytes * 100L / totalBytes)
                                : 0;
                        current.loadingText.setText("Downloading game files...");
                        current.loadingPercent.setText(percent + "%");
                        current.progressBar.setProgress(percent);
                    }

                    @Override
                    protected void completed(BaseDownloadTask task) {
                        LauncherDownloadBinding current = binding;
                        if (current == null) return;
                        current.loadingText.setText("Verifying and extracting...");
                        current.loadingPercent.setText("2/2");
                        unzipAsync(task.getTargetFilePath());
                    }

                    @Override
                    protected void error(
                            BaseDownloadTask task,
                            Throwable e
                    ) {
                        android.util.Log.e("BREVO_CACHE", "Game files download failed", e);
                        showFailure("Could not download game files. Check the link and your connection.");
                    }
                }).start();
    }

    private void unzipAsync(String zipPath) {
        final Activity activity = getActivity();
        if (activity == null) return;
        final Context appContext = requireContext().getApplicationContext();

        new Thread(() -> {
            try {
                File targetDir = appContext.getExternalFilesDir(null);
                if (targetDir == null) throw new IOException("Game-data directory is unavailable");

                File stagingDir = new File(targetDir, ".cache-staging");
                deleteRecursively(stagingDir);
                if (!stagingDir.mkdirs()) throw new IOException("Cannot create extraction directory");

                unzip(new File(zipPath), stagingDir);
                if (!Utils.prepareClientSettingsAt(appContext, stagingDir)
                        || !Utils.isGameInstalledAt(stagingDir)) {
                    throw new IOException("Downloaded archive does not contain complete game files");
                }

                installStagedFiles(stagingDir, targetDir);
                if (!Utils.isGameInstalledAt(targetDir)) {
                    throw new IOException("Installed game files did not pass validation");
                }

                new File(zipPath).delete();
                deleteRecursively(stagingDir);

                activity.runOnUiThread(() -> {
                    if (!isAdded() || binding == null) return;
                    Toast.makeText(
                            activity,
                            "Game installed successfully!",
                            Toast.LENGTH_SHORT
                    ).show();

                    getParentFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragmentContainer, new MainFragment())
                            .commit();
                });

            } catch (Exception e) {
                android.util.Log.e("BREVO_CACHE", "Game archive extraction failed", e);
                activity.runOnUiThread(() -> showFailure(
                        "The game archive is damaged or the download link is invalid."
                ));
            }
        }, "brevo-game-cache-install").start();
    }

    private void installStagedFiles(File stagingDir, File targetDir) throws IOException {
        File[] stagedFiles = stagingDir.listFiles();
        if (stagedFiles == null || stagedFiles.length == 0) {
            throw new IOException("Game archive is empty");
        }

        for (File staged : stagedFiles) {
            File destination = new File(targetDir, staged.getName());
            if (staged.getName().equalsIgnoreCase("SAMP") && destination.isDirectory()) {
                File stagedSettings = new File(staged, "settings.ini");
                File installedSettings = new File(destination, "settings.ini");
                if (!installedSettings.isFile() && stagedSettings.isFile()
                        && !stagedSettings.renameTo(installedSettings)) {
                    throw new IOException("Cannot install client settings");
                }
                deleteRecursively(staged);
                continue;
            }

            deleteRecursively(destination);
            if (!staged.renameTo(destination)) {
                throw new IOException("Cannot install " + staged.getName());
            }
        }
    }

    private void unzip(File zipFile, File targetDir) throws IOException {
        String rootPath = targetDir.getCanonicalPath() + File.separator;
        int extractedFiles = 0;
        byte[] buffer = new byte[8192];

        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                String entryName = entry.getName();
                if (entryName.equals("files/")) {
                    zis.closeEntry();
                    continue;
                }
                if (entryName.startsWith("files/")) {
                    entryName = entryName.substring("files/".length());
                }
                if (entryName.isEmpty()) {
                    zis.closeEntry();
                    continue;
                }

                File destination = new File(targetDir, entryName);
                if (!destination.getCanonicalPath().startsWith(rootPath)) {
                    throw new IOException("Archive contains an invalid path");
                }

                if (entry.isDirectory()) {
                    if (!destination.isDirectory() && !destination.mkdirs()) {
                        throw new IOException("Cannot create archive directory");
                    }
                } else {
                    File parent = destination.getParentFile();
                    if (parent == null || (!parent.isDirectory() && !parent.mkdirs())) {
                        throw new IOException("Cannot create archive parent directory");
                    }
                    try (FileOutputStream output = new FileOutputStream(destination)) {
                        int length;
                        while ((length = zis.read(buffer)) != -1) {
                            output.write(buffer, 0, length);
                        }
                    }
                    extractedFiles++;
                }
                zis.closeEntry();
            }
        }

        if (extractedFiles == 0) throw new IOException("Downloaded file is not a game ZIP");
    }

    private void deleteRecursively(File file) throws IOException {
        if (!file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) deleteRecursively(child);
        }
        if (!file.delete()) throw new IOException("Cannot remove " + file.getName());
    }

    private void showFailure(String message) {
        Activity activity = getActivity();
        if (activity == null) return;
        activity.runOnUiThread(() -> {
            LauncherDownloadBinding current = binding;
            if (current == null) return;
            current.loadingText.setText(message);
            Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
