# OT aldeko erasoa

Erasotzaile bat OT sarean bertan (U1-OT) jarri dugu eta PLC-a Modbus bidez eraso dugu. Helburua: segmentazioaren mugak erakustea eta Modbus-ek segurtasunik ez duela egiaztatzea.

## Eraso-eszenarioa

Erasotzailea OT sarean dago, ez IT-n. Honek konprometitutako gailu bat edo barneko eraso bat irudikatzen du: segmentazioak kanpotik babesten gaitu, baina ez barnetik.

| Makina | Sarea | IP |
|---|---|---|
| Erasotzailea (Kali) | U1-OT | 192.168.30.50 |
| PLC (OpenPLC) | U1-OT | 192.168.30.10 |

PLC-a eta erasotzailea sare berean daude, beraz haien arteko trafikoa ez da suebakitik pasatzen.

## 1. Zerbitzua aurkitu

`nmap`-ekin Modbus ataka (502) irekita dagoela egiaztatu dugu.

![nmap 502 irekita](img/01-nmap-502.png)

![modbus-discover](img/02-modbus-discover.png)

## 2. Egoera irakurri (errekonozimendua)

Metasploit-eko `auxiliary/scanner/scada/modbusclient` moduluarekin coil guztiak irakurri ditugu. Hasieran dena 0 dago (motorra geldirik).

![HMI hasierako egoera](img/03-hmi-hasiera.png)

![coilak irakurri](img/04-coilak-irakurri.png)

Coil-en esanahia:

| Coil | Aldagaia |
|---|---|
| 0 | hasi |
| 1 | gelditu |
| 2 | motorra |
| 3 | sentsorea |
| 4 | alarma |
| 5 | berrezarri |

## 3. Motorra baimenik gabe piztu

Coil 0 (hasi) 1 balioarekin idatzi dugu. Inork botoia sakatu gabe, motorra martxan jarri da.

![motorra piztu](img/05-motorra-piztu.png)

![HMI motorra martxan](img/06-hmi-martxan.png)

Coil 2 (motorra) irakurrita egiaztatu dugu: [1], hau da, piztuta.

## 4. Produkzio faltsua eta linea gelditu

Coil 3 (sentsorea) behin eta berriz 1 eta 0 idatziz, pieza faltsuak sortu ditugu: kontagailua igotzen joan da operadoreak ezer egin gabe.

![piezak faltsutu](img/07-piezak-faltsutu.png)

Mugara (10) iristean, alarma pizten da eta motorra gelditu egiten da. Beraz, erasotzaileak lineaz jabetu da: piztu, produkzio faltsua sortu eta gelditu.

## Ondorioak

- Modbus-ek ez du **autentifikaziorik**: 502 atakara iristen den edonork PLC-a kontrola dezake.
- Segmentazioak kanpotik babesten gaitu (IT-tik 502 blokeatuta dago, konektibitate proban ikusita), baina **OT barruan ez**: HMI eta PLC sare berean daude.
- Erasotzaileak makineria fisikoa kontrola dezake: motorrak piztu, produkzioa faltsutu, linea gelditu. Industria-ingurune batean kalte fisikoa eragin lezake.

## Nola saihestu

**1. Segmentazioa (dagoeneko eginda).** PA-OT-k OT-tik kanpoko Modbus trafikoa blokeatzen du. Arriskua OT segmentura iristea da, beraz sarbidea OT-ra oso mugatuta egon behar da.

**2. Modbus-en mugak konpentsatu.** Modbus-ek ez du osotasunik ez autentifikaziorik. Neurriak:
- PLC-arekin 502 bidez HMI-ak bakarrik hitz egin dezala, firewall-arau zorrotzekin edo mikrosegmentazioarekin.
- 502 trafiko arraroa monitorizatu (idazketa ustekabekoak), IDS edo SIEM batekin (Snort / Splunk).

**3. Urruneko sarbide segurua.** PLC-a inoiz ez ireki IT-ra edo Internetera zuzenean. Eredu seguruak **jump host** (bastioi) bat erabiltzen du DMZ-OT-n: teknikaria hara konektatzen da lehenik, eta handik bakarrik OT-ra, autentifikazioa eta erregistroa gehituta.
