@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0.."
where node >nul 2>&1 || (echo Node.js no está disponible. & exit /b 1)
where mvn >nul 2>&1 || (echo Maven no está disponible. & exit /b 1)
pushd ga7\aa4-frontend
call npm ci --no-audit --no-fund
if errorlevel 1 (popd & exit /b 1)
call npm run build -- --outDir ../../web-spring/src/main/resources/static/catalogo --emptyOutDir
if errorlevel 1 (popd & exit /b 1)
popd
call mvn -B clean package
exit /b %errorlevel%
