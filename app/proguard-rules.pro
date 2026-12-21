# SleepManager release shrinking rules.
#
# Goal: let R8 optimize the AndroidX / Compose libraries for performance
# while leaving SleepManager's own code exactly as written. The app talks to
# other apps through intents, providers, broadcasts and a hidden-API binder
# lookup, so we keep every app class and member and never rename anything.

-dontobfuscate

-keep class com.med.sleepmanager.** { *; }
-keepclassmembers class com.med.sleepmanager.** { *; }

# Readable stack traces in diagnostics and crash reports.
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
