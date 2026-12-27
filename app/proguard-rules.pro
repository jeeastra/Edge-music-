# Keep Glance ActionCallback zero-argument constructors for reflection instantiation under R8
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
