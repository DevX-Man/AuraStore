# AuraStore ProGuard rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.devxman.aurastore.data.model.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
