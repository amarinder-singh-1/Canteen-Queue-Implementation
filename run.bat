@echo off
javac *.java
if errorlevel 1 pause & exit /b
java CanteenGUI
