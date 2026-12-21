# Reglas R8 / ProGuard específicas para Himnario EBP 1.1.0
# Mantiene ofuscación alta (>25% exigido por Play Console) sin romper Firestore, Moshi KSP, Room ni Credential Manager.

-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,*Annotation*
-renamesourcefileattribute SourceFile

# Clases anotadas con @Keep (DTOs de Firebase Firestore)
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Modelos remotos de Firestore (conservar constructores y propiedades para CustomClassMapper)
-keep class com.example.data.remote.model.** { *; }

# Modelos Moshi con @JsonClass(generateAdapter = true) y sus adaptadores generados por KSP
-keep @com.squareup.moshi.JsonClass class * {
    public <init>(...);
}
-keep class **JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
    public <init>(com.squareup.moshi.Moshi, java.lang.reflect.Type[]);
}
-dontwarn kotlin.reflect.**

# Room Database generado por KSP
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Jetpack Credential Manager & Google Identity
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Eliminar logs de depuración/informativos en compilaciones release para mayor fluidez y menor tamaño
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
