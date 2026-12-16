# Erdikoaren arteko erasoa (Man-in-the-Middle, MitM)

Dokumentu honek unibertsitateko proiektu baterako laborategi kontrolatuan erabilitako sare-topologia azaltzen du, eta Parrot OS (KDE Plasma) sistema batean Ethernet konexioa (`eno1`) eta Wi-Fi sarbide-puntua (`wlp3s0`) sare-zubi baten bidez lotzeko konfigurazioa jasotzen du.

## Helburua eta baimen-esparrua

Proba `192.168.100.0` sare pribatuan eta proiekturako baimendutako gailuekin bakarrik egin behar da. Sare horretatik kanpoko gailuen edo erabiltzaileen trafikoa ez da aztertu behar, ezta baimenik gabeko kredentzialak edo eduki pribatuak bildu ere. Sare unibertsitario partekatu batean lan egin aurretik, sarearen arduradunaren berariazko baimena behar da; ahal denean, laborategi isolatu bat erabili.

## Kontzeptua eta laborategiko topologia

**Erdikoaren arteko erasoa (MitM)** komunikazioaren bi muturren artean kokatzen denean gertatzen da: bitarteko gailuak trafikoa igaroaraz edo behatu dezake, eta muturrek zuzenean komunikatzen ari direla pentsa dezakete. Segurtasun-proba batean, kontzeptu hori sareko komunikazioaren konfidentzialtasuna, osotasuna eta muturren egiaztapena aztertzeko erabiltzen da.

Laborategi honetan ordenagailuak Ethernet interfazea eta Wi-Fi sarbide-puntua zubi baten bidez lotzen ditu. Mugikorra sarbide-puntura konektatzen denean, zubiak trafikoa sare nagusira igarotzen du; DHCP zerbitzariak mugikorrari sare horretako IP helbidea esleitzen dio. Horrek ordenagailua sareko komunikazio-bidean kokatzen du, baina **zubi bat sortzeak berez ez du trafikoa deszifratzen**. HTTPS/TLS bidez babestutako edukia enkriptatuta dago, eta proba honek ez du babes hori saihesten.

```text
Sareko bideratzailea ── Ethernet (eno1) ── Ordenagailua / zubia
                                              │
                                      Wi-Fi sarbide-puntua (wlp3s0)
                                              │
                                      Baimendutako mugikorra
```

Zubiak 2. geruzan lotzen ditu sare-interfazeak; ez du NAT bidezko bideratze berezirik egiten. Interfazeen izenak (`eno1`, `wlp3s0`), konexio-profilaren izenak (`nashe`) eta zubi birtualaren izena (`mashe`) sistemaren konfigurazioaren araberakoak dira.

## 1. Sare-zubia sortzea KDE Plasman

### 1.1. Zubi-profila sortzea

1. Ireki **Sistemaren hobespenak > Wi-Fi eta sareak**.
2. Sakatu **+** (konexio berria gehitzeko), aukeratu **Zubia (Bridge)** eta sakatu *Sortu*.
3. Eman konexioari izen bat; adibidez, `nashe`.
4. Eman zubi-interfaze birtualari izen bat; adibidez, `mashe`.
5. **STP (Spanning Tree Protocol):** mantendu gaituta sare-topologiak begiztak izan baditzake. Laborategi txiki eta isolatu batean soilik desgaitu, topologiak begiztarik sortuko ez duela ziurtatu ondoren.
6. **IPv4** fitxan, aukeratu **Automatikoa (DHCP)**, sareko DHCP zerbitzariak zubiari IP helbidea esleitu behar badio.

### 1.2. Ethernet interfazea zubiari gehitzea

1. Zubiaren **Zubia** fitxan, sakatu **Gehitu** eta aukeratu **Ethernet**.
2. **Gailua** eremuan, aukeratu kable bidezko interfazea, adibidez, `eno1`.
3. Gorde konexioa.

### 1.3. Wi-Fi sarbide-puntua konfiguratzea

1. Zubiaren **Zubia** fitxan, sakatu **Gehitu** eta aukeratu **Wi-Fi**.
2. **Wi-Fi** fitxan:
   * **Gailua:** hautatu hari gabeko txartela, adibidez, `wlp3s0`.
   * **SSID:** idatzi laborategiko sarearen izena.
   * **Modua:** aukeratu **Sarbide-puntua (Access Point)**.
   * **Banda:** aukeratu bateragarritasun-proben arabera; 2,4 GHz-ko B/G banda erabil daiteke gailu zaharragoekin bateragarritasuna behar denean.
   * **Ezkutukoa:** utzi desgaituta, sarearen ikusgarritasuna probatu nahi bada.
3. **Wi-Fi segurtasuna** fitxan, aukeratu **WPA/WPA2 Personal** eta ezarri laborategirako pasahitz sendo bat.
4. Gorde konexioa eta sakatu **Aplikatu**.

> Interfaze grafikoaren aukerak NetworkManager-en eta Wi-Fi txartelaren gaitasunen araberakoak dira. Konfigurazio batek ez badu zubia eta sarbide-puntua batera onartzen, ez behartu sare partekatu batean; erabili laborategirako egokia den ekipamendua edo konfigurazioa.

### 1.4. Aurreko konexioak

Zubiak interfaze fisikoen kontrola hartzeko, deskonektatu Ethernet interfazearen ohiko konexio-profila, eta kendu erabili nahi ez diren zubi-profil zaharrak. Ez ezabatu beste lanetarako behar diren profilak.

## 2. Aktibatzea eta egoera egiaztatzea

NetworkManager-en konexio-profilen izenak zure sisteman desberdinak izan daitezke. Beheko adibideetan `nashe`, `nashe802-3-ethernet` eta `nashe802-11-wireless` izenak erabiltzen dira.

### 2.1. Zubia eta Ethernet aktibatzea

```bash
sudo nmcli connection up nashe
sudo nmcli connection up nashe802-3-ethernet
```

Zubiaren egoera egiaztatzeko:

```bash
ip a show mashe
```

Interfazea aktibo dagoela (`state UP`) eta dagokion IP helbidea esleituta dagoela egiaztatu.

### 2.2. Wi-Fi gailua erabilgarri ez badago

`device wlp3s0 not available` errorea agertzen bada, egiaztatu Wi-Fi txartela aktibo dagoela eta NetworkManager-ek kudeatzen duela:

```bash
sudo rfkill unblock wifi
nmcli radio wifi on
sudo systemctl start wpa_supplicant
sudo nmcli device set wlp3s0 managed yes
sudo nmcli connection up nashe802-11-wireless
```

Komandoek errorea ematen badute, ez jarraitu sare partekatu batean aldaketak behartzen; egiaztatu gailuaren eta NetworkManager-en konfigurazioa.

### 2.3. Konexio aktiboak egiaztatzea

```bash
nmcli connection show --active
```

Zubiaren, Ethernet konexioaren eta Wi-Fi konexioaren egoera aztertu. Baimendutako mugikorra sarera konektatzen bada, egiaztatu DHCP zerbitzariak sareko helbide bat esleitu diola. IP helbidea jasotzeak konektibitatea baieztatzen du, baina ez du berez frogatzen aplikazioen trafikoa behatu daitekeenik edo TLS babesa hauts daitekeenik.

## 3. Probaren mugak eta amaiera

Proba kontzeptualak komunikazioaren bidea eta sare-konfigurazioaren ondorioak azter ditzake. Ez saiatu pasahitzak jasotzen, beste erabiltzaileen trafikoa atzematen edo enkriptatzea saihesten. Emaitzak dokumentatzean, erabili baimendutako gailuak eta datu ez-sentikorrak.

Konfigurazioa prest dagoenean, **Wireshark** erabil daiteke laborategiko interfaze egokian baimendutako gailuen sare-trafikoa aztertzeko. Ikus daitekeen trafikoa sarearen eta interfazearen konfigurazioaren araberakoa da; protokoloei eta konexioei buruzko metadatuak ikus daitezke, baina HTTPS/TLS bidez enkriptatutako edukia ez da irakurgarri bihurtzen. Harrapaketa laborategiko gailuetara mugatu.

Proba amaitzean, itzali laborategiko konexioak eta itzuli ordenagailua ohiko sare-konfiguraziora:

```bash
sudo nmcli connection down nashe802-11-wireless
sudo nmcli connection down nashe802-3-ethernet
sudo nmcli connection down nashe
sudo nmcli device connect eno1
```

Bestela, ohiko Ethernet profila berriz konekta daiteke **Sistemaren hobespenak > Wi-Fi eta sareak** atalean. Amaieran, egiaztatu mugikorra laborategiko sarbidetik deskonektatu dela eta ordenagailuak espero den ohiko konexioa duela.
