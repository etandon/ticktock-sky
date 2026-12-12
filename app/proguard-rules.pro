# Keep domain/model enums used for persistence ids and values()
-keepclassmembers enum com.ticktocksky.app.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
