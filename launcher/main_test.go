package main

import (
	"path/filepath"
	"testing"
)

func TestSiblingRuntime(t *testing.T) {
	base := filepath.Join("Example folder", "MacOS")
	for os, java := range map[string]string{
		"darwin":  "runtime/Contents/Home/bin/java",
		"windows": "runtime/bin/javaw.exe",
	} {
		bin, jar := siblings(filepath.Join(base, "CueParcel"), os)
		if bin != filepath.Join(base, java) || jar != filepath.Join(base, "CueParcel.jar") {
			t.Fatalf("%s: failed sibling resolution, %q %q", os, bin, jar)
		}
	}
}

func TestLaunchCommand(t *testing.T) {
	command := launch("path to java", "path to jar")
	if command == nil || command.Path != "path to java" || len(command.Args) < 3 || command.Args[len(command.Args)-2] != "-jar" || command.Args[len(command.Args)-1] != "path to jar" {
		t.Fatal("missing Java -jar invocation")
	}
}
