#!/bin/bash
echo "Compiling HomeLibraryApp..."
mkdir -p out
javac -encoding UTF-8 -d out \
    src/library/models/*.java \
    src/library/services/*.java \
    src/library/utils/*.java \
    src/library/dialogs/*.java \
    src/library/panels/*.java \
    src/library/ui/*.java \
    src/library/HomeLibraryApp.java
[ $? -eq 0 ] && echo "Done! Run: ./run.sh" || echo "ERROR: Compilation failed."
