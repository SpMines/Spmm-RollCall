# Keep WebView JS Interface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
