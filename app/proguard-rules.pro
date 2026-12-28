# XHalo ProGuard / R8 rules
-keepattributes *Annotation*
-keep class com.xhalo.app.feature.standby.StandByTileService { *; }
-keep class com.xhalo.app.feature.standby.StandByPromptService { *; }
-keep class com.xhalo.app.feature.power.PowerWidgetProvider { *; }
-keep class com.xhalo.app.feature.power.PowerWidgetUpdateService { *; }
-keepclassmembers class * extends android.content.BroadcastReceiver {
    public <init>();
    public void onReceive(android.content.Context, android.content.Intent);
}
