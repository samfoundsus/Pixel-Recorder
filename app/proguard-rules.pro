# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Preserve generic signatures, inner classes, and runtime annotations
# required by Kotlin metadata, gRPC/proto reflection, and ML Kit APIs.
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisible*Annotation*

# ML Kit GenAI Speech Recognition (1.0.0-alpha1) & GenAI Common (1.0.0-beta3)
# Note: genai-common ships without a consumer proguard.txt, and
# genai-speech-recognition uses gRPC + protobuf reflection internally.
-keep class com.google.mlkit.genai.common.** { *; }
-keep class com.google.android.gms.internal.mlkit_genai_common.** { *; }
-keep class com.google.mlkit.genai.speechrecognition.** { *; }
-keep class com.google.android.gms.internal.mlkit_genai_speech.** { *; }
-keepnames class com.google.android.gms.internal.mlkit_genai_speech.**
-keepclassmembers class * extends com.google.android.gms.internal.mlkit_genai_speech.zzagg {
    <fields>;
}

# Keep ML Kit common JNI/reflection-annotated members.
-keep class com.google.android.apps.common.proguard.UsedBy*
-keep @com.google.android.apps.common.proguard.UsedBy* class * {
    <init>();
}
-keepclassmembers class * {
    @com.google.android.apps.common.proguard.UsedBy* *;
}
