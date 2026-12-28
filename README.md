# File Combine Studio

A portable desktop utility built with **Java 21 LTS**, **Apache Maven 3.9+**, and **Swing + FlatLaf** for scanning folders and files, selecting files with a tri-state checkbox tree, inspecting an IDE-style combined output preview, copying to the clipboard, and saving the result as a single text or Markdown file. Distribution packages are assembled into a **Fat/Uber JAR (`app.jar`)**, a **custom minimal JRE (`jre/`) via `jlink`**, and a portable **`.zip`** archive with Windows and Linux/macOS launchers.

---

## Key Features

* **Modern Card-Based UI (FlatLaf):** Supports **Dark Mode** (`FlatDarkLaf`) and **Light Mode** (`FlatLightLaf`) with HiDPI scaling, grouped toolbars, a blue-accented **Generate** primary action, and a **Copy** button with brief feedback.
* **Tri-State Checkbox File Explorer:** Supports `CHECKED`, `UNCHECKED`, and `INDETERMINATE` states with automatic downward/upward propagation, custom vector icons by file/folder extension, a search/filter bar, per-folder or full expand/collapse actions, and a right-click context menu.
* **`.gitignore` Support (`GitIgnoreMatcher`):** Reads `.gitignore` rules from the project root (comments `#`, `*`, `**`, `?` globs, `!` negations, and `/` directory patterns), ignores `.git` by default when enabled, and provides a **Respect .gitignore** toggle that re-scans loaded folders.
* **IDE-Style Combined Preview (`CombinedPreviewPane`):** Uses `JTextPane` + `StyledDocument` with a line-number gutter, `#path` header styling, `---` separators, `[SKIPPED: ...]` / `[ERROR: ...]` markers, lightweight syntax highlighting, a **Wrap** toggle, and a **Jump:** dropdown to navigate between files.
* **Edge-Case Handling & Live Stats:** Reads text files as UTF-8, detects binary files by sniffing for null bytes (`0x00`), normalizes path separators to `/`, and displays selected file counts plus `.gitignore`-ignored item counts in the status bar.

---

## Tech Stack & Prerequisites

* **Java:** Java 21 LTS (Eclipse Temurin, with `javac.exe` and `jlink.exe`).
* **Build Tool:** Apache Maven 3.9+.
* **UI Framework:** Java Swing + FlatLaf (`3.5.4`). Does not use JavaFX, `SwingNode`, or `JFXPanel`.
* **Packaging Plugins:** `maven-enforcer-plugin`, `maven-clean-plugin`, `maven-shade-plugin`, `exec-maven-plugin` (`jlink`), and `maven-assembly-plugin`.

---

## Project Structure

```text
file_combine/
├── pom.xml                       # Enforcer, clean jre, Shade Fat JAR, jlink, Assembly ZIP
├── build.bat                     # Isolated JDK 21 + Maven 3.9+ build script
├── run-dev.bat                   # Quick run from target/ (uses java.exe for visible logs)
├── README.md                     # Project documentation
├── scripts/
│   ├── run.bat                   # Portable Windows launcher (CRLF, uses javaw.exe)
│   ├── run.sh                    # Portable Linux/macOS launcher (LF, executable)
│   └── settings-public.xml       # (Optional) isolated Maven settings
├── src/
│   ├── assembly/
│   │   └── dist.xml              # Portable ZIP assembly descriptor
│   └── main/
│       └── java/
│           └── com/
│               └── filecombine/
│                   ├── App.java
│                   ├── model/
│                   │   ├── CheckState.java
│                   │   ├── FileNodeData.java
│                   │   └── CheckBoxTreeNode.java
│                   ├── service/
│                   │   ├── CombineResult.java
│                   │   ├── FileCombinerService.java
│                   │   ├── FileScannerService.java
│                   │   └── GitIgnoreMatcher.java
│                   └── ui/
│                       ├── CheckBoxTreeCellRenderer.java
│                       ├── CombinedPreviewPane.java
│                       └── MainFrame.java
└── target/                       # [Generated]
    ├── app.jar                   # Fat/Uber JAR
    ├── jre/                      # Custom minimal JRE from jlink
    └── file-combine-1.0.0-portable.zip
```

---

## Build & IDE Configuration

* **Root Package:** Open the `file_combine/` directory (containing `pom.xml`) in your IDE and mark `src/main/java` as the *Sources Root* to avoid package-mismatch errors such as `main.java.com.filecombine.model`.
* **JDK & Maven Isolation (`build.bat`):** Clears `JAVA_TOOL_OPTIONS` and `_JAVA_OPTIONS`, verifies `javac.exe`, `jlink.exe`, and `mvn.cmd`, removes stale `target\jre` before `jlink`, and runs `mvn -Dtarget.jdk.home="%JAVA_HOME%" clean package`.
* **`pom.xml` Notes:** Uses `<target.jdk.home>${env.JAVA_HOME}</target.jdk.home>`, `maven-clean-plugin` during `prepare-package`, `maven-shade-plugin` for `target/app.jar`, `exec-maven-plugin` for `jlink`, and `maven-assembly-plugin` for the portable ZIP.

---

## Building & Running

### 1. Build on Windows
```bat
build.bat
```
Generated outputs in `target\`:
* `target\app.jar`
* `target\jre\`
* `target\file-combine-1.0.0-portable.zip`

### 2. Development Mode (Windows)
```bat
run-dev.bat
```
Uses `java.exe` so console output and stack traces remain visible during development.

### 3. Build on Linux / macOS
```sh
export JAVA_HOME=/path/to/jdk-21
mvn clean package -DskipTests
```

### 4. Run the Portable `.zip` Package
Extract the `.zip` archive to any target directory (no pre-installed JDK required):
* **Windows:** Run `run.bat` (uses `jre\bin\javaw.exe` with fallback to `javaw.exe` on `PATH`).
* **Linux / macOS:**
  ```sh
  chmod +x run.sh jre/bin/java
  ./run.sh
  ```

---

## UI Usage Guide

1. **Add Sources:** Click **Add Folder** or **Add File** on the top toolbar to load one or more targets asynchronously.
2. **Filter & `.gitignore`:** Use the search box in *File Explorer* for quick filtering, and toggle **Respect .gitignore** to re-filter loaded folders.
3. **Select Files:** Check or uncheck folders and files in the tree; use **Expand / Collapse** in the tree panel or **Expand All / Collapse All** on the toolbar.
4. **Generate & Navigate:** Click **Generate** to combine selected files, then use **Jump:**, **Wrap**, or **Copy** in the *Preview Output Gabungan* panel.
5. **Save:** Click **Save** to write the combined output as `.txt` or `.md` in UTF-8.
6. **Reset:** Click **Reset** to clear loaded roots, the tree, and the preview.

---

## Combined Output Format

Checked files are concatenated in order using the exact format below (no trailing `---` after the final file):

```text
#<relative_or_full_path_and_filename>
<file contents>
---
#<relative_or_full_path_and_filename>
<file contents>
```

---

## Notes & Limitations

* **Repository Helpers:** If you use a `MainFrame` variant referencing `searchField`, `resolveMonoFont`, and `copyPreviewToClipboard(btnCopy)`, ensure those helpers exist in `MainFrame.java` and include `CombineResult.java` (record `content`, `processedCount`, `binaryOrSkippedCount`) under `com.filecombine.service`.
* **`.gitignore` Scope:** `GitIgnoreMatcher` reads `.gitignore` at the scanned folder root and supports common patterns (`#`, `!`, `/`, `*`, `**`, `?`); nested subdirectory `.gitignore` files are not evaluated separately.
* **Syntax Highlighting:** Highlighting in `CombinedPreviewPane` uses lightweight regex rules for common syntax rather than a full language parser.
* **Cross-OS JREs:** `jlink` builds a runtime for the host OS/architecture where the build runs, so distribute the ZIP per target OS.

*(Note: `file-combine-<ver>-<os>.zip` in the initial specification corresponds to the portable ZIP artifact produced by the current `pom.xml` configuration.)*