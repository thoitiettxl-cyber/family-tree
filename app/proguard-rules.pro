# WorkManager instantiates workers reflectively from the class name stored in the
# work request, so keep ReminderWorker's class name and its WorkerParameters constructor.
-keep class com.familytree.app.notify.ReminderWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# These enum names are persisted as strings in Room and in exported/imported JSON.
# Keep the enum classes and their constant names stable across releases.
-keep enum com.familytree.app.domain.Sex { *; }
-keep enum com.familytree.app.domain.LinkKind { *; }
-keep enum com.familytree.app.domain.UnionKind { *; }
