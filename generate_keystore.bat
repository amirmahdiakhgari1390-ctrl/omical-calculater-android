@echo off
title OmniCalc Ultra - Generate Android Release Keystore
echo Generating release-keystore.jks for Google Play / Cafe Bazaar / Myket...
keytool -genkey -v -keystore release-keystore.jks -alias omnicalc_key -keyalg RSA -keysize 2048 -validity 10000
echo.
echo Keystore created: release-keystore.jks
echo Keep this file and its passwords safe!
pause
