#!/bin/bash
# Builds all packages for Windows and Linux (x64) on a Linux computer:
#   packaging/build-packages.sh
# Result: target/release
#
# Needed: Maven 3.9, curl, unzip, python3, x86_64-w64-mingw32-gcc and windres (mingw-w64), makensis (nsis),
#         rsvg-convert (librsvg2-bin), convert (imagemagick), mksquashfs (squashfs-tools), dpkg-deb
# The JDK for both systems and the AppImage runtime are downloaded into target/downloads and checked against the sums below.
set -euo pipefail
cd "$(dirname "$0")/.."
root=$PWD
version=$(sed -n 's:^  <version>\(.*\)</version>:\1:p' pom.xml)
downloads=${DOWNLOADS:-$root/target/downloads}
work=$root/target/packages
release=$root/target/release
prefix=Simple-PDF-Merger-Desktop-v$version

jdk=25.0.5.1_2
base=https://github.com/adoptium/temurin25-binaries/releases/download/jdk-25.0.5.1%2B2
appimage=https://github.com/AppImage/type2-runtime/releases/download/continuous/runtime-x86_64
modules=java.base,java.desktop,java.logging,jdk.unsupported,jdk.localedata
locales=en,de,zh,hi,es,fr,ar,bn,pt,ru,ur

fetch() { # url sha256
  local file=$downloads/$(basename "$1")
  [ -f "$file" ] || curl -fL --retry 3 -o "$file" "$1"
  echo "$2  $file" | sha256sum -c --quiet
}
mkdir -p "$downloads"
fetch $base/OpenJDK25U-jdk_x64_linux_hotspot_$jdk.tar.gz 760f91b22c3efc9bd1b64ff950598231be82928cc807e30691a0e7a2995a62c0
fetch $base/OpenJDK25U-jmods_x64_windows_hotspot_$jdk.zip 27262773630249d4173336a35dd8c10636f18a167a648b1dede6380c07d0f39e
fetch $appimage 617aa77314d57c8b8e4fae9c3f0b35af7b30d5529cb69e98f64f92510ed98a46

mkdir -p "$work" "$release"
rm -rf "${work:?}"/* "${release:?}"/*
mkdir "$work/jdk" "$work/jmods"
tar xzf "$downloads/OpenJDK25U-jdk_x64_linux_hotspot_$jdk.tar.gz" -C "$work/jdk" --strip-components=1
unzip -q "$downloads/OpenJDK25U-jmods_x64_windows_hotspot_$jdk.zip" -d "$work/jmods"
export JAVA_HOME=$work/jdk

echo "== Program"
mvn -q -B package
app() { # target folder
  mkdir -p "$1/app/lib"
  cp target/simple-pdf-merger.jar "$1/app/"
  cp target/lib/*.jar "$1/app/lib/"
}
link() { # options
  "$JAVA_HOME/bin/jlink" --include-locales=$locales --strip-java-debug-attributes --no-header-files --no-man-pages --compress zip-0 "$@"
}

echo "== Windows"
win="$work/windows/Simple PDF Merger"
mkdir -p "$win" "$work/launcher"
link --module-path "$(dirname "$(find "$work/jmods" -name java.base.jmod)")" --add-modules $modules,jdk.accessibility --output "$win/runtime"
rm -f "$win"/runtime/bin/*.exe
app "$win"
cp -r licenses "$win/licenses"
cp LICENSE "$win/LICENSE.txt"; cp NOTICE "$win/NOTICE.txt"
for size in 16 20 24 32 40 48 64 128 256; do rsvg-convert -w $size -h $size packaging/icon.svg -o "$work/launcher/$size.png"; done
(
  cd "$work/launcher"
  convert 16.png 20.png 24.png 32.png 40.png 48.png 64.png 128.png 256.png app.ico
  rsvg-convert -w 328 -h 628 "$root/packaging/windows/wizard.svg" -o wizard.png
  convert wizard.png -background white -flatten -type TrueColor BMP3:wizard.bmp
  cp "$root"/packaging/windows/launcher.{c,manifest} .
  numbers=$(echo "$version.0.0.0" | cut -d. -f1-4 | tr . ,)
  sed "s/@VERSION@/$version/; s/@COMMA_VERSION@/$numbers/" "$root/packaging/windows/launcher.rc.in" > launcher.rc
  x86_64-w64-mingw32-windres launcher.rc -O coff -o resources.o
  "$JAVA_HOME/bin/jmod" extract --dir jmod "$(find "$work/jmods" -name java.base.jmod)"
  x86_64-w64-mingw32-gcc -municode -mwindows -O2 -Wall -Wextra -Ijmod/include -Ijmod/include/win32 -static -Wl,--stack,4194304 -s launcher.c resources.o -lshell32 -o "$win/Simple PDF Merger.exe"
)
makensis -V2 -DVERSION="$version" -DFILES="$win" -DICON="$work/launcher/app.ico" -DWIZARD="$work/launcher/wizard.bmp" -DOUTPUT="$release/$prefix-Windows-Setup.exe" -INPUTCHARSET UTF8 packaging/windows/installer.nsi
# The folder "data" makes the portable edition keep its settings next to the program.
mkdir "$win/data"
echo "Settings and logs of the portable edition are stored in this folder. Without it they go to %APPDATA%\\Simple-PDF-Merger." > "$win/data/README.txt"
python3 packaging/zip.py "$win" "$release/$prefix-Windows-portable.zip"

echo "== Linux"
lib=$work/linux/lib
mkdir -p "$lib"
link --strip-native-debug-symbols=exclude-debuginfo-files --add-modules $modules --output "$lib/runtime"
find "$lib/runtime/bin" -type f ! -name java -delete
app "$lib"
install -m 755 packaging/linux/simple-pdf-merger "$lib/simple-pdf-merger"

dir=$work/linux/AppDir
mkdir -p "$dir/usr/lib" "$dir/usr/share/icons/hicolor/256x256/apps" "$dir/usr/share/doc/simple-pdf-merger"
cp -r "$lib" "$dir/usr/lib/simple-pdf-merger"
cp LICENSE NOTICE licenses/* "$dir/usr/share/doc/simple-pdf-merger/"
install -m 755 packaging/linux/AppRun "$dir/AppRun"
cp packaging/linux/simple-pdf-merger.desktop "$dir/"
rsvg-convert -w 256 -h 256 packaging/icon.svg -o "$dir/simple-pdf-merger.png"
cp "$dir/simple-pdf-merger.png" "$dir/usr/share/icons/hicolor/256x256/apps/"
ln -s simple-pdf-merger.png "$dir/.DirIcon"
mksquashfs "$dir" "$work/linux/app.squashfs" -root-owned -noappend -comp zstd -Xcompression-level 19 -quiet -no-progress
cat "$downloads/runtime-x86_64" "$work/linux/app.squashfs" > "$release/$prefix-Linux-x86_64.AppImage"
chmod 755 "$release/$prefix-Linux-x86_64.AppImage"

deb=$work/linux/deb
mkdir -p "$deb/DEBIAN" "$deb/usr/bin" "$deb/usr/lib" "$deb/usr/share/applications" "$deb/usr/share/doc/simple-pdf-merger" "$deb/usr/share/icons/hicolor/scalable/apps"
cp -r "$lib" "$deb/usr/lib/simple-pdf-merger"
ln -s ../lib/simple-pdf-merger/simple-pdf-merger "$deb/usr/bin/simple-pdf-merger"
cp packaging/linux/simple-pdf-merger.desktop "$deb/usr/share/applications/"
cp packaging/icon.svg "$deb/usr/share/icons/hicolor/scalable/apps/simple-pdf-merger.svg"
for size in 16 24 32 48 64 128 256; do
  mkdir -p "$deb/usr/share/icons/hicolor/${size}x$size/apps"
  rsvg-convert -w $size -h $size packaging/icon.svg -o "$deb/usr/share/icons/hicolor/${size}x$size/apps/simple-pdf-merger.png"
done
{ cat NOTICE; echo; cat licenses/THIRD-PARTY-NOTICES.txt; } > "$deb/usr/share/doc/simple-pdf-merger/copyright"
sed "s/@VERSION@/$version/; s/@SIZE@/$(du -sk "$deb/usr" | cut -f1)/" packaging/linux/control.in > "$deb/DEBIAN/control"
chmod -R u=rwX,go=rX "$deb"
dpkg-deb --root-owner-group -Zxz --build "$deb" "$release/$prefix-Linux-amd64.deb" > /dev/null

(cd "$release" && sha256sum -- * > SHA256SUMS.txt)
ls -l "$release"
