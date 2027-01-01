# Keep Room entities, DAOs, and generated database classes
-keep class com.krooty.app.data.db.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Keep Android entry points & BroadcastReceivers / Workers
-keep class com.krooty.app.KrootyApp { *; }
-keep class com.krooty.app.MainActivity { *; }
-keep class com.krooty.app.sms.SmsReceiver { *; }
-keep class com.krooty.app.reminder.ReminderAlarmReceiver { *; }
-keep class com.krooty.app.reminder.NotificationActionReceiver { *; }
-keep class com.krooty.app.reminder.BootReceiver { *; }
-keep class com.krooty.app.reminder.DailyReminderWorker { *; }

# Keep Kotlin metadata / coroutines cleanly
-dontwarn kotlin.**
-dontwarn kotlinx.**
-dontwarn androidx.room.**
