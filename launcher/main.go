package main

import (
	"os"
	"os/exec"
	"path/filepath"
	"runtime"
)

func siblings(executable, platform string) (string, string) {
	dir := filepath.Dir(executable)
	java := "runtime/Contents/Home/bin/java"
	if platform == "windows" {
		java = "runtime/bin/javaw.exe"
	}
	return filepath.Join(dir, java), filepath.Join(dir, "CueParcel.jar")
}

func launch(java, jar string) *exec.Cmd {
	return exec.Command(java, "-Dapple.awt.application.name=CueParcel", "-jar", jar)
}

func main() {
	exe, err := os.Executable()
	if err != nil {
		os.Exit(1)
	}
	if err = launch(siblings(exe, runtime.GOOS)).Run(); err != nil {
		os.Exit(1)
	}
}
