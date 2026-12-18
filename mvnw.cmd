@echo off
setlocal
pushd "%~dp0"
set "MAVEN_PROJECTBASEDIR=%CD%"
java -Dmaven.multiModuleProjectDirectory="%MAVEN_PROJECTBASEDIR%" -cp "%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.jar" org.apache.maven.wrapper.MavenWrapperMain %*
set "MVNW_EXIT=%ERRORLEVEL%"
popd
endlocal & exit /b %MVNW_EXIT%
