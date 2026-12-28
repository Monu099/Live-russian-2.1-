package com.multirium.mobile.launcher

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.multirium.mobile.R
import com.multirium.mobile.databinding.LauncherContainerBinding
import com.multirium.mobile.launcher.fragments.MainFragment
import com.multirium.mobile.launcher.util.ServerSelectionStore
import com.multirium.mobile.launcher.util.Lists
import com.multirium.mobile.launcher.web.ServerInfoResponse
import java.util.Timer
import java.util.TimerTask
import kotlin.jvm.internal.Intrinsics
import android.view.WindowInsets
import android.view.WindowInsetsController

class MainActivity : AppCompatActivity() {
    private var binding: LauncherContainerBinding? = null
    var serversLoading = true
        private set
    var serversLoadFailed = false
        private set

    private fun hideSystemUI() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.systemBars())
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Lists.slist.clear()
        Lists.slist.addAll(
            listOf(
                ServerInfoResponse(
                    1,
                    "188.127.241.74",
                    "2924",
                    "Brevo Mobile #1",
                    0,
                    0,
                    true,
                    "188.127.241.74:2924"
                ),
                ServerInfoResponse(
                    2,
                    "188.127.241.74",
                    "3431",
                    "Brevo Mobile #2",
                    0,
                    0,
                    true,
                    "188.127.241.74:3431"
                )
            )
        )
        serversLoading = false
        serversLoadFailed = false
        ServerSelectionStore.reconcile(this, Lists.slist)

        Config.initGamePath(this)
        var inflate: LauncherContainerBinding? = LauncherContainerBinding.inflate(
            layoutInflater
        )
        this.binding = inflate
        if (inflate == null) {
            Intrinsics.throwUninitializedPropertyAccessException("binding")
            inflate = null
        }
        setContentView(inflate!!.root as View)

        window.decorView.post {
            hideSystemUI()
        }

        if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_DENIED || checkSelfPermission(
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_DENIED || checkSelfPermission(
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_DENIED
        ) {
            requestPermissions(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    Manifest.permission.RECORD_AUDIO
                ), 1000
            )
        } else {
            startTimer()
        }
        //if(launcher == 0.01) {
        //replaceWithLauncherMainFragment();
        //}
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1000) {
            startLauncher()
        }
    }

    private fun startLauncher() {
        replaceWithLauncherMainFragment(MainFragment())
    }

    fun replaceWithLauncherMainFragment(fragment: Fragment) {
        var launcherContainerBinding = this.binding
        var cls: Class<*>? = null
        if (launcherContainerBinding == null) {
            Intrinsics.throwUninitializedPropertyAccessException("binding")
            launcherContainerBinding = null
        }
        launcherContainerBinding!!.loader.visibility = View.GONE
        launcherContainerBinding.loaderTitle.visibility = View.GONE
        val findFragmentById = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
        if (findFragmentById != null) {
            cls = findFragmentById.javaClass
        }
        if (Intrinsics.areEqual(cls as Any?, fragment.javaClass as Any)) {
            Log.d("FragmentTransaction", "Фрагмент уже отображается, пропуск замены.")
        } else if (supportFragmentManager.isStateSaved) {
            Log.w("FragmentTransaction", "FragmentManager state is saved, пропуск анимации.")
        } else {
            supportFragmentManager.beginTransaction().setCustomAnimations(
                R.anim.fade_in,
                R.anim.fade_out,
                R.anim.fade_in,
                R.anim.fade_out
            ).replace(R.id.fragmentContainer, fragment).commit()
        }
    }

    public override fun onDestroy() {
        super.onDestroy()
    }

    public override fun onRestart() {
        super.onRestart()
    }
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemUI()
        }
    }
    private fun startTimer() {
        val t = Timer()
        t.schedule(object : TimerTask() {
            override fun run() {
                runOnUiThread {
                    startLauncher()
                }
            }
        }, 3300L)
    }
}