# Raf R8 kuralları
-keepattributes SourceFile,LineNumberTable,Signature,*Annotation*
-renamesourcefileattribute SourceFile

# SMB (smbj): olay yolu ve paket ayrıştırma yansıma kullanır
-keep class com.hierynomus.** { *; }
-keep class net.engio.mbassy.** { *; }
-dontwarn javax.el.**
-dontwarn org.ietf.jgss.**
-dontwarn org.slf4j.**
-dontwarn javax.naming.**
-dontwarn org.bouncycastle.**
