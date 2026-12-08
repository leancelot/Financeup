# Regras ProGuard / R8 de producao para o financeup

# Remove chamadas de log em builds de release para evitar vazamento de informacoes
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int i(...);
    public static int w(...);
    public static int d(...);
    public static int e(...);
}

# Oculta nomes de arquivos originais caso rastreamento seja inspecionado
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod

# Preserva modelos Moshi e serializacao Kotlin
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keepclassmembers class kotlinx.serialization.** { *; }
