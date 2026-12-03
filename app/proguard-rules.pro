# Studenfy - Smart Student Planner Proguard / R8 Rules

# Room Database
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class **_Impl { *; }

# Keep Entities, DAOs, and Models
-keep class com.dileepkumar.smartstudentplanner.data.entities.** { *; }
-keep interface com.dileepkumar.smartstudentplanner.data.dao.** { *; }
-keep class com.dileepkumar.smartstudentplanner.data.models.** { *; }

# Gson
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**
-keep class com.google.gson.** { *; }
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}

# AndroidX Navigation
-keepclassmembers class * extends androidx.navigation.Navigator {
    public <init>(...);
}

# ViewBinding
-keepclassmembers class * implements androidx.viewbinding.ViewBinding {
    public static * inflate(...);
    public static * bind(...);
}

# Line numbers in stack traces
-keepattributes SourceFile,LineNumberTable
