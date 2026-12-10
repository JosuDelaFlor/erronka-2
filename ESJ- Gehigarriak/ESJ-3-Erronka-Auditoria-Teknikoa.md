# Ekoizpen seguruan jartzea · 3. erronka

**Vulnerable Django eta Damn Vulnerable Bank aplikazioen auditoria eta tokiko abiaraztea**

2026ko abenduaren 10a · [PDF txostena](ESJ-3-Erronka-Auditoria-Teknikoa.pdf)

<img src="vulnerable-django-master/assets/img/home-bg.jpg" alt="[Un]baked webguneko azaleko argazkia" width="640">

*1. irudia. [Un]baked webguneak erabiltzen duen azaleko argazkia.*

## Aurkibidea

- [Irismena](#irismena)
- [Abiarazteko gida](#abiarazteko-gida)
- [Erabilera-proba](#erabilera-proba)
- [Aurkikuntzak eta zuzenketak](#aurkikuntzak-eta-zuzenketak)
- [Proben emaitzak](#proben-emaitzak)
- [Konponketa-plana eta geratzen den lana](#konponketa-plana-eta-geratzen-den-lana)
- [Erreferentziak](#erreferentziak)

## Irismena

Auditorian **22 aurkikuntza** dokumentatu ziren. Django webgunean lehentasun handieneko arazoa bilaketa-cookiearen deserializazioa zen. Bankuan, transferentziaren SQL adierazpenak eta saldoen hiru idazketen koherentzia aztertu ziren. Androiden, besteak beste, saio-tokenen biltegiratzea eta sare-konfigurazioa berrikusi ziren.

| Interfazea | Tokiko helbidea | Zerbitzaria eta datuak |
| --- | --- | --- |
| [Un]baked errezeten webgunea | [127.0.0.1:8000](http://127.0.0.1:8000/) | Python eta Django, SQLite datu-base propioarekin |
| Bankuaren webgunea | [127.0.0.1:3000/preview/](http://127.0.0.1:3000/preview/) | Node.js eta Express, bankuko SQLite datu-basearekin |
| Bankuaren Android aplikazioa | `http://10.0.2.2:3000` aplikazioaren barruan | Webgunearen Express API eta datu-base berak |

Bankuko webguneak eta aplikazioak probako kontuak, saldoak eta mugimenduak partekatzen dituzte. Android emuladoreak `10.0.2.2` erabiltzen du PCko zerbitzarira heltzeko. Errezeten webguneak bere erabiltzaileak ditu.

Larritasun **kritikoa** zerbitzariaren edo datu-basearen kontrola arriskuan jartzen duten arazoei dagokie. Larritasun **handia** kontu, kredentzial edo eragiketa garrantzitsu bati eragiten dioten arazoei dagokie. **Ertaina** eta **txikia** azalera edo eragin mugatuagoko arazoetarako erabiltzen dira.

Hasierako Django probak memoriako SQLite datu-base batean egin ziren, fikziozko erregistroekin. Bankuko APIa eta Android bezeroa hasierako auditorian kode bidez aztertu ziren. Ondorengo balidazioan bankuko APIa tokiko datu-basearekin probatu eta APK zuzendua emuladorean ireki zen.

## Abiarazteko gida

Kopiatu proiektuaren karpeta osoa edo atera ZIP fitxategitik. Ireki karpeta nagusia Fitxategi-esploratzailean, idatzi **powershell** helbide-barran eta sakatu **Enter**. Errepikatu aplikazio bakoitzerako. Itsatsi komando bloke osoa. Lehen instalazioak Interneteko konexioa behar du.

### 1. Django webgunea

Windows-erako Python 3.12 falta bada, instalatu behin eta ireki berriro PowerShell.

~~~powershell
winget install -e --id Python.Python.3.12 --source winget --scope user
~~~

Itsatsi bloke hau karpeta nagusitik. Python 3.12k Django eta Pillow aurrez konpilatuta instalatzen ditu .venv-win ingurunean. DJANGO_LOCAL_DEVELOPMENT aldagaiak tokiko modua gaitzen du.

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

Ireki [errezeten webgunea](http://127.0.0.1:8000/) eta utzi terminala irekita.

### 2. Bankuaren webgunea eta APIa

Node.js 24 falta bada, instalatu behin eta ireki berriro PowerShell.

~~~powershell
winget install -e --id OpenJS.NodeJS.24 --source winget
~~~

Itsatsi bloke hau karpeta nagusitik irekitako bigarren terminalean.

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

Itxaron **Bank API listening on 127.0.0.1:3000** mezua. Ireki [bankuaren webgunea](http://127.0.0.1:3000/preview/) eta sortu probako kontua. [Osasun-egiaztapenak](http://127.0.0.1:3000/api/health/check) HTTP 200 eman behar du. Utzi terminala irekita Android aplikazioa erabiltzeko.

### 3. Android aplikazioa

Android Studio falta bada, instalatu eta ireki hasierako laguntzailea osatzeko.

~~~powershell
winget install -e --id Google.AndroidStudio --source winget
~~~

**SDK Manager** atalean instalatu **Android 15 (API 35)**, **Android SDK Platform-Tools**, **Android Emulator**, **Android SDK Build-Tools 35.0.0**, **NDK (Side by side) 27.1.12297006** eta **CMake 3.22.1**. Bertsio zehatzak ikusteko, erabili **Show Package Details**. Onartu lizentziak. [NDK eta CMake instalatzeko gida](https://developer.android.com/studio/projects/install-ndk).

**Device Manager** atalean sortu API 35eko telefono birtual bat. Abiarazi emuladore bakarra eta itxaron Androiden hasierako pantaila ikusi arte. Bide pertsonalizatuak erabili badituzu, ezarri JAVA_HOME edo ANDROID_HOME.

Utzi bankuko APIa martxan. Itsatsi bloke hau karpeta nagusitik irekitako hirugarren terminalean.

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

Aplikazioan erabili **http://10.0.2.2:3000** eta sakatu **Health Check**. **API is up** agertzen denean, hasi saioa bankuaren webgunean sortutako probako kontuarekin.

<img src="Damn-Vulnerable-Bank-master/images/screen1.jpg" alt="Bankuko Android aplikazioaren hasierako pantailaren jatorrizko irudia" width="220">

*2. irudia. Proiektuaren jatorrizko pantaila-irudia. Tokiko emuladorean erabili goiko 10.0.2.2:3000 helbidea.*

## Erabilera-proba

### Errezeten webgunea

1. Ireki **Blueberry Pie** hasierako zerrendatik. Bilatu `Blueberry`, eta gero bilatu agertzen ez den izen bat. Bigarren bilaketan **No matching posts** agertu behar da.
2. Erregistratu probako erabiltzaile bat **Signup** botoiarekin. Erabili **Share** errezeta bat argitaratzeko. Idatzi izenburua, edukia eta identifikatzaile erabilgarri bat **Slug** eremuan, adibidez `tarta-manzana-prueba`. Utzi **Thumbnail** hutsik.
3. Ireki errezeta eta egiaztatu artikulua kargatzen dela. Sakatu **Logout** eta egiaztatu [argitaratzeko orria](http://127.0.0.1:8000/share) saio-hasierara bideratzen dela.

### Bankuaren webgunea eta Android

1. Sortu **A** eta **B** probako kontuak bankuko webgunean. Saioak bereizita mantentzeko, bigarren kontua leiho pribatuan ireki. Apuntatu bakoitzaren kontu-zenbakia eta hasierako saldoa.
2. **A** kontuan, gehitu **B** **Añadir beneficiario** edo **Add Benificiary** aukerarekin. Administratzaileak eskaera onartu behar du webguneko **Solicitudes pendientes** atalean. Ikusi [administratzailea prestatzeko komandoa](#administratzailea-prestatu).
3. Androiden hasi saioa **A** kontuarekin. **My Profile** atalean kontu-zenbakia ikusten da eta **My Balance** atalean saldoa. Sakatu **Transfer Money**, aukeratu onartutako **B** kontua eta bidali `25`. Berretsi bidaltzailearen bankuko pasahitzarekin.
4. **Transactions** atalean mugimendua agertu behar da. Erabili **Download PDF** deskarga egiaztatzeko. Nabigatzailean kontu berdinekin egiaztatu **A** kontuak 25 gutxiago eta **B** kontuak 25 gehiago dituela.
5. Amaieran, probatu **Password Reset** eta hasi berriz saioa pasahitz berriarekin. **Currency Rates** aukerak dibisen webgunea irekitzen du. **Logout** botoiak aplikazioko saioa ixten du.

#### Administratzailea prestatu

Administratzaile bat falta bada, ireki PowerShell terminal bat `BackendServer` karpetan. Komandoak pasahitza modu ezkutuan eskatzen du. Aukeratu gutxienez 12 karaktereko pasahitza.

~~~powershell
$clave = Read-Host "Administratzailearen pasahitza" -AsSecureString
$env:BANK_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new('', $clave).Password
try {
    npm.cmd run create-admin -- admin-pruebas
} finally {
    Remove-Item Env:BANK_ADMIN_PASSWORD -ErrorAction SilentlyContinue
}
~~~

## Aurkikuntzak eta zuzenketak

Identifikatzaileak eta larritasunak PDFko auditoria-atalean agertzen diren berak dira. Kode-estekek gaur egungo fitxategiak irekitzen dituzte. PDFko hasierako lerro-erreferentziek aldaketen aurreko kodea deskribatzen dute.

### Django · segurtasuna

#### DS-01 · Cookiearen deserializazioa

**Larritasuna — Kritikoa.** Bilaketa-ikuspegiak nabigatzailetik jasotako cookiea formatu exekutagarri batez deserializatzen du. Zerbitzarian kodea exekutatzeko arriskua dakar.

**Hasierako proposamena.** Kendu objektuen deserializazioa eta baztertu cookie zaharra. Bilaketa-testua gorde behar bada, erabili saioa edo baliozkotutako testu hutsa.

**Auditoriako erreferentzia.** homepage/views.py · 47–66 · Kode-azterketa.

**Aplikatutako zuzenketa.** Objektuen deserializazioa kendu da. Bilaketa-katea testu gisa hartu eta luzeraz mugatzen da. Erantzunak lehengo cookiea iraungitzen du. [views.py](vulnerable-django-master/homepage/views.py).

#### DS-02 · Kanpoko orrietara birbideratzea

**Larritasuna — Ertaina.** Saioa hasi ondoren, helmuga erabiltzailearen sarreratik hartzen da jatorria egiaztatu gabe. Erabiltzailea kanpoko orri batera bidera dezake.

**Hasierako proposamena.** Onartu tokiko bideak soilik eta erabili hasierako orria helmuga lehenetsi gisa.

**Auditoriako erreferentzia.** account/views.py · 27–37 · Kode-azterketa.

**Aplikatutako zuzenketa.** Saioa hasi ondorengo helmugaren bidea, ostalaria eta protokoloa baliozkotzen dira. Helmuga desegokia bada, hasierara bideratzen du. [views.py](vulnerable-django-master/account/views.py).

#### DS-03 · Ekoizpeneko ezarpen ahulak

**Larritasuna — Handia.** Gako pribatua kodean dago eta DEBUG aktibatuta dago. Salbuespen batek barneko xehetasunak erakuts ditzake. Ostalari-zerrenda ere hutsik dago.

**Hasierako proposamena.** Irakurri balioak ingurunetik, biratu gakoa, desgaitu DEBUG eta konfiguratu ostalari baimenduak. Ezarri saio-cookieen HTTPS babesa ekoizpenean.

**Auditoriako erreferentzia.** bakery/settings.py · 23–29, 45–55 · Kode-azterketa.

**Aplikatutako zuzenketa.** Gako pribatua eta ostalariak ingurunetik kargatzen dira. Garapen modua berariaz gaitu behar da. Ekoizpen-ezarpenek HTTPS eta cookie seguruak gaitzen dituzte. [settings.py](vulnerable-django-master/bakery/settings.py).

#### DS-04 · Menpekotasun finkatu zaharrak

**Larritasuna — Ertaina.** Betekizun-fitxategiak Django 4.0.0 eta Pillow 9.0.0 finkatzen ditu. Bertsio horiekin ekoizpeneko eguneratzeak eta bateragarritasuna berrikusi behar dira.

**Hasierako proposamena.** Hautatu mantentze aktiboko bertsio bateragarriak, eguneratu blokeo-fitxategia eta exekutatu egiaztapenak CI prozesuan.

**Auditoriako erreferentzia.** requirements.txt · 1–18 · Kode-azterketa.

**Aplikatutako zuzenketa.** Eskakizunak Django 5.2 eta Pillow 12 serieetara eguneratu dira. Tokiko probetan Python 3.13.9 eta Django 5.2.20 erabili dira. [requirements.txt](vulnerable-django-master/requirements.txt).

Djangoko bilaketak ORMaren `icontains` iragazkia erabiltzen du. Aztertutako bilaketaren arrisku kritikoa cookiearen tratamenduan zegoen.

### Django · funtzionaltasuna

#### DF-01 · Bilaketa zuzenean irekitzea

**Larritasuna — Ertaina.** GET bidez bilaketa irekitzeak HTTP 500 ematen du. Emaitzak eta cookiearen balioa POST adarrean prestatzen dira. POST bidezko ohiko bilaketak HTTP 200 eman du.

**Hasierako proposamena.** Bilaketa irakurtzeko GET erabili eta emaitzen hasierako balioa definitu. Mantendutako metodo bakoitzari erantzun koherentea eman.

**Auditoriako erreferentzia.** homepage/views.py · 47–66 · Exekuzioa.

**Aplikatutako zuzenketa.** Bilaketak GET, HEAD eta POST onartzen ditu. Emaitzak eskaera bakoitzean prestatzen eta hamar sarrerako orrietan erakusten dira. [views.py](vulnerable-django-master/homepage/views.py), [tests.py](vulnerable-django-master/homepage/tests.py).

#### DF-02 · Irudirik gabeko artikulua

**Larritasuna — Handia.** Txantiloiak irudiaren URLari heltzen dio eremua hutsik dagoenean. Proban, artikuluaren xehetasun-orriak eta hasierako zerrendak HTTP 500 eman dute.

**Hasierako proposamena.** Egiaztatu irudi-eremua lehenik eta erakutsi ordezko irudia edo utzi irudia kanpoan. Aplikatu baldintza zerrendan eta xehetasun-orrian.

**Auditoriako erreferentzia.** homepage/models.py · 10; homepage/templates/homepage/index.html · 15; post.html · 11.

**Aplikatutako zuzenketa.** Txantiloiek irudia dagoenean soilik irakurtzen dute haren URLa. Hasierako zerrendak, bilaketak eta xehetasun-orriak aukerako irudia onartzen dute. [index.html](vulnerable-django-master/homepage/templates/homepage/index.html), [post.html](vulnerable-django-master/homepage/templates/homepage/post.html), [search.html](vulnerable-django-master/homepage/templates/homepage/search.html).

#### DF-03 · Artikulu ezezaguna edo slug bikoitza

**Larritasuna — Ertaina.** Artikulu ezezagun batek HTTP 500 eman du. Slug eremuak ez du bakartasun-murrizketarik; bikoiztuek ere bilaketa bakarra hutsaraz dezakete.

**Hasierako proposamena.** Erabili 404 erantzuna artikulua falta denean. Ebatzi dauden bikoiztuak eta gehitu bakartasun-murrizketa migrazio bidez.

**Auditoriako erreferentzia.** homepage/views.py · 20–25; homepage/models.py · 5–10 · Exekuzioa eta kode-azterketa.

**Aplikatutako zuzenketa.** Artikulu ezezagunak HTTP 404 ematen du. Migrazioak lehen slug-a gordetzen du, bikoiztuei atzizkia gehitzen die eta bakartasuna ezartzen du. [views.py](vulnerable-django-master/homepage/views.py), [models.py](vulnerable-django-master/homepage/models.py), [0006_unique_article_slug.py](vulnerable-django-master/homepage/migrations/0006_unique_article_slug.py).

#### DF-04 · Saioa ixteko beste metodoak

**Larritasuna — Ertaina.** Saioa ixteko GET eskaerak HTTP 500 eman du, ikuspegiak POST bakarrik erantzuten duelako.

**Hasierako proposamena.** Mugatu ikuspegia POST metodora Django dekoratzailearekin eta itzuli HTTP 405 gainerako metodoetarako.

**Auditoriako erreferentzia.** account/views.py · 48–51 · Exekuzioa.

**Aplikatutako zuzenketa.** Saioa amaitzeko ikuspegia POSTera mugatu da. Beste metodoek HTTP 405 erantzuna jasotzen dute. [views.py](vulnerable-django-master/account/views.py), [tests.py](vulnerable-django-master/account/tests.py).

#### DF-05 · Erregistroko balioak eta erroreak

**Larritasuna — Ertaina.** Erregistro baliogabea jaso ondoren ikuspegiak inprimaki berria sortzen du. Proban bidalitako erabiltzaile-izena galdu egin da.

**Hasierako proposamena.** Mantendu bidalitako inprimakia eta erakutsi eremu bakoitzeko balidazio-erroreak.

**Auditoriako erreferentzia.** account/views.py · 7–25; account/templates/account/signup.html · 30–34 · Exekuzioa.

**Aplikatutako zuzenketa.** Erregistro baliogabearen inprimakia berriz erakusten da bidalitako erabiltzaile-izenarekin eta eremuetako balidazio-erroreekin. [views.py](vulnerable-django-master/account/views.py), [signup.html](vulnerable-django-master/account/templates/account/signup.html).

#### DF-06 · Nabigazio-elementu osatugabeak

**Larritasuna — Txikia.** Orri zaharragoen botoia esteka huts batera doa. Saio-hasierako botoiak erregistroko etiketa du eta gogoratzeko laukiak ez du bidaltzeko izenik.

**Hasierako proposamena.** Konektatu orrialdekatzea edo kendu botoia. Zuzendu saio-hasierako etiketa eta lotu laukia saioaren iraunkortasunarekin.

**Auditoriako erreferentzia.** homepage/templates/homepage/index.html · 26; account/templates/account/login.html · 23–31.

**Aplikatutako zuzenketa.** Sarrerak hamar artikuluko orrietan zerrendatzen dira. Saio-hasierako botoia zuzendu eta Remember me aukera saioaren iraunkortasunari lotu zaio. [index.html](vulnerable-django-master/homepage/templates/homepage/index.html), [login.html](vulnerable-django-master/account/templates/account/login.html).

### Bankua · zerbitzaria eta baimenak

#### BS-01 · SQL injekzioaren arriskua

**Larritasuna — Kritikoa.** Saldoa eguneratzeko kodeak bezeroak bidalitako zenbatekoa SQL adierazpen gordin batean txertatzen du. Zenbatekoaren sarrera datu gisa lotu behar da.

**Hasierako proposamena.** Erabili zenbateko positibo eta mugatu bat, formatu monetario bakarrean; eguneratu saldoak eragiketa parametrizatuekin.

**Auditoriako erreferentzia.** BackendServer/lib/api/Balance/transfer.js · 20–22, 42–59.

**Aplikatutako zuzenketa.** Zenbatekoa eta hartzailearen kontua zenbaki oso positibo eta mugatu gisa baliozkotzen dira. Saldoa Sequelize-ren decrement eta increment eragiketekin eguneratzen da. [transfer.js](Damn-Vulnerable-Bank-master/BackendServer/lib/api/Balance/transfer.js).

#### BS-02 · Transferentzia zatitua eta aldiberekotasuna

**Larritasuna — Handia.** Mugimenduaren erregistroa eta bi saldoak bereiz idazten dira. Akats batek idazketa partziala utz dezake; aldi bereko bidalketek aurretik irakurritako saldo bera erabil dezakete.

**Hasierako proposamena.** Erabili datu-baseko transakzio bakarra, blokeoa edo eguneraketa baldintzatua, eta itzuli emaitza commit ondoren. Gehitu idempotentzia.

**Auditoriako erreferentzia.** BackendServer/lib/api/Balance/transfer.js · 23–68.

**Aplikatutako zuzenketa.** Zordunketa, abonua eta mugimendu-erregistroa datu-baseko transakzio berean gauzatzen dira. Eskaera-ID berak transferentzia bera behin bakarrik erregistratzen du. [transfer.js](Damn-Vulnerable-Bank-master/BackendServer/lib/api/Balance/transfer.js), [transferRequest.js](Damn-Vulnerable-Bank-master/BackendServer/models/transferRequest.js).

#### BS-03 · Pasahitzak testu arruntean

**Larritasuna — Handia.** Erregistroak pasahitza zuzenean gordetzen du; saio-hasierak eta pasahitz-aldaketak balio hori zuzenean konparatzen dute.

**Hasierako proposamena.** Gorde Argon2id motako hashak, ordeztu lehengo pasahitzak migrazio edo berrezartze bidez, eta mugatu saiakeren maiztasuna.

**Auditoriako erreferentzia.** BackendServer/lib/api/User/ · register.js: 20–40; login.js: 20–26; changePassword.js: 20–40.

**Aplikatutako zuzenketa.** Pasahitzak ausazko gatzarekin eta scrypt hasharekin gordetzen dira. Saio-hasierako saiakerak mugatzen dira. Abiaraztean, lehengo testu arrunteko pasahitzak tratatzen dira. [passwords.js](Damn-Vulnerable-Bank-master/BackendServer/lib/passwords.js), [initialize.js](Damn-Vulnerable-Bank-master/BackendServer/lib/initialize.js), [rateLimits.js](Damn-Vulnerable-Bank-master/BackendServer/middlewares/rateLimits.js).

#### BS-04 · JWT sinadura eta iraungipena

**Larritasuna — Handia.** Sinadura-gakoa kodean dago eta tokenaren sorreran ez da iraungitze-eperik ezartzen. Gakoa agerian geratzeak tokenen fidagarritasuna arriskuan jartzen du.

**Hasierako proposamena.** Kudeatu gakoa zerbitzarian, biratu gakoa, eskatu exp eta egiaztatu algoritmoa, jaulkitzailea eta hartzailea.

**Auditoriako erreferentzia.** BackendServer/lib/api/User/login.js · 30–36; middlewares/validateToken.js · 28, 77.

**Aplikatutako zuzenketa.** Sinadura-gakoa kodearen kanpoan dago. JWTaren algoritmoa, jaulkitzailea, hartzailea eta 15 minutuko indarraldia egiaztatzen dira. Pasahitza aldatzeak aurreko tokenak baliogabetzen ditu. [tokens.js](Damn-Vulnerable-Bank-master/BackendServer/lib/tokens.js), [validateToken.js](Damn-Vulnerable-Bank-master/BackendServer/middlewares/validateToken.js).

Onuradunen onespena administratzailearen rolaren mende dago. Saldoa eta mugimenduak zerbitzariak saioan identifikatutako kontuari lotzen dizkio. [validateToken.js](Damn-Vulnerable-Bank-master/BackendServer/middlewares/validateToken.js), [view.js](Damn-Vulnerable-Bank-master/BackendServer/lib/api/Transactions/view.js).

### Bankua · Android segurtasuna

#### BM-01 · Tokenak gailuan eta logetan

**Larritasuna — Handia.** Saio-tokena zifratu gabe idazten da SharedPreferences biltegian, eta balioa aplikazioaren logera ere bidaltzen da. Manifestuak babeskopiak gaitzen ditu.

**Hasierako proposamena.** Kendu tokena eta datu sentikorrak logetatik. Babestu gordetako balioak Android Keystore bidez kudeatutako gakoarekin eta baztertu saio-datuak babeskopietatik.

**Auditoriako erreferentzia.** BankLogin.java · 84–90; AndroidManifest.xml · 8–18.

**Aplikatutako zuzenketa.** Saio-tokena AES-GCM bidez zifratuta gordetzen da. Gakoa Android Keystore-k kudeatzen du. Tokena ezabatzen da saioa ixtean eta babeskopietatik kanpo geratzen da. [Session.java](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/java/com/app/damnvulnerablebank/Session.java), [BankLogin.java](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/java/com/app/damnvulnerablebank/BankLogin.java), [data_extraction_rules.xml](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/res/xml/data_extraction_rules.xml).

#### BM-02 · Zifratu gabeko konexioen baimena

**Larritasuna — Handia.** Manifestuak HTTP trafikoa onartzen du. Zerbitzaria konfiguratzeko pantailak erabiltzaileak idatzitako helbidea gordetzen du.

**Hasierako proposamena.** Erabili HTTPS soilik ekoizpenean, baliozkotu zerbitzariaren helbidea eta bereizi garapeneko sare-konfigurazioa.

**Auditoriako erreferentzia.** AndroidManifest.xml · 8–18; MainActivity.java · 112–120.

**Aplikatutako zuzenketa.** Zerbitzariaren helbidea baliozkotzen da. Ekoizpeneko aplikazioak HTTPS eskatzen du. Debug aldaerak HTTP onartzen du tokiko helbide zehatzetarako. [BankApi.java](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/java/com/app/damnvulnerablebank/BankApi.java), [network_security_config.xml](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/res/xml/network_security_config.xml).

#### BM-03 · Esportatutako jarduerak eta WebView

**Larritasuna — Handia.** Saldoaren eta bidalketaren jarduerak kanpotik ireki daitezke. Kanpoko loturetarako jarduerak ere sarreraren URLa WebView batean kargatzen du, JavaScript gaituta.

**Hasierako proposamena.** Itxi barneko jarduerak esportazioari. WebViewrako onartu HTTPS eta jatorri fidagarriak soilik, eta desgaitu JavaScript aukeran.

**Auditoriako erreferentzia.** AndroidManifest.xml · 19–51; CurrencyRates.java · 19–55.

**Aplikatutako zuzenketa.** Saldoaren eta transferentzien jarduerak barnekoak dira. Dibisen pantailak HTTPS helbide finko bat irekitzen du nabigatzailean. [AndroidManifest.xml](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/AndroidManifest.xml), [CurrencyRates.java](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/java/com/app/damnvulnerablebank/CurrencyRates.java).

#### BM-04 · Biometriaren egiaztapena gailuan

**Larritasuna — Ertaina.** Bidalketaren pantailak egiaztapen biometrikoa du, eta zerbitzariak saio-tokena eta eragiketaren datuak erabiltzen ditu. Tokiko egiaztapena ez dago eragiketari zerbitzarian lotuta.

**Hasierako proposamena.** Arrisku handiko eragiketetan, lotu bigarren egiaztapena kontuari eta eragiketari, iraungitze labur eta erabilera bakarrearekin.

**Auditoriako erreferentzia.** SendMoney.java · 141–193; BackendServer/lib/api/Balance/transfer.js · 18–23.

**Aplikatutako zuzenketa.** Gailuko biometria erabilgarri badago, aplikazioak egiaztapena eska dezake. Zerbitzariak transferentzia bakoitzaren pasahitza egiaztatzen du, gailuko egiaztapenetik aparte. [SendMoney.java](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/java/com/app/damnvulnerablebank/SendMoney.java), [transfer.js](Damn-Vulnerable-Bank-master/BackendServer/lib/api/Balance/transfer.js).

Androiden manifestuak `INTERNET` eta `USE_BIOMETRIC` baimenak deklaratzen ditu. Transferentzia-proban egiaztatzeko kasuak dira biometria erabilgarri izatea, erregistratuta ez egotea, erabiltzaileak prozesua bertan behera uztea eta aplikaziora itzultzean agertzen den egoera.

### Bankua · funtzionaltasuna

#### BF-01 · Zenbaki-sarrera hauskorra

**Larritasuna — Ertaina.** Onuraduna onartzeko eta dirua bidaltzeko pantailek testua zenbaki bihurtzen dute. Sarrera hutsek edo barrutitik kanpoko zenbakiek NumberFormatException sor dezakete.

**Hasierako proposamena.** Baliozkotu eremu hutsak, formatua eta tartea bihurketa egin aurretik. Utzi formularioa agerian eta markatu zuzentzeko eremua.

**Auditoriako erreferentzia.** ApproveBeneficiary.java · 42–45; SendMoney.java · 69–88.

**Aplikatutako zuzenketa.** Onuraduna onartzeko IDa eta transferentziaren zenbaki-eremuak bihurtu aurretik edo bihurketan baliozkotzen dira. Eremuan bertan agertzen da errorea. [SendMoney.java](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/java/com/app/damnvulnerablebank/SendMoney.java), [ApproveBeneficiary.java](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/java/com/app/damnvulnerablebank/ApproveBeneficiary.java).

#### BF-02 · Arrakasta-mezua goizegi

**Larritasuna — Ertaina.** Biometriaren callbackak transferentzia arrakastatsua dela erakusten du eskaera bidali aurretik. Sareko edo saldoaren akats bat geroago irits daiteke.

**Hasierako proposamena.** Erakutsi bidalketa-egoera eta baieztatu eragiketa APIaren arrakasta-erantzuna iritsi ondoren.

**Auditoriako erreferentzia.** SendMoney.java · 91–122, 175–178.

**Aplikatutako zuzenketa.** Biometriak baieztapen-dialogora eramaten du. Aplikazioak arrakasta-mezua erakusten du soilik APIak eragiketa baieztatzen duenean. [SendMoney.java](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/java/com/app/damnvulnerablebank/SendMoney.java).

#### BF-03 · PDFaren kodetzea eta erroreak

**Larritasuna — Ertaina.** Zerbitzariak PDFaren bufferra UTF-8 testura bihurtzen du, eta horrek byte bitarrak alda ditzake. Errore-adarrak hedadura horretan definitu gabeko aldagaia erabiltzen du.

**Hasierako proposamena.** Bidali PDFa aplikazio/pdf erantzun bitar gisa edo erabili Base64 garraio-formatua. Erabili harrapatutako errore-aldagaia eta probatu deskargaren byteak.

**Auditoriako erreferentzia.** BackendServer/lib/api/Transactions/download.js · 80–103.

**Aplikatutako zuzenketa.** Kontuari lotutako azken 500 mugimenduak gehienez PDF bitar gisa bidaltzen dira. Androiden dokumentua sistemako gordetze-leihoarekin gorde daiteke. [download.js](Damn-Vulnerable-Bank-master/BackendServer/lib/api/Transactions/download.js), [GetTransactions.java](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/java/com/app/damnvulnerablebank/GetTransactions.java).

#### BF-04 · Eraikuntza-ingurunea

**Larritasuna — Ertaina.** Android proiektuak Gradle 6.1.1 eta Android Gradle Plugin 4.0.1 erabiltzen ditu. Emandako gidak JDK 17.0.6 aipatzen du, eta bateragarritasuna egiaztatzeko eskatzen du. Node edukiontzia 10.19.0n oinarritzen da.

**Hasierako proposamena.** Finkatu bateragarria den tresna-katea, dokumentatu JDKa eta egiaztatu Android eraikuntza zein edukiontziarena CI prozesuan.

**Auditoriako erreferentzia.** DamnVulnerableBank/gradle/wrapper/gradle-wrapper.properties · 6; build.gradle · 8; BackendServer/Dockerfile · 1.

**Aplikatutako zuzenketa.** Gradle Wrapper 8.14.3, Android Gradle Plugin 8.10.1 eta Android SDK 35 erabiltzen dira. JDK 21.0.8rekin konpilatu da, Java 17 bateragarritasunarekin. Bankuko Dockerfilea Node.js 24ra eguneratu da. [gradle-wrapper.properties](Damn-Vulnerable-Bank-master/DamnVulnerableBank/gradle/wrapper/gradle-wrapper.properties), [build.gradle](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/build.gradle), [Dockerfile](Damn-Vulnerable-Bank-master/BackendServer/Dockerfile).

## Proben emaitzak

### Hasierako Django probak

Hasierako auditorian Django **5.2.6**, memoriako SQLite eta fikziozko artikuluak erabili ziren. Jatorrizko eskakizunek Django 4.0.0 finkatzen zuten. Hona hemen zuzenketen aurreko exekuzioa eta espero zen portaera.

| Kasua | Jasotakoa | Espero dena |
| --- | --- | --- |
| Hasierako zerrenda, irudirik gabeko artikulu batekin | 500 · ValueError | 200; zerrenda erabilgarri |
| Artikulua irudiarekin | 200 | 200 |
| Artikulua irudirik gabe | 500 · ValueError | 200; aukerako irudirik gabe |
| Artikulu ezezaguna | 500 · DoesNotExist | 404 |
| Bilaketa zuzenean, GET | 500 · UnboundLocalError | 200 edo 405, diseinuaren arabera |
| Bilaketa POST bidez | 200; dagokion artikulua | 200; iragazitako emaitza |
| Saioa ixtea, GET | 500 · ValueError | 405 |
| Erregistroa izen errepikatuarekin | 200; izena ez da mantendu | 200; izena eta eremuaren errorea ikusgai |

<img src="vulnerable-django-master/media/apple-pie.jpg" alt="Tokiko proba batean erabilitako sagar-tartaren argazkia" width="340">

*3. irudia. Irudidun artikuluaren proban erabilitako sagar-tartaren argazkia.*

Hasierako inguruneko egiaztapenean `fields.E210` agertu zen, Pillow instalatu gabe zegoelako. HTTP kasuak datu-base isolatuan exekutatu ziren, fitxategi berririk igo gabe.

### Zuzenketen ondoko egiaztapenak

| Atala | Egiaztatutakoa | Emaitza |
| --- | --- | --- |
| Django | Bilaketa eta cookie zaharra; irudirik gabeko artikulua; HTTP 404; argitaratzeko saioa; erregistroko erroreak; saioa hasi eta ixtea. | 6 proba automatiko gaindituta. |
| Bankuko APIa | Saioa eta rola; onuradunaren onespena; transferentzia bera aldi berean bidaltzea; saldoak; PDF bitarra; pasahitz-aldaketaren ondoko tokena. | Integrazio-proba gaindituta, SQLite-rekin. |
| Android | Debug APKaren konpilazioa eta instalazioa. Emuladorean aplikazioa ireki zen eta bezeroaren aginte-panela ikusi zen. | Eraikuntza eta hasierako abiaraztea egiaztatuta. |
| Tokiko webguneak | [Un]baked eta bankuaren web interfazea nabigatzailean egiaztatu ziren. | Bi webguneek HTTP 200 eman zuten. |

Proba automatikoak berriz egiteko, exekutatu komando bakoitza dagokion proiektuaren karpetan.

| Proiektua | Komandoa |
| --- | --- |
| Django | `$env:DJANGO_LOCAL_DEVELOPMENT = "1"` eta `.\.venv\Scripts\python.exe manage.py test` |
| Bankuko APIa | `npm.cmd test`, `BackendServer` karpetan |
| Android | `.\gradlew.bat :app:testDebugUnitTest`, `DamnVulnerableBank` karpetan |

## Konponketa-plana eta geratzen den lana

| Urratsa | Egin beharrekoa | Onarpen-irizpidea |
| --- | --- | --- |
| 1 · Django cookiea | Kendu deserializazioa eta ezarri bilaketaren portaera metodo bakoitzean. | Bilaketak emaitza zuzenak ematen ditu eta cookie zaharra baztertzen da. |
| 2 · Transferentzia | Baliozkotu zenbatekoa eta elkartu idazketak transakzio bakarrean. | Saldoen batura eta mugimenduen erregistroa koherenteak dira hutsegitearen edo aldiberekotasunaren aurrean. |
| 3 · Baimenak eta saioa | Biratu gakoak, babestu tokenak eta egiaztatu rola eta kontuaren jabetza. | Beste kontuaren baliabidea eta administratzaile-eragiketak baimen egokiarekin bakarrik eskuratzen dira. |
| 4 · Interfazea | Zuzendu Django erroreak eta Android sarrerak, mezuak eta PDF deskarga. | Django: 404 eta 405 dagokien tokian. Android: balidazio-mezu egokia eta PDF irakurgarria. |
| 5 · CI/CD | Eraiki Docker eta Android; erabili garapeneko eta ekoizpeneko konfigurazio bereiziak. | Egiaztapenek huts eginez gero, argitalpena gelditu egiten da. |

Saldoa eguneratzeko hiru aukera aztertu ziren. **SQL parametrizatuak** zenbatekoa eta kontu-zenbakia parametro gisa lotzen ditu. **Sequelize-ren saldo-eragiketek** baliozkotutako zenbatekoa ORM bidez eguneratzen dute. **Gordetako prozedurak** baliozkotzea eta eragiketa datu-basean zentralizatzen ditu. Kodean Sequelize-ren aukera ezarri da, bi saldoak eta mugimenduaren idazketa transakzio berean sartuta. Lehendik erabiltzen den ORMarekin bat dator, eta parametroen eta transakzioaren kudeaketa aplikazio-mailan zentralizatzen du. Blokeoa edo eguneraketa baldintzatua eta atzera-egitea berariaz probatzekoak dira.

Tokiko exekuzioa SQLite-rekin egiaztatu da. **MySQL, Docker eta ekoizpeneko HTTPS konfigurazioa** beste ingurune batean balidatzeko geratzen dira. CI/CD integrazioa lan-planaren barruan dago. Androiden **transferentzia eta PDF gordetzea** eskuz egiaztatzeko pausoak Erabilera-proban daude. Transferentzien hautatzaileko onespen-iragazkia berrikusteko dago. APIak onartu gabeko hartzaileak baztertzen ditu. [Androiden hautatzaileko iturburua](Damn-Vulnerable-Bank-master/DamnVulnerableBank/app/src/main/java/com/app/damnvulnerablebank/ViewBeneficiaryAdmin.java)

## Erreferentziak

- [Auditoria teknikoa, PDF bertsioa](ESJ-3-Erronka-Auditoria-Teknikoa.pdf)
- [3. erronkako txostenaren eredua](ESJ-Txostena-Erronka3.docx)
- [3. erronkako hasierako jarraibideak](Pausuak-Erronka3.docx)
- [Vulnerable Django iturburua](vulnerable-django-master/)
- [Damn Vulnerable Bank iturburua](Damn-Vulnerable-Bank-master/)
