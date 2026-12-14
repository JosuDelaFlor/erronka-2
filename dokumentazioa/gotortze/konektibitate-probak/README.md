# Konektibitate probak

Segmentazioa ondo dagoela egiaztatzeko probak. Kasu bakoitzean zehazten da zer espero den (baimendu edo blokeatu), eta gero probatu egiten da benetan hala gertatzen den. Blokeatu behar dena blokeatuta dagoela ere probatzen da, ez bakarrik baimendutakoa.

## Nola probatu

- **Konexio-proba**: `ping <IP>` (erantzuten badu, iristen da) edo web zerbitzuetan nabigatzailean `https://<IP>` ireki (kargatzen bada, baimenduta dago).
- **Windows-etik ataka zehatz bat**: `Test-NetConnection -ComputerName <IP> -Port <ataka>` (`TcpTestSucceeded: True` = konexioa dago).
- **Linux-etik**: `nc -zv <IP> <ataka>`.

Emaitza ✓ da espero zena gertatzen bada: baimendua konektatzen bada, edo blokeatua ezin bada konektatu.

## 1. Internetera irteera

| Nondik | Nora | Ataka | Espero | Emaitza |
|---|---|---|---|---|
| BEZEROAK (110) | Internet (8.8.8.8) | 443 | Baimendu | ✓ |
| ZERBITZARIAK (111) | Internet | 443 | Baimendu | ✓ |
| SISTEMAK (112) | Internet | 443 | Baimendu | ✓ |
| Q (113) | Internet | edozein | Blokeatu | ✓ |
| U1-OT (30) | Internet | edozein | Blokeatu | ✓ |

## 2. DMZ isolamendua

| Nondik | Nora | Ataka | Espero | Emaitza |
|---|---|---|---|---|
| EN-Web (50.10) | AD (111.10) | edozein | Blokeatu | ✓ |
| EN-Web (50.10) | SISTEMAK (112) | edozein | Blokeatu | ✓ |
| EN-backup (111.60) | EN-Web (50.10) | 22 | Baimendu | ✓ |
| Kanpoa / WAN | EN-Web (50.10) | 443 | Baimendu (DNAT) | ✓ |

## 3. Erabiltzaileak eta sistemak

| Nondik | Nora | Ataka | Espero | Emaitza |
|---|---|---|---|---|
| BEZEROAK (110) | AD (111.10) | 389 / 445 / 88 | Baimendu | ✓ |
| BEZEROAK (110) | SISTEMAK (112) | edozein | Blokeatu | ✓ |
| BEZEROAK (110) | pfSense WebGUI (112.1) | 443 | Blokeatu | ✓ |
| SISTEMAK (112) | pfSense WebGUI (112.1) | 443 | Baimendu | ✓ |
| SISTEMAK (112) | MikroTik (112.2) | 443 / 22 | Baimendu | ✓ |
| SISTEMAK (112) | EN-CertServ (111.20) | 22 | Baimendu | ✓ |
| Q (113) | ZERBITZARIAK (111) | edozein | Blokeatu | ✓ |
| Q (113) | BEZEROAK (110) | edozein | Blokeatu | ✓ |

## 4. Zerbitzari publikoa

| Nondik | Nora | Ataka | Espero | Emaitza |
|---|---|---|---|---|
| BEZEROAK (110) | www.talde1.lan (50.10) | 443 | Baimendu | ✓ |
| SISTEMAK (112) | www.talde1.lan (50.10) | 443 | Baimendu | ✓ |

## 5. Egoitzen arteko VPNa

| Nondik | Nora | Ataka | Espero | Emaitza |
|---|---|---|---|---|
| EN SISTEMAK (112) | U1-IT DC (20.20) | edozein | Baimendu | ✓ |
| U1-admin (20.10) | EN AD (111.10) | edozein | Baimendu | ✓ |
| U1-admin (20.10) | EN-CertServ (111.20) | 22 | Baimendu | ✓ |

## 6. PA-OT eta OT

| Nondik | Nora | Ataka | Espero | Emaitza |
|---|---|---|---|---|
| U1-admin (20.10) | OpenPLC (30.10) | 8080 | Baimendu | ✓ |
| U1-admin (20.10) | Node-RED (30.10) | 1880 | Baimendu | ✓ |
| U1-IT beste ekipo bat | OpenPLC (30.10) | 8080 | Blokeatu (admin bakarrik) | ✓ araua |
| U1-admin (20.10) | PLC Modbus (30.10) | 502 | Blokeatu | ✓ araua |
| U1-OT (30) | U1-IT (20) | edozein | Blokeatu (hasiera OT-tik) | ✓ araua |

## Oharrak

- Proba guztiak pasatu dira: baimendutakoak konektatzen dira eta blokeatutakoak ez.
- "✓ araua" markatutako kasuak suebakiaren arauengatik blokeatuta daude (ez dago araurik baimentzen duena). Modbus (502) ataka OT aldeko erasoan egiaztatzen da zehatz: OT saretik barrutik funtzionatzen du, baina IT-tik ezin da iritsi.
