# U1 – OT: PLC eta HMI

U1-eko OT sarean PLC bat eta HMI bat daude. PLC-a OpenPLC da, eta fabrikako zinta bat kontrolatzen du. HMI-a Node-RED-ekin egin dugu. Operadoreak HMI-tik zinta martxan jartzen eta gelditzen du, eta haren egoera ikusten du.

Biak makina berean daude, eta Modbus TCP bidez komunikatzen dira.

| Makina | Sarea | IP | Zerbitzuak |
|---|---|---|---|
| U1-OT-PLC | U1-OT (Ziber-T13) | `192.168.30.10` | OpenPLC web (8080), Modbus (502), Node-RED (1880) |

## 1. Makina birtuala

Ubuntu Server 20.04 da, IsardVDI-n, 2 vCPU-rekin. Sare-txartel bakarra du, U1-OT sarean. Gateway-a PA-OT da (`192.168.30.1`).

OT sareak ez du Internetera irteerarik. Horregatik, instalazioa egiteko Default sarea gehitu genion aldi baterako. Dena instalatu ondoren Default sarea kendu genuen.

Sarearen konfigurazio finala (`/etc/netplan/00-installer-config.yaml`):

```yaml
network:
  version: 2
  ethernets:
    enp1s0:
      mtu: 1500
      addresses: [192.168.30.10/24]
      routes:
        - to: default
          via: 192.168.30.1
      nameservers:
        addresses: [192.168.20.20]
```

![Sarea](img/02-sarea.png)

### MTU

Isard-eko sare-txartelek 1946eko MTU-a dute, baina suebakiek 1500ekoa erabiltzen dute. Pakete txikiak pasatzen ziren, baina handiak galdu egiten ziren. Adibidez, web orria ez zen kargatzen. Horregatik MTU-a 1500ean jarri dugu.

## 2. OpenPLC

OpenPLC-ren iturburu-kodea deskargatu eta instalatu dugu:

```bash
git clone https://github.com/thiagoralves/OpenPLC_v3.git
cd OpenPLC_v3
./install.sh linux
```

Instalatu ondoren zerbitzuak ez zuen abiarazten. OpenPLC-ren bertsio berriak Python 3.10-eko sintaxia erabiltzen du (`str | None`), eta Ubuntu 20.04-k Python 3.8 du. `webserver/credentials.py` fitxategiaren hasieran lerro hau gehituz konpondu dugu:

```python
from __future__ import annotations
```

Orain zerbitzua martxan dago eta sistema abiaraztean automatikoki pizten da.

![OpenPLC zerbitzua](img/03-openplc-zerbitzua.png)

### Gotortzea

- Lehenetsitako pasahitza (`openplc`) aldatu dugu. Pasahitza pasahitz-kudeatzailean dago.
- Erabiltzen ez diren protokoloak desgaitu ditugu: S7 eta EtherNet/IP. Modbus bakarrik dago gaituta (502 ataka). Horrela eraso-azalera txikiagoa da.
- PLC-a RUN moduan abiarazten da makina pizten denean.

![OpenPLC ezarpenak](img/04-openplc-ezarpenak.png)

## 3. PLC programa

Programak fabrikako zinta bat simulatzen du:

- HASI botoiak motorra martxan jartzen du, eta GELDITU botoiak gelditu.
- Sentsoreak zintatik pasatzen diren piezak zenbatzen ditu.
- Piezak mugara iristen direnean alarma pizten da eta motorra gelditu egiten da.
- BERREZARRI botoiak kontagailua zeroan jartzen du.

Aldagaiak eta haien Modbus helbideak:

| Aldagaia | PLC helbidea | Modbus | Funtzioa |
|---|---|---|---|
| `hasi` | `%QX0.0` | Coil 0 | Martxan jartzeko botoia |
| `gelditu` | `%QX0.1` | Coil 1 | Gelditzeko botoia |
| `motorra` | `%QX0.2` | Coil 2 | Zintaren motorra |
| `sentsorea` | `%QX0.3` | Coil 3 | Pieza-sentsorea |
| `alarma` | `%QX0.4` | Coil 4 | Mugara iritsi da |
| `berrezarri` | `%QX0.5` | Coil 5 | Kontagailua zeroan jartzeko botoia |
| `kontagailua` | `%QW0` | Holding register 0 | Zenbatutako piezak |
| `muga` | `%QW1` | Holding register 1 | Pieza kopuru maximoa (lehenetsia 10) |

Programa Structured Text-en idatzita dago (`torlojuak.st`):

```
PROGRAM torlojuak
  VAR
    hasi        AT %QX0.0 : BOOL;
    gelditu     AT %QX0.1 : BOOL;
    motorra     AT %QX0.2 : BOOL;
    sentsorea   AT %QX0.3 : BOOL;
    alarma      AT %QX0.4 : BOOL;
    berrezarri  AT %QX0.5 : BOOL;
    kontagailua AT %QW0 : INT;
    muga        AT %QW1 : INT;
  END_VAR
  VAR
    pieza_ertza : R_TRIG;
  END_VAR

  IF muga = 0 THEN
    muga := 10;
  END_IF;

  IF hasi AND NOT alarma THEN
    motorra := TRUE;
  END_IF;
  hasi := FALSE;

  IF gelditu OR alarma THEN
    motorra := FALSE;
  END_IF;
  gelditu := FALSE;

  pieza_ertza(CLK := sentsorea AND motorra);
  IF pieza_ertza.Q THEN
    kontagailua := kontagailua + 1;
  END_IF;

  IF berrezarri THEN
    kontagailua := 0;
  END_IF;
  berrezarri := FALSE;

  alarma := kontagailua >= muga;
END_PROGRAM

CONFIGURATION Config0
  RESOURCE Res0 ON PLC
    TASK task0(INTERVAL := T#20ms, PRIORITY := 0);
    PROGRAM instance0 WITH task0 : torlojuak;
  END_RESOURCE
END_CONFIGURATION
```

Programa OpenPLC-ren web interfazetik igo dugu (Programs → Upload Program). Konpilatu ondoren PLC-a martxan jarri dugu.

![PLC martxan](img/05-plc-running.png)

## 4. HMI (Node-RED)

Node-RED instalatzeko script ofiziala erabili dugu. Node.js 22 eta Node-RED 5 instalatu ditu:

```bash
curl -sL https://raw.githubusercontent.com/node-red/linux-installers/master/deb/update-nodejs-and-nodered -o nodered-install.sh
bash nodered-install.sh
```

Gero bi osagarri instalatu ditugu:

- `@flowfuse/node-red-dashboard`: HMI-aren pantaila egiteko.
- `node-red-contrib-modbus`: PLC-arekin Modbus bidez komunikatzeko.

```bash
cd /home/administrador/.node-red
npm install @flowfuse/node-red-dashboard node-red-contrib-modbus
sudo systemctl enable --now nodered.service
```

### Gotortzea

Hasierako konfigurazioan (`node-red admin init`) hau egin dugu:

- Editorea erabiltzaile eta pasahitzarekin babestuta dago.
- Kredentzialen fitxategia zifratuta dago.
- Function nodoek ezin dute kanpoko modulurik kargatu.
- Erabilera-estatistikak ez dira bidaltzen.

![Node-RED login](img/06-nodered-login.png)

### Fluxua

Node-RED-ek PLC-arekin `127.0.0.1:502` helbidean hitz egiten du, makina berean baitago.

- Botoi bakoitzak coil bat idazten du PLC-an.
- PIEZA botoiak sentsorea simulatzen du. Coil-a piztu eta 0,5 segundo geroago itzaltzen du.
- Muga graduatzaile batekin aldatzen da, eta holding register 1-ean idazten da.
- Segundo bakoitzean coil-ak eta erregistroak irakurtzen dira, eta egoera pantailan erakusten da.

![Node-RED fluxua](img/07-nodered-fluxua.png)

HMI-a `http://192.168.30.10:1880/dashboard` helbidean dago.

![HMI](img/08-hmi.png)

### Probak

| Ekintza | Emaitza |
|---|---|
| HASI sakatu | Motorra: MARTXAN |
| PIEZA sakatu | Piezak kontagailua igotzen da |
| Mugara iritsi | Alarma pizten da eta motorra gelditzen da |
| BERREZARRI sakatu | Piezak zeroan |
| GELDITU sakatu | Motorra: GELDIRIK |

![Proba: martxan](img/09-proba-martxan.png)

![Proba: alarma](img/10-proba-alarma.png)

## 5. PA-OT: administrazio-ekipotik sarbidea

PA-OT-n arau bat gehitu dugu, administrazio-ekipotik OpenPLC eta Node-RED web interfazeetara sartzeko. Beste inork ezin du sartu.

| Eremua | Balioa |
|---|---|
| Izena | `IT-admin-OT-web` |
| Iturria | U1-IT zona, `192.168.20.10` |
| Helmuga | U1-OT zona, `192.168.30.10` |
| Zerbitzuak | `OpenPLC-web` (TCP 8080), `NodeRED-web` (TCP 1880) |
| Ekintza | Allow |

Modbus ataka (502) ez dago irekita. Node-RED-ek makina barruan erabiltzen du bakarrik.

![PA-OT araua](img/11-pa-ot-araua.png)

### MSS clamping

Isard-eko makinek 1946ko MTU-a dute eta suebakiek 1500ekoa. Pakete handiak galtzen ziren, eta web orriak ez ziren kargatzen. Makina bakoitzean MTU-a eskuz aldatu beharrean, PA-OT-ren interfazeetan **Adjust TCP MSS** gaitu dugu (ethernet1/1, ethernet1/2 eta ethernet1/3). Horrela suebakiak berak mugatzen du TCP paketeen tamaina, eta ez dago ezer aldatu beharrik bezero bakoitzean. Tunelaren interfazean MTU-a 1400ean jarri dugu, IPsec-en gain-kargarako lekua uzteko.

## 6. Administrazio-ekipoa (U1-admin)

OT sareetara sartzeko hiru aldaketa egin behar izan ditugu administrazio-ekipoan.

### Ibilbide iraunkorrak

Administrazio-ekipoa eta PA-OT sare berean daude. Ibilbiderik gabe, trafikoa PA-IT-tik joaten zen, eta erantzuna zuzenean PA-OT-tik itzultzen zen. PA-IT-k konexioaren erdia bakarrik ikusten zuenez, moztu egiten zuen. Ibilbide hauekin joan-etorriak bide beretik egiten dira:

```cmd
route -p add 192.168.30.0 mask 255.255.255.0 192.168.20.254
route -p add 192.168.40.0 mask 255.255.255.0 192.168.20.254
```

### MTU

PLC-aren makinan bezala, MTU-a 1500ean jarri dugu:

```cmd
netsh interface ipv4 set subinterface "Ethernet 3" mtu=1500 store=persistent
```

### Chrome eguneratzea

Chrome 87 bertsioa zegoen, eta Node-RED 5-en editoreak ez du funtzionatzen bertsio horrekin. Chrome eguneratzeko, PA-IT-ren Interneterako arauan `google-base` aplikazioa gehitu dugu.
