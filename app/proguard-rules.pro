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

# SMB paylaşım listesi (dcerpc), RAR (junrar), 7Z (commons-compress): isteğe bağlı, Android'de olmayan sınıflar
-keep class com.rapid7.client.dcerpc.** { *; }
-dontwarn org.objectweb.asm.**
-dontwarn com.github.luben.zstd.**
-dontwarn org.brotli.dec.**
-dontwarn java.lang.management.**
-dontwarn javax.annotation.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn com.google.j2objc.annotations.**
-dontwarn org.checkerframework.**
-dontwarn java.lang.ClassValue
-dontwarn javax.lang.model.**
-dontwarn sun.misc.**
-dontwarn org.osgi.**
-dontwarn java.rmi.**
