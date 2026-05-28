# Compile and run

## Compile

From the project root folder:

```bash
mkdir out
javac -d out src/Main.java src/controller/*.java src/model/*.java src/physics/*.java src/sync/*.java src/view/*.java
```

## Run

```bash
java -cp out Main
```

## Run with a custom number of balls

```bash
java -cp out Main 700
```

## Clean compiled files

Linux/macOS:

```bash
rm -rf out
```

Windows PowerShell:

```powershell
Remove-Item -Recurse -Force out
```
