package com.sanketai.com

import android.os.Bundle
import android.view.View
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import com.sanketai.com.databinding.ActivityPdfViewerBinding


class PdfViewerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPdfViewerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityPdfViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val pdfUrl = intent.getStringExtra("pdf_url") ?: return

        val viewerUrl =
            "https://drive.google.com/viewerng/viewer?embedded=true&url=$pdfUrl"

        binding.pdfWebView.settings.javaScriptEnabled = true

        binding.pdfWebView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: android.webkit.WebView?, url: String?) {
                binding.pdfLoader.visibility = View.GONE
            }
        }

        binding.pdfWebView.loadUrl(viewerUrl)

        binding.btnBack.setOnClickListener {
            finish()
        }
    }
}