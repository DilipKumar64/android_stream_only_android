package com.devdilipprajapat.android_stream_only_android

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.pedro.rtmp.utils.ConnectCheckerRtmp
import com.pedro.rtplibrary.rtmp.RtmpCamera1
import com.pedro.rtplibrary.view.OpenGlView

class MainActivity : AppCompatActivity(), ConnectCheckerRtmp {

    private lateinit var rtmpCamera: RtmpCamera1
    private lateinit var webView: WebView
    private lateinit var streamButton: Button
    private lateinit var openGlView: OpenGlView
    private val PERMISSIONS_REQUEST_CODE = 1

    private val handler = Handler(Looper.getMainLooper())
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(R.layout.activity_main)

        openGlView = findViewById(R.id.open_gl_view)
        webView = findViewById(R.id.web_view)
        streamButton = findViewById(R.id.stream_button)

        rtmpCamera = RtmpCamera1(openGlView, this)
        rtmpCamera.setReTries(10)
        // Make webview transparent and have it render offscreen
        webView.setBackgroundColor(Color.TRANSPARENT)
        webView.alpha = 0.01f // Make it invisible but keep it active for drawing
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                webView.loadUrl("javascript:document.body.style.backgroundColor = 'transparent';")
            }
        }
        webView.settings.javaScriptEnabled = true
        webView.loadUrl("https://superplayerauction.com/manage/ov/?actid=273")

        streamButton.setOnClickListener {
            if (rtmpCamera.isStreaming) {
                rtmpCamera.stopStream()
                streamButton.text = "Start Stream"
                startPreviewSafely()
            } else {
                val videoPrepared = rtmpCamera.prepareVideo(640, 480, 30, 1200 * 1024, 0)
                val audioPrepared = rtmpCamera.prepareAudio(128 * 1024, 44100, true)
                if (hasPermissions() && videoPrepared && audioPrepared) {
                    rtmpCamera.startStream("rtmp://a.rtmp.youtube.com/live2/97be-atc4-pder-xmg2-ecyh")
                    streamButton.text = "Stop Stream"
                } else {
                    Toast.makeText(this, "Error preparing stream or permissions not granted", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun startPreviewSafely() {
        openGlView.post {
            if (hasPermissions() && !rtmpCamera.isStreaming) {
                rtmpCamera.startPreview()
            }
        }
    }

    private fun hasPermissions(): Boolean {
        return (ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }

    private fun requestPermissions() {
        ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO), PERMISSIONS_REQUEST_CODE)
    }

    override fun onResume() {
        super.onResume()
        if (!hasPermissions()) {
            requestPermissions()
        } else {
            startPreviewSafely()
        }
    }

    override fun onPause() {
        super.onPause()
        if (rtmpCamera.isStreaming) {
            rtmpCamera.stopStream()
            streamButton.text = "Start Stream"
        }
        if (rtmpCamera.isOnPreview) {
            rtmpCamera.stopPreview()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSIONS_REQUEST_CODE) {
            if (hasPermissions()) {
                startPreviewSafely()
            } else {
                Toast.makeText(this, "Permissions denied", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onConnectionStartedRtmp(rtmpUrl: String) {}
    override fun onConnectionSuccessRtmp() {}
    override fun onConnectionFailedRtmp(reason: String) {
        runOnUiThread {
            Toast.makeText(this, "Connection failed: $reason", Toast.LENGTH_SHORT).show()
            rtmpCamera.stopStream()
            streamButton.text = "Start Stream"
        }
    }
    override fun onNewBitrateRtmp(bitrate: Long) {}
    override fun onDisconnectRtmp() {}
    override fun onAuthErrorRtmp() {}
    override fun onAuthSuccessRtmp() {}
}
