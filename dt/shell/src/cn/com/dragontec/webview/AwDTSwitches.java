package cn.com.dragontec.webview;

/**
 * Contains all of the command line switches that are specific to the test shell of
 * the android_webview glue layer.
 */
public abstract class AwDTSwitches {
    // Deprecated: instead, run "atrace webview".
    public static final String ENABLE_ATRACE = "enable-atrace";

    // Prevent instantiation.
    private AwDTSwitches() {}
}
