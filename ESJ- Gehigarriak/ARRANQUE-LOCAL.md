# Ejecutar Django, la web del banco y la app Android en Windows

1. Copia y, si viene en un ZIP, extrae la carpeta completa. Puedes ponerla en cualquier ubicación. Dentro deben verse las carpetas `vulnerable-django-master` y `Damn-Vulnerable-Bank-master`.
2. Para abrir PowerShell en esa carpeta, ábrela en el Explorador de archivos, escribe **powershell** en la barra de direcciones y pulsa **Intro**. Repite este paso para cada terminal. Pega cada bloque entero y pulsa **Intro** si queda esperando.
3. La primera instalación y compilación requieren Internet. Deja abiertas las terminales de Django y del banco mientras los uses. Pulsa **Ctrl+C** en la terminal correspondiente para detener cada servidor.

## 1. Web de Django

Si falta Python 3.12 para Windows, instálalo una vez. Cuando termine, vuelve a abrir PowerShell desde la carpeta principal.

~~~powershell
winget install -e --id Python.Python.3.12 --source winget --scope user
~~~

Pega este bloque desde la carpeta principal. Se utiliza Python de Windows para instalar los paquetes precompilados de Django y Pillow en `.venv-win`. La variable `DJANGO_LOCAL_DEVELOPMENT` activa el modo local sin tener que crear un archivo `.env`.

~~~powershell
& {
    Set-Location '.\vulnerable-django-master' -ErrorAction Stop
    $python = "$env:LOCALAPPDATA\Programs\Python\Python312\python.exe"
    if (-not (Test-Path -LiteralPath $python)) {
        $python = & py.exe -3.12 -c "import sys; print(sys.executable)"
        if (-not $python) { throw 'Instala Python 3.12 para Windows.' }
    }
    & $python -m venv .venv-win
    if ($LASTEXITCODE -ne 0) { throw 'Error al preparar .venv-win.' }
    $venv = '.\.venv-win\Scripts\python.exe'
    & $venv -m pip install --only-binary=:all: -r requirements.txt
    if ($LASTEXITCODE -ne 0) { throw 'Error al instalar las dependencias.' }
    $env:DJANGO_LOCAL_DEVELOPMENT = '1'
    & $venv manage.py migrate
    if ($LASTEXITCODE -ne 0) { throw 'Error al aplicar las migraciones.' }
    & $venv manage.py runserver 127.0.0.1:8000 --noreload
}
~~~

Abre [la web de recetas](http://127.0.0.1:8000/). Debe aparecer **[Un]baked**.

## 2. Web del banco y API

Si falta Node.js 24, instálalo una vez. Cuando termine, vuelve a abrir PowerShell desde la carpeta principal. [Paquete de Node.js 24 en WinGet](https://github.com/microsoft/winget-pkgs/issues/482551).

~~~powershell
winget install -e --id OpenJS.NodeJS.24 --source winget
~~~

Con Django en su propia ventana, pega este bloque en un segundo PowerShell. El banco usa SQLite local y la app Android se conecta a esta misma API.

~~~powershell
& {
    Set-Location '.\Damn-Vulnerable-Bank-master\BackendServer' -ErrorAction Stop
    $node = Get-Command node.exe -ErrorAction Stop
    $version = & $node.Source --version
    if ($version -notlike 'v24.*') { throw 'Usa Node.js 24 en esta terminal.' }
    npm.cmd ci
    if ($LASTEXITCODE -ne 0) { throw 'Error al instalar las dependencias.' }
    $env:NODE_ENV = 'development'
    $env:BANK_DB_DIALECT = 'sqlite'
    $env:HOST = '127.0.0.1'
    $env:PORT = '3000'
    npm.cmd start
}
~~~

Espera a ver **Bank API listening on 127.0.0.1:3000**. Abre [la web del banco](http://127.0.0.1:3000/preview/) y crea una cuenta de prueba. Puedes comprobar la API en [el endpoint de salud](http://127.0.0.1:3000/api/health/check).

## 3. App Android

### Preparación del equipo

Si falta Android Studio, ejecuta este comando y abre Android Studio desde el menú Inicio para completar el asistente inicial.

~~~powershell
winget install -e --id Google.AndroidStudio --source winget
~~~

1. En **SDK Manager → SDK Platforms**, instala **Android 15 (API 35)**. En **SDK Tools**, activa **Show Package Details** e instala **Android SDK Platform-Tools**, **Android Emulator**, **Android SDK Build-Tools 35.0.0**, **NDK (Side by side) 27.1.12297006** y **CMake 3.22.1**. Acepta las licencias. [Guía de NDK y CMake](https://developer.android.com/studio/projects/install-ndk).
2. En **Device Manager**, crea un teléfono virtual con una imagen **API 35**. En cada sesión, inicia un solo emulador y espera a que se vea la pantalla de inicio de Android.

### Compilar, instalar y abrir

Deja la API del paso 2 en marcha. Desde un tercer PowerShell abierto en la carpeta principal, pega este bloque. Usa la ubicación habitual de Android Studio y toma el SDK de `ANDROID_HOME` si está definido. Si instalaste Android Studio o el SDK en una ruta distinta, ajusta las variables `JAVA_HOME` o `ANDROID_HOME` a esas rutas.

~~~powershell
& {
    $project = '.\Damn-Vulnerable-Bank-master\DamnVulnerableBank'
    if (-not (Test-Path "$project\gradlew.bat")) { throw 'Abre la carpeta principal.' }
    if (-not $env:JAVA_HOME) {
        $env:JAVA_HOME = "$env:ProgramFiles\Android\Android Studio\jbr"
    }
    if (-not $env:ANDROID_HOME) {
        $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
    }
    $adb = "$env:ANDROID_HOME\platform-tools\adb.exe"
    if (-not (Test-Path $adb)) { throw 'Revisa ANDROID_HOME y Platform-Tools.' }
    $boot = & $adb -e shell getprop sys.boot_completed
    if ($boot -ne '1') { throw 'Inicia un solo emulador y espera a que cargue.' }
    $id = [guid]::NewGuid().ToString('N').Substring(0,8)
    $build = Join-Path $env:TEMP "ESJ-$id"
    $skip = '.gradle', '.idea', '.cxx', 'build'
    robocopy $project $build /E /XD $skip /XF local.properties /NFL /NDL
    if ($LASTEXITCODE -ge 8) { throw 'Error al copiar el proyecto Android.' }
    Set-Location -LiteralPath $build -ErrorAction Stop
    .\gradlew.bat :app:assembleDebug
    if ($LASTEXITCODE -ne 0) { throw 'Error al compilar el APK.' }
    & $adb -e install -r '.\app\build\outputs\apk\debug\app-debug.apk'
    if ($LASTEXITCODE -ne 0) { throw 'Error al instalar el APK.' }
    $app = 'com.app.damnvulnerablebank'
    & $adb -e shell am start -n "$app.debug/$app.SplashScreen"
}
~~~

En la primera pantalla de la app, usa **http://10.0.2.2:3000** y pulsa **Health Check**. Cuando aparezca **API is up**, inicia sesión con la cuenta de prueba creada en la web del banco.

## Administrador de pruebas del banco

Para aprobar beneficiarios, abre otro PowerShell en la carpeta principal. Pega este bloque y escribe una contraseña de al menos 12 caracteres cuando se solicite.

~~~powershell
& {
    Set-Location '.\Damn-Vulnerable-Bank-master\BackendServer' -ErrorAction Stop
    $env:NODE_ENV = 'development'
    $env:BANK_DB_DIALECT = 'sqlite'
    $clave = Read-Host 'Contrasena de admin-pruebas' -AsSecureString
    $env:BANK_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new('', $clave).Password
    try {
        npm.cmd run create-admin -- admin-pruebas
    } finally {
        Remove-Item Env:BANK_ADMIN_PASSWORD -ErrorAction SilentlyContinue
    }
}
~~~

## Pruebas

- Django. Desde su carpeta y con el modo local activo, ejecuta `.\.venv-win\Scripts\python.exe manage.py test`.
- Banco. Desde `BackendServer`, ejecuta `npm.cmd test`.
- Android. Desde la carpeta donde se compiló el APK, ejecuta `.\gradlew.bat :app:testDebugUnitTest`.
