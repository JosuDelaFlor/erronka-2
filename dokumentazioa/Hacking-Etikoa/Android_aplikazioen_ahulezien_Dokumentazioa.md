# Android aplikazioen ahulezien auditoria

## 1. Sarrera

Praktika honetan Android aplikazioen segurtasuna aztertzen ari naiz, ADB eta Drozer erabiliz. IsardVDIko hiru makina birtual erabili ditut, enpresako proba-ingurune isolatu batean. Aztertutako aplikazioak Sieve eta InsecureBankv2 dira.

Helburua aplikazioen osagai esportatuak identifikatzea, haien baimenak aztertzea eta segurtasun-arazo posibleak dokumentatzea da. Ariketak lau atal ditu: Sieve-ren Activities, InsecureBankv2-ren Activities, Broadcast Receivers eta Content Providers.

## 2. Sarearen konfigurazioa

| Makina | IP helbidea | Funtzioa |
|---|---|---|
| HE_E2_KaliAndroid | 192.168.10.199 | ADB, Drozer eta analisia |
| HE_E2_AndroidDrozer | 192.168.10.200 | Aztertutako Android aplikazioak |
| MikrotikCheetSheet | Dagoeneko konfiguratuta | Routerra eta DHCP zerbitzaria |

MikroTik-ek Android makinari IP helbidea ematen dio DHCP bidez. Makina guztien arteko konexioa egiaztatu dut ping erabiliz.

Kali-n:

```bash
ip -br a
ping -c 4 192.168.10.200
```

MikroTik-en konfigurazioa ikusteko, aldaketarik egin gabe:

```text
/ip address print
/ip dhcp-server lease print
```

## 3. ADB eta Drozer prestatzea

### 3.1. ADB konexioa

ADB (Android Debug Bridge) Android makina Kali-tik kudeatzeko erabiltzen da.

Kali-ko terminal normalean:

```bash
adb start-server
adb connect 192.168.10.200:5555
adb devices -l
```

Espero den emaitza:

```text
192.168.10.200:5555    device
```

Konexioa eginda dagoenean, Android-eko paketeak ikus daitezke:

```bash
adb shell pm list packages -3
```

### 3.2. Python eta Drozer bertsioak

Kali-n Python 3.11.7 nuen. Drozer-en instalazio zaharra Python 2 erabiltzen ari zela ikusi nuenez, Python 2.7 ere instalatu dut. Android-en dagoen Drozer Agent-en bertsioa 2.3.4 da.

```bash
python3 --version
python2.7 --version
which drozer
head -n 1 "$(which drozer)"
adb shell dumpsys package com.mwr.dz | grep version
```

Python 2 zaharkituta dago; proba-ingurune honetara mugatu behar da. Ez da gomendagarria produkzioko sistemetan erabiltzea.

### 3.3. Drozer konexioa

Android-en Drozer Agent aplikazioa ireki eta **Embedded Server** aktibatu behar da. Gero, Kali-n:

```bash
adb forward tcp:31415 tcp:31415
adb forward --list
drozer console connect
```

Konexioa eginda dagoenean `dz>` agertzen da. Nire kasuan, Drozer-era sartzea lortu dut.

Bi terminal erabili ditut: bat ADB komandoetarako eta bestea Drozer-eko `run` komandoetarako.

### 3.4. Izandako arazoak

- `Connection refused`: hasieran Drozer-ek ezin zuen konexioa ezarri.
- `Received an empty response from the Agent`: konexioan ez zen agentearen erantzun baliodunik jasotzen.
- Python 2-ri buruzko abisua: Python bertsio zaharraren abisua zen. Ez du berez frogatzen konexio-arazoaren arrazoia hori zenik.

Diagnostikorako erabilitako komandoak:

```bash
adb devices
adb forward --list
adb shell netstat -an | grep 31415
adb shell dumpsys package com.mwr.dz | grep version
adb logcat -d | grep -iE "com.mwr.dz|drozer|FATAL EXCEPTION" | tail -50
```

Drozer Agent 2.3.4 instalatuta zegoela baieztatu dut. Hasieran 31415 portua ez zen `netstat` emaitzan agertzen. Gero Drozer konexioa lortu dut, baina ez dut errorearen kausa zehatza baieztatu.

## 4. Aplikazioak identifikatzea

Hasierako bilaketa iragaziek ez zuten emaitzarik erakutsi. Aplikazio guztiak zerrendatuz, Android-en aplikazioak instalatuta zeudela ikusi dut.

ADB:

```bash
adb shell pm list packages -3
```

Drozer:

```text
run app.package.list
```

Identifikatutako paketeak:

| Aplikazioa | Paketea |
|---|---|
| Sieve | `com.mwr.example.sieve` |
| InsecureBankv2 | `com.android.insecurebankv2` |
| Drozer Agent | `com.mwr.dz` |

Ez da APK berririk instalatu behar, bi aplikazioak Android-en instalatuta daudelako.

## 5. 1. ariketa: Sieve — Activities

Activity bat Android aplikazio bateko pantaila edo erabiltzaile-interfazearen osagai bat da. Esportatuta dagoenean, beste aplikazio batzuetatik abiarazi ahal izango da, ezarritako baimenen eta kontrolen arabera.

### 5.1. Eraso-azalera eta Activities zerrenda (eginda)

Drozer-en:

```text
run app.package.attacksurface com.mwr.example.sieve
run app.activity.info -a com.mwr.example.sieve
```

Lortutako emaitzak:

| Osagaia | Kopurua |
|---|---:|
| Activities esportatuak | 3 |
| Broadcast Receivers esportatuak | 0 |
| Content Providers esportatuak | 2 |
| Services esportatuak | 2 |
| Debuggable | Bai |

| Activity | Permission |
|---|---|
| FileSelectActivity | null |
| MainLoginActivity | null |
| PWList | null |

`Permission: null` agertzeak esan nahi du osagaiari ez zaiola baimen espezifikorik deklaratu. Horrek ez du berez frogatzen autentifikazioa saihestu daitekeenik.

### 5.2. ADB bidez informazioa jasotzea (zuzentzeke edo egiaztatzeke)

```bash
adb shell dumpsys package com.mwr.example.sieve
adb shell dumpsys package com.mwr.example.sieve > sieve.txt
```

Hasieran `com.mwr.sieve` idatzi nuen. Izen zuzena `com.mwr.example.sieve` da.

### 5.3. Pantailen egiaztapena (egiteke)

Saioa hasteko pantaila modu normalean ireki eta egiaztatu:

ADB:

```bash
adb shell am start -n com.mwr.example.sieve/.MainLoginActivity
```

Drozer:

```text
run app.activity.start --component com.mwr.example.sieve com.mwr.example.sieve.MainLoginActivity
```

Gainerako Activities-en kasuan, aplikazioaren kodea eta autentifikazio-kontrolak aztertu behar dira. Proba-kontu batekin saioaren egoera egiaztatu, eta baimenik gabeko erabiltzaile bati eduki babestua erakusten zaion dokumentatu behar da, datu errealik erabili gabe.

Oraindik ez dut pantaila babestuetara baimenik gabe sartzea baieztatu.

## 6. 2. ariketa: InsecureBankv2 — Activities

### 6.1. Eraso-azalera eta Activities (eginda)

Drozer-en:

```text
run app.package.attacksurface com.android.insecurebankv2
run app.activity.info -a com.android.insecurebankv2
```

Lortutako emaitzak:

| Osagaia | Kopurua |
|---|---:|
| Activities esportatuak | 5 |
| Broadcast Receivers esportatuak | 1 |
| Content Providers esportatuak | 1 |
| Services esportatuak | 0 |
| Debuggable | Bai |

| Activity | Permission | Funtzioa |
|---|---|---|
| LoginActivity | null | Saioa hastea |
| PostLogin | null | Saioaren osteko menua |
| DoTransfer | null | Transferentzien pantaila |
| ViewStatement | null | Mugimenduak ikustea |
| ChangePassword | null | Pasahitza aldatzea |

Hasieran `tun` idatzi nuen `run` idatzi beharrean. Komandoa zuzendu ondoren bost Activities-ak agertu dira.

### 6.2. ADB bidez informazioa jasotzea (zuzentzeke edo egiaztatzeke)

```bash
adb shell dumpsys package com.android.insecurebankv2
adb shell dumpsys package com.android.insecurebankv2 > insecurebank.txt
```

Pakete zuzena `com.android.insecurebankv2` da, ez `com.mwr.insecurebankv2`.

### 6.3. Pantailen egiaztapena (egiteke)

ADB:

```bash
adb shell am start -n com.android.insecurebankv2/.LoginActivity
```

Drozer:

```text
run app.activity.start --component com.android.insecurebankv2 com.android.insecurebankv2.LoginActivity
```

Gainerako pantailen autentifikazio- eta baimen-kontrolak aztertzea falta da. Erabiltzaile eta datu faltsuak soilik erabili behar dira, transferentziarik edo pasahitz-aldaketarik egin gabe.

## 7. 3. ariketa: Broadcast Receivers

Broadcast Receiver bat Android-ek edo beste aplikazio batek bidalitako gertaerak jasotzeko erabiltzen da. Intent-ek `action` bat eta parametro gehigarriak (`extras`) izan ditzake.

### 7.1. Receiver esportatuak (eginda)

Drozer:

```text
run app.broadcast.info -a com.android.insecurebankv2
run app.broadcast.info -a com.android.insecurebankv2 -i
```

Lehenengo komandoarekin `com.android.insecurebankv2.MyBroadCastReceiver` identifikatu dut. `Permission: null` agertzen da. Bigarren komandoaren emaitza oraindik ez dut dokumentatu.

ADB bidez paketea aztertzeko:

```bash
adb shell dumpsys package com.android.insecurebankv2
```

### 7.2. APK eta Java kodea aztertzea (egiteke)

JADX aplikazioaren kodea eta `AndroidManifest.xml` aztertzeko erabil daiteke. Baimendutako proba-APKren kopia erabiliko dut, kodearen segurtasun-kontrolak aztertzeko.

JADX instalatuta dagoen egiaztatzeko:

```bash
command -v jadx-gui
```

APKren kopia lokala prest dagoenean:

```bash
jadx-gui InsecureBankv2.apk
```

Aztertu beharrekoa:

- Manifestuan receiver-a esportatuta dagoen eta baimenik eskatzen duen.
- `onReceive()` metodoa eta Intent-aren `action`.
- `getStringExtra()` bidez jasotzen diren parametroak eta haien balidazioa.
- SMS funtzioak baimendutako erabiltzaileak soilik erabil ditzakeen.

### 7.3. SMS Spoofing egiaztatzea (egiteke)

Ariketak ADB eta Drozer bidez SMS Spoofing egiaztatzea eskatzen du. Horretarako, enpresak baimendutako SMS simulagailu edo mock zerbitzua erabili behar da, benetako telefonorik eta kredentzialik gabe.

Emaitzak dokumentatzeko, simulagailuaren logak eta aplikazioaren baimen-kontrolak aztertuko dira. Une honetan ez dago SMS Spoofing arrakastatsuaren ebidentziarik.

Logak aztertzeko, proba-inguruneko erregistroetan datu sentikorrik gorde gabe:

```bash
adb logcat -d | grep -iE "MyBroadCastReceiver|FATAL EXCEPTION"
```

## 8. 4. ariketa: Content Providers

Content Provider bat aplikazioen artean datuak partekatzeko erabiltzen da. `content://` motako URIak erabiltzen ditu. Baimenak ondo konfiguratuta ez badaude, informazioa agerian gera daiteke.

### 8.1. Sieve-ren Providers (egiteke)

Drozer:

```text
run app.provider.info -a com.mwr.example.sieve
```

Aurreko eraso-azaleraren emaitzaren arabera, bi provider esportatu ditu. Haien izenak eta baimenak oraindik ez ditut baieztatu.

### 8.2. InsecureBankv2-ren Providers (eginda)

```text
run app.provider.info -a com.android.insecurebankv2
```

Lortutako emaitzak:

| Eremua | Balioa |
|---|---|
| Content Provider | `com.android.insecurebankv2.TrackUserContentProvider` |
| Authority | `com.android.insecurebankv2.TrackUserContentProvider` |
| Read Permission | null |
| Write Permission | null |
| Multiprocess Allowed | False |
| Grant Uri Permissions | False |

Irakurketa- eta idazketa-baimen espezifikoak ez direla deklaratu ikusi dut. Hala ere, kodeak barne-kontrolak izan ditzake.

### 8.3. CONTENT_URI eta datuen babesa (egiteke)

JADX erabiliz, provider bakoitzaren `AndroidManifest.xml`, `CONTENT_URI` konstanteak eta `UriMatcher` konfigurazioa aztertuko ditut. URI bakoitzaren funtzioa eta behar dituen baimenak dokumentatu behar dira.

Ariketak datu sentikorrak kontsultatzeko arriskua ere aztertzea eskatzen du. Horretarako, proba-erregistro faltsuak erabiliko dira, eta baimen-kontrolen emaitzak jasoko dira. Ez da benetako pasahitzik, gakorik edo datu pertsonalik bilduko.

Komandoen laguntza ikusteko:

```text
run app.provider.query --help
```

ADB:

```bash
adb shell content --help
```

## 9. SQL Injection (egiteke)

SQL Injection gertatu daiteke kanpotik jasotako balioak SQL kontsultetan modu ez-seguruan sartzen direnean. Dokumentuak SELECT, WHERE eta SORT atalak aztertzea eskatzen du.

| SQL atala | Android parametroa | Zer egiten du? |
|---|---|---|
| SELECT | projection | Zutabeak aukeratu |
| WHERE | selection / selectionArgs | Erregistroak iragazi |
| ORDER BY | sortOrder | Emaitzak ordenatu |

JADX-en Content Provider bakoitzaren `query()` metodoa aztertuko dut. Egiaztatu beharrekoa:

- `projection` eta `sortOrder` balioak zerrenda baimendu batekin egiaztatzen diren.
- `selectionArgs` erabiltzen den balioak SQL kontsultatik bereizteko.
- Kanpoko parametroak SQL kodearekin zuzenean elkartzen diren.
- Irakurtzeko baimena egiaztatzen den kontsulta egin aurretik.

Adibide segurua, aplikazio propio baten kodean:

```java
String selection = "name = ?";
String[] selectionArgs = { testName };
```

`?` parametroak datua eta SQL agindua bereizten ditu. Zutabeen izenak eta ordenatzeko aukerak ere aparte balidatu behar dira.

Ez dut oraindik SQL Injection ahulezia baieztatu. Kodearen azterketaren eta proba-kasu kontrolatuen emaitzak falta dira. SQL errore bat agertzeak ez du berez frogatzen injekzioa posible denik.

## 10. Beste ahulezia posibleak (egiteke)

SQL Injection-ez gain, Content Providers-ek beste segurtasun-arazo batzuk izan ditzakete:

| Metodoa | Arriskua | Babesa |
|---|---|---|
| query() | Baimenik gabeko irakurketa | Irakurketa-baimenak eta erabiltzailearen egiaztapena |
| insert() | Baimenik gabeko datuen sarrera | Idazketa-baimenak |
| update() | Baimenik gabeko aldaketak | Erregistro bakoitzaren baimenak |
| delete() | Datuen ezabaketa | Idazketa eta jabetza kontrolak |
| openFile() | Fitxategietara baimenik gabeko sarbidea edo Path Traversal | Bide kanonikoak eta baimendutako direktorioak |

Metodo horiek kodean berrikusi eta babesak dokumentatzea falta da. Ez dut fitxategirik edo erregistrorik ezabatu edo aldatu.

## 11. Falta diren probak egiteko gida, pausoz pauso

Atal honetan aurreko ariketak osatzeko prozedura zehatzak daude. Komandoak prest daude, baina emaitzak ez dira asmatu: nire makinetan exekutatu eta benetako emaitzak erantsi behar ditut.

### 11.1. ADB pakete-izenak zuzendu eta ebidentziak gorde

Kali-ko terminal normalean:

```bash
mkdir -p ~/android-auditoria/ebidentziak ~/android-auditoria/apk ~/android-auditoria/kodea
cd ~/android-auditoria
adb devices -l
adb shell pm list packages -3 | tee ebidentziak/01-paketeak.txt
adb shell dumpsys package com.mwr.example.sieve > ebidentziak/02-sieve.txt
adb shell dumpsys package com.android.insecurebankv2 > ebidentziak/03-insecurebank.txt
```

Fitxategiak ondo sortu direla eta aurreko pakete-izenaren errorea ez dagoela egiaztatzeko:

```bash
ls -lh ebidentziak/
grep -i 'Unable to find package' ebidentziak/02-sieve.txt ebidentziak/03-insecurebank.txt
```

`grep` komandoak ezer erakusten ez badu, errore hori ez da fitxategietan aurkitu. Pakete zuzena agertzen dela ere begiratu behar dut:

```bash
grep -F 'com.mwr.example.sieve' ebidentziak/02-sieve.txt | head
grep -F 'com.android.insecurebankv2' ebidentziak/03-insecurebank.txt | head
```

### 11.2. Sieve-ren bi Content Providers identifikatu

Drozer-eko `dz>` kontsolan:

```text
run app.provider.info -a com.mwr.example.sieve
run app.provider.info -a com.android.insecurebankv2
```

Provider bakoitzean `Authority`, `Read Permission`, `Write Permission` eta `Grant Uri Permissions` begiratu behar ditut.

| Aplikazioa | Provider | Authority | Irakurketa | Idazketa |
|---|---|---|---|---|
| Sieve | 1. providerraren izena | Egiaztatu | Egiaztatu | Egiaztatu |
| Sieve | 2. providerraren izena | Egiaztatu | Egiaztatu | Egiaztatu |
| InsecureBankv2 | TrackUserContentProvider | com.android.insecurebankv2.TrackUserContentProvider | null | null |

Sieve-n bi provider esportatu daudela baieztatuta dago, baina haien izen eta baimen zehatzak oraindik ez dira jasotako pantaila-argazkietan agertzen. `null` agertzen bada, ez dago eremu horretan deklaratutako baimen espezifikorik; barneko kontrolak aztertu behar dira.

### 11.3. Activities: ADB eta Drozer bidez dokumentatu

Lehenengo, Android-en aplikazioak itxi eta saioa hasteko pantailak egiaztatuko ditut. ADB bidez:

```bash
adb shell am start -n com.mwr.example.sieve/.MainLoginActivity
adb shell dumpsys activity activities | grep mResumedActivity
```

Drozer bidez:

```text
run app.activity.start --component com.mwr.example.sieve com.mwr.example.sieve.MainLoginActivity
```

InsecureBankv2-rekin, ADB bidez:

```bash
adb shell am start -n com.android.insecurebankv2/.LoginActivity
adb shell dumpsys activity activities | grep mResumedActivity
```

Drozer bidez:

```text
run app.activity.start --component com.android.insecurebankv2 com.android.insecurebankv2.LoginActivity
```

Bi metodoek saioa hasteko pantaila irekitzen duten begiratu behar dut. Android bertsioaren arabera `mResumedActivity` ez bada agertzen, pantaila aktiboa ikusteko:

```bash
adb shell dumpsys window | grep -E 'mCurrentFocus|mFocusedApp'
```

Gainerako pantailak aztertzeko, proba-kontu batekin aplikazioaren ohiko interfazea erabiliko dut, eta JADX bidez `onCreate()` eta `onResume()` metodoetan saioaren eta baimenen kontrolak berrikusiko ditut. Ez dut transferentziarik edo pasahitz errealik erabiliko.

| Aplikazioa | Activity | Baimen deklaratua | Egiaztapenaren egoera |
|---|---|---|---|
| Sieve | MainLoginActivity | null | ADB/Drozer bidez irekiera egiaztatu |
| Sieve | FileSelectActivity | null | Kodea eta fitxategien sarbide-kontrola berrikusi |
| Sieve | PWList | null | Kodea eta saio-kontrola berrikusi |
| InsecureBankv2 | LoginActivity | null | ADB/Drozer bidez irekiera egiaztatu |
| InsecureBankv2 | PostLogin | null | Saio-kontrola berrikusi |
| InsecureBankv2 | DoTransfer | null | Eragiketen baimen-kontrola berrikusi |
| InsecureBankv2 | ViewStatement | null | Datuen jabetza-kontrola berrikusi |
| InsecureBankv2 | ChangePassword | null | Pasahitza aldatzeko autentifikazioa berrikusi |

Pantaila irekitzeak ez du berez autentifikazioaren hutsegitea frogatzen. Babestutako datuen edo eragiketen kontrolak dira garrantzitsuak.

### 11.4. APK fitxategiak Kali-ra kopiatu eta JADX bidez aztertu

JADX-ekin kodea aztertzeko, Android-en instalatutako bi proba-aplikazioen APK fitxategiak erabiliko ditut. Ez dira aplikazio berriak instalatuko.

Kali-n:

```bash
cd ~/android-auditoria
adb shell pm path com.mwr.example.sieve
adb shell pm path com.android.insecurebankv2
```

Oinarrizko APKren bidea hartu eta kopiatzeko:

```bash
SIEVE_APK=$(adb shell pm path com.mwr.example.sieve | tr -d '\r' | sed -n '1s/^package://p')
BANK_APK=$(adb shell pm path com.android.insecurebankv2 | tr -d '\r' | sed -n '1s/^package://p')
adb pull "$SIEVE_APK" apk/Sieve.apk
adb pull "$BANK_APK" apk/InsecureBankv2.apk
ls -lh apk/
sha256sum apk/*.apk | tee ebidentziak/04-apk-sha256.txt
```

`pm path` komandoak hainbat APK itzultzen baditu, lehenengoa bakarrik ez da nahitaez nahikoa aplikazio osoa aztertzeko; gainerako split APKak ere kontuan hartu behar dira.

JADX instalatuta dagoen egiaztatu:

```bash
command -v jadx
command -v jadx-gui
```

JADX ez badago, eta enpresako baimendutako pakete-biltegia eskuragarri badago:

```bash
sudo apt update
sudo apt install jadx
```

Internetik ez badago, enpresak prestatutako instalazio-paketea behar da.

Interfaze grafikoarekin:

```bash
jadx-gui apk/Sieve.apk
```

Beste terminal batean:

```bash
jadx-gui apk/InsecureBankv2.apk
```

Kodea karpetetara esportatzeko (CLI bertsioa erabilgarri badago):

```bash
jadx -d kodea/sieve apk/Sieve.apk
jadx -d kodea/insecurebank apk/InsecureBankv2.apk
find kodea -name AndroidManifest.xml
```

Manifestuan osagaiak eta esportazio-konfigurazioa aurkitzeko:

```bash
grep -nE '<activity|<receiver|<provider|<service|android:exported|android:permission|android:readPermission|android:writePermission' kodea/sieve/resources/AndroidManifest.xml
grep -nE '<activity|<receiver|<provider|<service|android:exported|android:permission|android:readPermission|android:writePermission' kodea/insecurebank/resources/AndroidManifest.xml
```

JADX bertsioaren arabera manifestuaren kokapena aldatu daiteke; horregatik `find` komandoa erabili dut lehenago. Deskonpilazioa ez da beti jatorrizko Java kodearen kopia zehatza.

### 11.5. Broadcast Receiver: action eta extras berrikusi

Drozer-en:

```text
run app.broadcast.info -a com.android.insecurebankv2 -i
```

JADX-en `MyBroadCastReceiver` klasea eta `AndroidManifest.xml` ireki. `intent-filter` atalean action deklarazioa begiratu, eta `onReceive()` metodoan sarrerako parametroen balidazioa, deitzailearen baimenak eta SMS zerbitzurako deia aztertu.

| Eremua | Nire emaitza |
|---|---|
| Receiver | MyBroadCastReceiver (baieztatuta) |
| Baimen deklaratua | null (baieztatuta) |
| Action | Kodearen azterketan jasotzeke |
| Extras eta datu motak | Kodearen azterketan jasotzeke |
| Sarrerako parametroen balidazioa | Egiaztatzeke |
| SMS bidali aurreko baimen-kontrola | Egiaztatzeke |

Action eta extras zehatzak nire APKren kodean baieztatu behar ditut. Ez da nahikoa Interneteko beste bertsio baten emaitza kopiatzea.

### 11.6. SMS proba: simulazio lokala, benetako mezurik bidali gabe

Enuntziatuak SMS Spoofing eskatzen du. Arriskua ulertzeko, lehenengo SMS bidalketa ordezkatzen duen mock bat erabiliko dut Kali-n, Python 3 erabiliz. Proba honek ez du Android-eko SMS zerbitzua ukitzen eta ez du sareko mezurik bidaltzen.

```bash
cd ~/android-auditoria
cat > sms_mock.py <<'PYCODE'
def send_mock(authorized, recipient, message):
    if not authorized:
        return "BLOCKED: baimenik gabe"
    if recipient != "TEST_RECIPIENT":
        return "BLOCKED: proba-hartzailea ez da zuzena"
    return "MOCK: proba-mezua onartuta"

assert send_mock(False, "TEST_RECIPIENT", "AUDIT_TEST") == "BLOCKED: baimenik gabe"
assert send_mock(True, "OTHER", "AUDIT_TEST").startswith("BLOCKED")
assert send_mock(True, "TEST_RECIPIENT", "AUDIT_TEST").startswith("MOCK")
print("3 proba lokal zuzen; ez da SMSrik bidali")
PYCODE
python3 sms_mock.py | tee ebidentziak/05-sms-mock.txt
```

Android-en aplikazioaren ohiko funtzioak aztertu eta erregistroak ikusteko:

```bash
adb logcat -d | grep -iE 'MyBroadCastReceiver|FATAL EXCEPTION' | tail -50
```

Logetan datu sentikorrak badaude, ez dira README-an edo repositorioan argitaratuko. Mock proba honek kontrol egoki baten portaera erakusten du soilik; ez du InsecureBankv2-ren SMS Spoofing egiaztatzen. Benetako aplikazioko SMS proba enpresaren test-harness edo SMS simulagailu baimenduarekin egiteko geratzen da. Ez dut aplikazioari SMS faltsuak bidaltzeko komando operatiborik sartu.

### 11.7. CONTENT_URI eta sarbide-kontrolak

`Authority` providerra identifikatzeko erabiltzen da; URIaren bideak datu multzo edo baliabide jakin bat identifikatzen du. Authority bakarrik ez da beti kontsultatzeko URI osoa.

JADX-en provider bakoitzaren klasean `CONTENT_URI`, `UriMatcher`, `addURI()` eta manifestuko baimenak aztertuko ditut. Dokumentatu behar dira URIaren funtzioa, datu mota eta sarbidea mugatzeko kontrola. Ez da benetako pasahitzik edo gakorik atera behar.

ADB eta Drozer-en laguntza kontsultatzeko:

```bash
adb shell content --help
```

```text
run app.provider.query --help
```

| Provider | URIaren bidea | Datu mota | Sarbide-kontrola |
|---|---|---|---|
| Sieve 1 | Kodean egiaztatu | Egiaztatu | Egiaztatu |
| Sieve 2 | Kodean egiaztatu | Egiaztatu | Egiaztatu |
| InsecureBankv2 | Kodean egiaztatu | Egiaztatu | Egiaztatu |

Proba-datuak sortzeko, aplikazioen ohiko interfazea erabiliko dut. Datu sintetikoak besterik ez: adibidez `AUDIT_USER` eta `AUDIT_RECORD`. Sarbide baimenduaren eta baimenik gabeko sarbidearen emaitzak enpresaren proba-harness-ean erregistratu behar dira. Aplikazioaren barneko datu babestuak ateratzeko komandoak ez dira gida honetan sartzen.

### 11.8. SELECT, WHERE eta SORT — SQL Injection ebaluazioa

JADX-en provider bakoitzaren `query()` metodoa bilatu eta hiru parametroak nola erabiltzen diren aztertu. Kontrol hauek behar dira:

| Atala | Kontrol egokia | Arriskua kontrolik gabe |
|---|---|---|
| SELECT | Zutabeen allowlist-a | Eskaera ez-baimenduak |
| WHERE | Kontsulta finkoa eta `selectionArgs` | SQL agindua eta datuak nahastea |
| SORT | Zutabe eta ordena baimenduen allowlist-a | SQL adierazpen arbitrarioak |

Kali-n SQLite-ren memoria hutseko datu-base propioarekin kontrolak nola funtzionatzen duten frogatzeko:

```bash
cd ~/android-auditoria
cat > sqlite_kontrolak.py <<'PYCODE'
import sqlite3

conn = sqlite3.connect(":memory:")
conn.execute("CREATE TABLE audit (id INTEGER, name TEXT)")
conn.executemany("INSERT INTO audit VALUES (?, ?)", [(1, "AUDIT_A"), (2, "AUDIT_B")])

allowed_columns = {"id", "name"}
allowed_sort = {"id ASC", "id DESC", "name ASC", "name DESC"}

def query(column, name, sort):
    if column not in allowed_columns or sort not in allowed_sort:
        raise ValueError("Parametroa ez dago baimenduta")
    return conn.execute(f"SELECT {column} FROM audit WHERE name = ? ORDER BY {sort}", (name,)).fetchall()

assert query("name", "AUDIT_A", "id ASC") == [("AUDIT_A",)]
assert query("name", "O'Neil", "id ASC") == []
for col, sort in [("unknown", "id ASC"), ("name", "unknown")]:
    try:
        query(col, "AUDIT_A", sort)
    except ValueError:
        print("Baimendu gabeko aukera blokeatuta:", col, sort)
    else:
        raise AssertionError("Balidazioa falta da")
print("SELECT, WHERE eta SORT kontrol lokalen probak zuzen")
conn.close()
PYCODE
python3 sqlite_kontrolak.py | tee ebidentziak/06-sql-kontrolak.txt
```

Proba honen datu-basea ez da Sieve edo InsecureBankv2-ren datu-basea. Kontrol egokiaren adibide erreproduzigarria da, ez aplikazio horietan SQL Injection dagoen froga. Aplikazio bakoitzerako kodearen aurkikuntzak eta enpresak baimendutako test-kasu kontrolatuak behar dira.

| Aplikazioa | SELECT | WHERE | SORT | Ondorioa |
|---|---|---|---|---|
| Sieve | Egiaztatzeke | Egiaztatzeke | Egiaztatzeke | Ez baieztatuta |
| InsecureBankv2 | Egiaztatzeke | Egiaztatzeke | Egiaztatzeke | Ez baieztatuta |

### 11.9. Beste Content Provider ahuleziak

JADX-en `query()`, `insert()`, `update()`, `delete()` eta `openFile()` metodoak aztertuko ditut. Metodo bakoitzean deitzailearen baimenak, erregistroaren jabetza eta sarrerako balidazioa egiaztatzen diren begiratu behar da.

- Irakurketa: erabiltzaileak bere datuak soilik ikusi behar ditu.
- Sarrera, aldaketa eta ezabaketa: baimen egokia behar dute.
- Fitxategiak: baimendutako direktoriotik kanpoko sarbidea blokeatu behar da.
- `debuggable`: produkzioan desaktibatuta egon behar da.

Path Traversal-en prebentzioa ulertzeko, Kali-ko proba lokal eta isolatu bat egin daiteke. Ez du Android-eko fitxategirik irakurtzen:

```bash
python3 - <<'PYCODE'
from pathlib import Path
from tempfile import TemporaryDirectory
with TemporaryDirectory() as tmp:
    base = (Path(tmp) / 'allowed').resolve()
    base.mkdir()
    def permitted(name):
        path = (base / name).resolve()
        return path == base or base in path.parents
    assert permitted('report.txt')
    assert not permitted('../outside.txt')
    print('Fitxategi-bideen kontrol lokala zuzen')
PYCODE
```

Ondorioa: CONTENT_URI baten bidez, konfigurazioaren arabera, irakurketa ez ezik idazketa, aldaketa, ezabaketa edo fitxategien sarbidea ere egon daitezke. Nire aplikazioetan aukera horiek ez dira oraindik baieztatu.

### 11.10. Pantaila-argazkiak eta azken ebidentziak

Android-en saioa hasteko pantailen argazkiak gordetzeko, pantaila bakoitza ohiko interfazetik ireki ondoren:

```bash
cd ~/android-auditoria
adb exec-out screencap -p > ebidentziak/07-sieve-login.png
```

InsecureBankv2 ireki ondoren:

```bash
adb exec-out screencap -p > ebidentziak/08-insecurebank-login.png
```

Drozer eta JADX-ren emaitzen argazkiak Kali-ren pantaila-argazkien tresnarekin gorde. Fitxategiak dauden egiaztatzeko:

```bash
ls -lh ~/android-auditoria/ebidentziak/
```

README.md fitxategia `~/android-auditoria/` karpetan jartzen badut, argazkiak Markdown bidez honela gehitu ditzaket:

```markdown
![Sieve-ren saioa hasteko pantaila](ebidentziak/07-sieve-login.png)
![InsecureBankv2-ren saioa hasteko pantaila](ebidentziak/08-insecurebank-login.png)
```

Argazki horiek sortu arte estekak ez dira aktibatu behar. Ez ditut emaitzarik edo pantaila-argazkirik asmatu.

## 12. Praktikaren egoera

- [x] Sarearen konfigurazioa eta ping probak.
- [x] ADB eta Drozer konexioak.
- [x] Aplikazioen paketeak eta eraso-azalera identifikatzea.
- [x] Sieve-ren hiru Activities eta InsecureBankv2-ren bost Activities identifikatzea.
- [x] InsecureBankv2-ren Receiver eta Provider identifikatzea.
- [ ] ADB pakete-izenak zuzendu eta emaitzak gorde (11.1).
- [ ] Sieve-ren bi Content Providers identifikatu (11.2).
- [ ] Activities-en egiaztapenak dokumentatu (11.3).
- [ ] APK eta Java kodea JADX bidez aztertu (11.4).
- [ ] Receiver-aren action eta extras baieztatu (11.5).
- [ ] SMS proba simulatua egin eta aplikazioko proba baimendua dokumentatu (11.6).
- [ ] CONTENT_URI eta sarbide-kontrolak aztertu (11.7).
- [ ] SELECT, WHERE eta SORT kontrolak eta aplikazioko arriskuak ebaluatu (11.8).
- [ ] Beste Provider ahuleziak aztertu (11.9).
- [ ] Azken pantaila-argazkiak eta emaitzak gehitu (11.10).

## 13. Ondorioak

Orain arte bi aplikazioen osagai esportatuak identifikatu ditut. Sieve-k hiru Activities, bi Providers eta bi Services esportatu ditu. InsecureBankv2-k bost Activities, Receiver bat eta Provider bat esportatu ditu. Biak `debuggable` moduan daude. Hainbat osagaitan ez dago baimen espezifikorik deklaratuta.

Hori arrisku posiblea da, baina ez da autentifikazioa saihestu, SMS faltsua bidali, datu babestuak eskuratu edo SQL Injection egin dudan froga. Gida honek falta diren azterketen prozedurak, komando diagnostikoak eta kontrol lokalen adibideak biltzen ditu. Aplikazioen benetako emaitzak nire ingurunean baieztatu ondoren bakarrik osatuko dut azken ondorioa.

Praktika amaitzean, Drozer Agent-eko Embedded Server desaktibatu eta ADB konexioa itxi behar dut:

```bash
adb forward --remove tcp:31415
adb disconnect 192.168.10.200:5555
```

**Oinarria:** `AndroidAhuleziak2 (2).docx`, aurreko README.md eta erabiltzaileak emandako ADB eta Drozer pantaila-argazkiak. 11. ataleko simulazioak eta egiaztapen-prozedurak gida osatzeko gehitu dira; ez dira erabiltzailearen makinetan egindako proben emaitzak.
