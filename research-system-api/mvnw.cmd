@REM Apache Maven Wrapper startup batch script
@echo off

setlocal enabledelayedexpansion

if not "%JAVA_HOME%" == "" (
    if exist "%JAVA_HOME%\bin\java.exe" (
        set MAVEN_JAVA_EXE="%JAVA_HOME%\bin\java.exe"
    ) else (
        echo Error: JAVA_HOME is set to invalid directory: %JAVA_HOME%
        exit /b 1
    )
) else (
    echo Error: JAVA_HOME is not set
    exit /b 1
)

set MAVEN_PROJECTBASEDIR=%~dp0
set MVNW_REPOURL=https://repo.maven.apache.org/maven2
set WRAPPER_JAR=%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.jar
set WRAPPER_URL=%MVNW_REPOURL%/org/apache/maven/wrapper/maven-wrapper/3.2.0/maven-wrapper-3.2.0.jar
set M2_HOME=%USERPROFILE%\.m2

if not exist "%M2_HOME%\wrapper\dists" mkdir "%M2_HOME%\wrapper\dists"

REM Download wrapper JAR if needed
if not exist "%WRAPPER_JAR%" (
    echo Downloading Maven Wrapper JAR...
    if not exist "%M2_HOME%\repository\org\apache\maven\wrapper\maven-wrapper\3.2.0" mkdir "%M2_HOME%\repository\org\apache\maven\wrapper\maven-wrapper\3.2.0"
    
    powershell -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; $ProgressPreference = 'SilentlyContinue'; (New-Object System.Net.WebClient).DownloadFile('%WRAPPER_URL%', '%M2_HOME%\repository\org\apache\maven\wrapper\maven-wrapper\3.2.0\maven-wrapper-3.2.0.jar')"
    
    if not exist "%M2_HOME%\repository\org\apache\maven\wrapper\maven-wrapper\3.2.0\maven-wrapper-3.2.0.jar" (
        echo Failed to download Maven Wrapper
        exit /b 1
    )
    
    if not exist "%MAVEN_PROJECTBASEDIR%.mvn\wrapper" mkdir "%MAVEN_PROJECTBASEDIR%.mvn\wrapper"
    copy "%M2_HOME%\repository\org\apache\maven\wrapper\maven-wrapper\3.2.0\maven-wrapper-3.2.0.jar" "%WRAPPER_JAR%" >nul 2>&1
)

set MAVEN_OPTS=-Dmaven.multiModuleProjectDirectory=%MAVEN_PROJECTBASEDIR%

%MAVEN_JAVA_EXE% %MAVEN_OPTS% -classpath %WRAPPER_JAR% org.apache.maven.wrapper.MavenWrapperMain %*

endlocal & exit /b %ERRORLEVEL%
