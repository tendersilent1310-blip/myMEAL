package com.mymeal.app;

import android.app.*;
import android.content.*;
import java.time.*;

public class MealReminder extends BroadcastReceiver {
    private static final String ACTION = "com.mymeal.app.MEAL_REMINDER";
    private static final String CHANNEL = "daily_meals";
    private static final int[] DEFAULT_TIMES = {480, 750, 930, 1110};

    static SharedPreferences settings(Context context) {
        return context.getSharedPreferences("reminders", Context.MODE_PRIVATE);
    }

    static int minutes(Context context, int meal) {
        return settings(context).getInt("time" + meal, DEFAULT_TIMES[meal]);
    }

    static void enable(Context context, boolean enabled) {
        settings(context).edit().putBoolean("enabled", enabled).apply();
        NotificationManager notifications = context.getSystemService(NotificationManager.class);
        if (enabled) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "식단 알림", NotificationManager.IMPORTANCE_DEFAULT);
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            notifications.createNotificationChannel(channel);
        }
        for (int meal = 0; meal < MealPlan.meals.length; meal++) {
            schedule(context, meal);
            if (!enabled) notifications.cancel(meal);
        }
    }

    static void schedule(Context context, int meal) {
        ZonedDateTime now = ZonedDateTime.now();
        LocalTime time = LocalTime.ofSecondOfDay(minutes(context, meal) * 60L);
        ZonedDateTime next = now.toLocalDate().atTime(time).atZone(now.getZone());
        if (!next.isAfter(now)) next = now.toLocalDate().plusDays(1).atTime(time).atZone(now.getZone());
        Intent intent = new Intent(context, MealReminder.class).setAction(ACTION)
                .putExtra("meal", meal).putExtra("date", next.toLocalDate().toEpochDay());
        PendingIntent operation = PendingIntent.getBroadcast(context, meal, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        if (settings(context).getBoolean("enabled", false)) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), operation);
        } else {
            alarms.cancel(operation);
        }
    }

    @Override public void onReceive(Context context, Intent intent) {
        if (!settings(context).getBoolean("enabled", false)) return;
        if (!ACTION.equals(intent.getAction())) {
            for (int meal = 0; meal < MealPlan.meals.length; meal++) schedule(context, meal);
            return;
        }
        int meal = intent.getIntExtra("meal", -1);
        if (meal < 0 || meal >= MealPlan.meals.length) return;
        schedule(context, meal);
        LocalDate today = LocalDate.now();
        if (today.toEpochDay() != intent.getLongExtra("date", -1)) return;
        String[] plan = MealPlan.activePlan(context.getSharedPreferences("meals", 0), today, meal);
        if (plan.length == 0) return;
        StringBuilder menu = new StringBuilder();
        for (String food : plan) {
            String[] fields = food.split("\\|");
            if (fields.length < 2) continue;
            if (menu.length() > 0) menu.append(" · ");
            menu.append(fields[0]).append(" ").append(fields[1]).append("g");
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (menu.length() == 0 || !manager.areNotificationsEnabled()) return;
        PendingIntent open = PendingIntent.getActivity(context, 0, new Intent(context, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification notification = new Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_meal).setContentTitle("오늘의 " + MealPlan.meals[meal])
                .setContentText(menu).setStyle(new Notification.BigTextStyle().bigText(menu))
                .setVisibility(Notification.VISIBILITY_PUBLIC).setContentIntent(open).setAutoCancel(true).build();
        manager.notify(meal, notification);
    }
}
