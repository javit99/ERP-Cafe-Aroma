@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
where java >nul 2>&1 || (echo Instale Java 17 y abra de nuevo este archivo. & pause & exit /b 1)
set "GA8_JAR=cafe-aroma-ga8.jar"
if not exist "%GA8_JAR%" set "GA8_JAR=..\web-spring\target\web-spring-1.0.0.jar"
if not exist "%GA8_JAR%" (
  echo Descargue cafe-aroma-ga8.jar y ubíquelo junto a este archivo o ejecute CONSTRUIR.bat.
  pause
  exit /b 1
)
echo Ingreso: http://127.0.0.1:8080/catalogo/index.html
echo Cuenta inicial: admin@cafearoma.co
echo En el primer inicio, use una clave de al menos ocho caracteres.
powershell -NoProfile -Command "$env:APP_PROFILE='demo'; $env:DB_URL='jdbc:h2:file:./data/cafe-aroma-ga8;MODE=MySQL;DATABASE_TO_LOWER=TRUE'; $env:APP_PASSWORD=[System.Net.NetworkCredential]::new('',(Read-Host 'Clave local de administración' -AsSecureString)).Password; java '-Dfile.encoding=UTF-8' '-Duser.timezone=America/Bogota' -jar $env:GA8_JAR '--server.address=127.0.0.1'; exit $LASTEXITCODE"
pause
