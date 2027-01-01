set -e
J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf obj out; mkdir obj out
javac -encoding utf8 -nowarn -source 8 -target 8 -bootclasspath $J -d obj src/g/Main.java
dalvik-exchange --dex --output=out/classes.dex obj
aapt package -f -0 arsc -M AndroidManifest.xml -S res -A app/assets -I $J -F out/u.apk
(cd out && aapt add u.apk classes.dex >/dev/null)
zipalign -f 4 out/u.apk out/a.apk
[ -f key.jks ] || keytool -genkeypair -keystore key.jks -storepass android -keypass android -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname CN=Jixsaw
mkdir -p /mnt/user-data/outputs
apksigner sign --ks key.jks --ks-pass pass:android --out /mnt/user-data/outputs/Shadowveil.apk out/a.apk
apksigner verify /mnt/user-data/outputs/Shadowveil.apk && ls -lh /mnt/user-data/outputs
