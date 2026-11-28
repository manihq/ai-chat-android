# kotlinx.serialization: keep generated serializers for our DTOs.
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.maniramesh.aichat.data.remote.**$$serializer { *; }
-keepclassmembers class com.maniramesh.aichat.data.remote.** {
    *** Companion;
}
-keepclasseswithmembers class com.maniramesh.aichat.data.remote.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit keeps generic signatures of service methods.
-keepattributes Signature, Exceptions
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
