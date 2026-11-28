@echo off
chcp 65001 >nul
rem Собирает программу в папку dist\TeacherAssistant с файлом TeacherAssistant.exe.
rem Java кладётся внутрь этой папки, поэтому на другом компьютере ставить её не нужно.
rem Для сборки нужен JDK 17 или новее с программой jpackage.

cd /d "%~dp0"

rem если в JAVA_HOME нет jpackage, ищем JDK в папке .jdks (туда их скачивает IntelliJ IDEA)
if not exist "%JAVA_HOME%\bin\jpackage.exe" (
    for /d %%d in ("%USERPROFILE%\.jdks\*") do (
        if exist "%%d\bin\jpackage.exe" set "JAVA_HOME=%%d"
    )
)
if not exist "%JAVA_HOME%\bin\jpackage.exe" (
    echo Не найден JDK с программой jpackage.
    echo Скачайте JDK 17 или новее: IntelliJ IDEA - File - Project Structure - SDK - Download JDK.
    goto error
)
echo JDK: %JAVA_HOME%

echo 1. Собираем jar-файл со всеми библиотеками...
call "%~dp0mvnw.cmd" -q package -DskipTests
if errorlevel 1 goto error

rem jpackage забирает все файлы из папки input, поэтому кладём туда только наш jar
if exist target\exe-input rmdir /s /q target\exe-input
mkdir target\exe-input
copy target\teacher-assistant-0.1.0.jar target\exe-input >nul

rem база и настройки лежат рядом с exe - откладываем их, чтобы пересборка их не стёрла
if exist target\exe-keep rmdir /s /q target\exe-keep
mkdir target\exe-keep
if exist dist\TeacherAssistant\assistant.db copy dist\TeacherAssistant\assistant.db target\exe-keep >nul
if exist dist\TeacherAssistant\config.properties copy dist\TeacherAssistant\config.properties target\exe-keep >nul

rem готовую папку jpackage не перезаписывает, старую сборку удаляем
if exist dist\TeacherAssistant rmdir /s /q dist\TeacherAssistant
if exist dist\TeacherAssistant (
    echo Не удалось удалить старую сборку. Закройте TeacherAssistant.exe и запустите сборку ещё раз.
    goto error
)

echo 2. Собираем exe-файл и урезанную Java только с нужными модулями...
"%JAVA_HOME%\bin\jpackage.exe" --type app-image --name TeacherAssistant --app-version 0.1.0 ^
    --vendor "ОГУ" --description "AI-ассистент преподавателя" --icon packaging\icon.ico ^
    --input target\exe-input --main-jar teacher-assistant-0.1.0.jar ^
    --add-modules java.base,java.compiler,java.desktop,java.instrument,java.logging,java.management,java.naming,java.net.http,java.prefs,java.rmi,java.scripting,java.security.jgss,java.sql,java.xml,jdk.charsets,jdk.crypto.ec,jdk.jfr,jdk.localedata,jdk.unsupported ^
    --jlink-options "--strip-debug --no-man-pages --no-header-files --strip-native-commands --include-locales=en,ru" ^
    --java-options -Dfile.encoding=UTF-8 ^
    --dest dist
if errorlevel 1 goto error

rem возвращаем базу и настройки на место
if exist target\exe-keep\assistant.db copy target\exe-keep\assistant.db dist\TeacherAssistant >nul
if exist target\exe-keep\config.properties copy target\exe-keep\config.properties dist\TeacherAssistant >nul

echo Готово: dist\TeacherAssistant\TeacherAssistant.exe
pause
exit /b 0

:error
echo Сборка не удалась.
pause
exit /b 1
