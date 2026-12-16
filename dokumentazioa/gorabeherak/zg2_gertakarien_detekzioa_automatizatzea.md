# ZG2: Gertakarien Detekzioa Automatizatzea — Ugarteburu Torlojuak

Dokumentu honek **Ugarteburu Torlojuak** enpresaren azpiegituran ezarritako gertakarien detekzio automatizaturako sistema deskribatzen du. Sistemaren helburua iturri desberdinetako (IT, OT, sare-gailuak, zerbitzariak eta edukiontziak) erregistroak (log-ak) denbora errealean biltzea, korrelazionatzea eta eraso edo anomalia baten aurrean alerta automatikoak sortzea da, SGSIan definitutako CSIRT taldearen erreakzio-denbora minimizatzeko.

---

## 1. Arkitektura Orokorra eta Osagaiak

Detekzio-sistema **Splunk Enterprise** SIEM plataforma zentralizatuan oinarritzen da, bezero-zerbitzari eta Syslog arkitektura hibridoa erabiliz EN (egoitza nagusia) eta U1 (bigarren egoitza) sareak estaltzeko.

### 1.1. Osagai Nagusiak

| Osagaia | Kokapena / Sarea | Funtzioa |
|---|---|---|
| **Splunk Enterprise (SIEM Zentrala)** | EN — VLAN 112 (Sistemak) | Log-ak jaso, indexatu, aztertu, korrelazionatu eta alerta automatikoak exekutatzen dituen nukleo zentrala. |
| **Splunk Universal Forwarder** | Linux zerbitzariak, Web zerbitzaria (DMZ), Windows Server (AD / U1-WS) | Agente arinak. Zerbitzarietako fitxategi-erregistroak eta Windows Event Log-ak irakurri eta enkriptatuta (TLS) SIEMera bidaltzen dituzte. |
| **Syslog Hartzailea (UDP/TCP 514)** | Splunk Enterprise | Agenterik onartzen ez duten sare-gailuetatik (pfSense, Palo Alto IT/OT, MikroTik) log-ak zuzenean jasotzeko interfazea. |

### 1.2. Datuen Fluxu-Diagrama

```mermaid
flowchart LR
    subgraph Iturriak [Log Iturriak - EN eta U1]
        W[Windows AD / Event Logs]
        L[Linux Zerbitzariak & Docker]
        WEB[DMZ Web Zerbitzaria - Apache]
        FW[Firewallak - pfSense / Palo Alto]
        IPS[IDS/IPS - Suricata / Threat Logs]
    end

    subgraph Garraioa [Bilketa eta Garraioa]
        UF[Splunk Universal Forwarder]
        SYS[Syslog Protokoloa]
    end

    subgraph SIEM [Splunk Enterprise]
        IDX[Indexatzailea & Normalizazioa]
        COR[Korrelazio Motorra]
        ALT[Alerta Automatikoak]
    end

    W & L & WEB --> UF
    FW & IPS --> SYS
    UF & SYS --> IDX
    IDX --> COR
    COR --> ALT
```

---

## 2. Monitorizatutako Informazio-Iturriak

Errubrikako baldintzak betetzeko, azpiegiturako geruza guztietako informazio-iturri heterogeneoak integratu dira Splunk-en, indize desberdinetan sailkatuta (`index=os_linux`, `index=os_windows`, `index=network`, `index=web`, `index=docker`).

### 2.1. Sistema Eragileak eta Zerbitzariak (Endpoints)
* **Linux Zerbitzariak (`/var/log/auth.log`, `/var/log/dpkg.log`):**
  * SSH bidezko sarbide-saiakerak (arrakastatsuak eta huts egindakoak).
  * Pribilegioen eskalada (`sudo`, `su`).
  * Software-paketeen instalazioak, eguneraketak eta desinstalazioak (`apt`/`dpkg`).
* **Windows Server / Active Directory (`taldea1l.an`, `U1-WS`):**
  * Windows Security Event Log-ak (Event ID 4624, 4625, 4720, 4728, 4768): saio-hasierak, erabiltzaile berrien sorrera, administratzaile-taldeetako aldaketak eta Kerberos eskaerak.

### 2.2. Sare-Gailuak eta Perimetroko Segurtasuna (IT eta OT)
* **Firewallak (pfSense, PA-IT, PA-OT):**
  * Blokeatutako eta baimendutako trafiko-fluxuak (batez ere IT eta OT sareen arteko mugan eta DMZan).
  * Egoitzen arteko VPN tunelaren (EN ↔ U1) egoera-aldaketak eta konexio-erroreak.
* **IDS/IPS (Suricata pfSense-n eta Palo Alto Threat Logs):**
  * Sareko erasoen sinadurak (portu-eskaneatzeak, exploit saiakerak, C2 trafikoa).

### 2.3. Aplikazioak eta Zerbitzu Kritikoak
* **Web Zerbitzaria (Apache — DMZ `192.168.50.0/24`):**
  * `access.log` eta `error.log`: HTTP eskaerak, egoera-kodeak (401, 403, 404, 500), eta zerbitzuaren berkarga-gertaerak (*reload*).
* **Docker Edukiontziak:**
  * Edukiontzi guztien irteera estandarra (`stdout`) eta errore-irteera (`stderr`), aplikazioen erorketak edo ustekabeko berrabiarazteak atzemateko.

---

## 3. Detekzio-Arauak eta Alerta Automatikoen Katalogoa

Splunk-en **SPL (Search Processing Language)** kontsulta programatuak konfiguratu dira informazioa denbora errealean aztertzeko eta korrelazionatzeko. Alerta bakoitzak SGSIko larritasun-maila bat (K1–K4) du esleituta.

### 3.1. Indar Gordinaren (Brute-Force) Detekzioa (SSH / AD)
* **Helburua:** Pasahitzak asmatzeko saiakera masiboak detektatzea bai Linux zerbitzarietan bai Active Directory-n.
* **Logika / SPL kontsulta:**
  ```spl
  (index=os_linux "Failed password") OR (index=os_windows EventCode=4625)
  | stats count by src_ip, host, user
  | where count >= 5
  ```
* **Parametroak:** 5 minutuko leihoan 5 saiakera oker baino gehiago IP beretik.
* **Larritasuna:** **K3 – Ertaina** (K2ra igotzen da erabiltzailea administratzailea bada).

### 3.2. IT Saretik OT Sarera Baimendu Gabeko Sarbide-Saiakera (Mugimendu Laterala)
* **Helburua:** SGSIko **R3 arriskua** kontrolatzea; PA-OT firewallean blokeatutako IT sareko trafikoa detektatzea.
* **Logika / SPL kontsulta:**
  ```spl
  index=network host="PA-OT" action="deny" src_ip="192.168.20.0/24" OR src_ip="10.0.0.0/8"
  | stats count by src_ip, dest_ip, dest_port
  | where count >= 3
  ```
* **Parametroak:** Denbora errealean, 3 blokeo jarraian OT azpisarerantz.
* **Larritasuna:** **K1 – Kritikoa** (ekoizpen-sarea babesteko).

### 3.3. Web Erasoen Detekzioa (SQLi / XSS / Eskaneatzeak DMZan)
* **Helburua:** SGSIko **R4 arriskua** mitigatzea; DMZko web zerbitzariaren aurkako eraso-patroiak identifikatzea.
* **Logika / SPL kontsulta:**
  ```spl
  index=web (uri_query="*UNION*SELECT*" OR uri_query="*<script>*" OR status=403 OR status=500)
  | stats count by src_ip, uri_path, status
  | where count >= 10
  ```
* **Parametroak:** 2 minututan 10 eskaera susmagarri edo errore-kode baino gehiago.
* **Larritasuna:** **K2 – Altua**.

### 3.4. Sistema- eta Zerbitzu-Aldaketa Kritikoak (Softwarea eta Apache)
* **Helburua:** Zerbitzarietan baimendu gabeko software-instalazioak edo web zerbitzariaren ustekabeko berkargak detektatzea.
* **Logika / SPL kontsulta:**
  ```spl
  (index=os_linux sourcetype="dpkg" ("install " OR "remove ")) OR (index=web "SIGUSR1" OR "graceful restart")
  | table _time, host, sourcetype, _raw
  ```
* **Parametroak:** Berehalako alerta aldaketa gertatzen den unean.
* **Larritasuna:** **K3 – Ertaina**.

### 3.5. Pribilegioen Eskalada eta Kontu Kritikoen Aldaketak (AD)
* **Helburua:** Erasotzaile batek domeinuko administratzaile-baimenak lortzen dituenean berehala ohartaraztea (SGSIko **R6 arriskua**).
* **Logika / SPL kontsulta:**
  ```spl
  index=os_windows (EventCode=4728 OR EventCode=4732) Group_Name="*Administrators*"
  | table _time, host, SubjectUserName, MemberName, Group_Name
  ```
* **Parametroak:** Berehalako alerta gertaera bakar batekin.
* **Larritasuna:** **K1 – Kritikoa**.

### 3.6. Docker Edukiontzien Hutsegiteak eta VPN Tunelaren Erorketa
* **Helburua:** Zerbitzuen erabilgarritasuna bermatzea (SGSIko **R5 eta R8 arriskuak**).
* **Logika / SPL kontsulta:**
  ```spl
  (index=docker stream="stderr" ("error" OR "fatal" OR "exited")) OR (index=network "VPN" ("down" OR "tunnel-down"))
  | stats count by host, container_name, _raw
  ```
* **Parametroak:** 1 minutuko tartean errorea edo tunelaren erorketa detektatzean.
* **Larritasuna:** **K2 – Altua**.

---

## 4. Alerten Kudeaketa eta Ekintza Automatikoak

Alerta bat aktibatzen denean (*Triggered Alerts*), Splunk-ek SGSIko **3. ataleko (Komunikazio-plana)** eskalatze-matrizea jarraitzen du automatikoki:

1. **Erregistroa eta Panelean Bistaratzea:** Alerta guztiak Splunk-eko *Triggered Alerts* eta SOC aginte-panelean (Dashboard) gordetzen dira kronologikoki, ebidentzia forentse gisa erabiltzeko.
2. **Posta Elektronikoko Jakinarazpena (SMTP):**
   * **K3/K4 alertak:** Ticket-sistemara eta sistema-administratzaileen postara bidaltzen dira.
   * **K1/K2 alertak:** Berehalako posta bidaltzen zaie CSIRT taldeari eta Gorabeheren Koordinatzaileari, erasotzailearen IPa, kaltetutako aktiboa eta dagokion *Playbook*-erako esteka txertatuta.
3. **Euste-ekintza Automatikoak (Active Response):** K1 mailako alertetan (adibidez, indar gordina edo OT sarera mugimendu laterala), script bidezko integrazioak erasotzailearen IP helbidea pfSense edo Palo Alto firewallean blokeatzeko aukera prestatuta dago.

---

## 5. Laburpen-Taula: SGSIarekiko Trazabilitatea

| Detekzio-araua | Log Iturria | Lotutako SGSI Arriskua | Larritasuna | Erantzun-denbora (SLA) |
|---|---|---|---|---|
| Indar gordina (SSH/AD) | Linux `auth.log`, Windows Event Log | R2 (Kredentzialen lapurreta) | K3 / K2 | < 4 ordu |
| IT → OT trafiko blokeatua | Palo Alto (PA-OT) Syslog | R3 (Mugimendu laterala OT-ra) | K1 | < 1 ordu |
| SQLi / XSS / Web erasoak | Apache `access.log` / Suricata | R4 (DMZ web ustiapena) | K2 | < 4 ordu |
| Software / Apache aldaketak | Linux `dpkg.log`, Apache `error.log` | R6 (Barne mehatxua / aldaketak) | K3 | < 24 ordu |
| Admin taldeko aldaketak | Windows AD Event Log (4728/4732) | R1 / R6 (Pribilegio eskalada) | K1 | < 1 ordu |
| VPN / Docker erorketak | pfSense/PA Syslog, Docker logs | R5 / R8 (Zerbitzu etena) | K2 | < 4 ordu |