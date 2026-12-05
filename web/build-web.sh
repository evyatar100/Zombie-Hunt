#!/usr/bin/env bash
# Build the desktop classes, pack them into a jar, and assemble web/ for CheerpJ.
set -euo pipefail
cd "$(dirname "$0")/.."

./build.sh

stage="$(mktemp -d)"
trap 'rm -rf "$stage"' EXIT
cp -a build/classes/. "$stage/"
mkdir -p "$stage/assets"
cp -a files/sounds files/fonts files/images "$stage/assets/"
jar --create --file web/zombie-hunt.jar --main-class Demo3D -C "$stage" .

rm -rf web/files
mkdir -p web/files
cp -a files/sounds files/fonts files/images web/files/

if [[ -f files/scores.dat ]]; then
  cp files/scores.dat web/files/scores.dat
else
  score_dir="$(mktemp -d)"
  cat > "$score_dir/WriteScore.java" << 'EOF'
import java.io.FileOutputStream;
import java.io.ObjectOutputStream;

public class WriteScore {
    public static void main(String[] args) throws Exception {
        try (ObjectOutputStream output = new ObjectOutputStream(new FileOutputStream(args[0]))) {
            output.writeObject(Integer.valueOf(0));
        }
    }
}
EOF
  javac -d "$score_dir" "$score_dir/WriteScore.java"
  java -cp "$score_dir" WriteScore web/files/scores.dat
  rm -rf "$score_dir"
fi

echo "Assembled web/ (zombie-hunt.jar and files/)"
