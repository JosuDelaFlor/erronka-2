# Konfigurazioen segurtasun kopiak

Gailu guztien konfigurazioen segurtasun kopiak gordetzen dira, hondatuz gero berreskuratu ahal izateko. Kopiak zerbitzari dedikatu batean daude, ez GitHub-en, konfigurazioek pasahitzak eta sekretuak dituztelako eta ez direlako gure saretik atera behar.

## Biltegia: EN-backup

`EN-backup` zerbitzaria (`192.168.111.60`, ZERBITZARIAK sarea) kopia guztien biltegia da. EN-CertServ-en klon batetik sortu dugu, eta CA-ren material guztia kendu diogu (ez baitagokio backup zerbitzari bati).

Kopiak `/srv/backups` azpian daude, gailu bakoitzak bere karpeta duelarik:

```
/srv/backups/
  pfsense/
  mikrotik/
  pa-it/
  pa-ot/
  en-certserv/
  en-web/
  u1-ot-plc/
```

### Bertsio kontrola

Fitxategi bakoitzak data du izenean (adibidez `pfsense-2026-12-14.xml`). Horrela kopia bakoitza bertsio bat da, eta aurrekoak gorde egiten dira. Kopia berri bakoitza karpeta berean metatzen da.

### `bckup` erabiltzailea

Gailuek `bckup` erabiltzaileaz igotzen dituzte fitxategiak. Erabiltzaile hori oso mugatua da:

- SFTP bidez bakarrik (ez du shell-ik, `/usr/sbin/nologin`).
- `/srv/backups`-en barruan giltzaperatuta dago (chroot). Ezin du sistemaren beste ezer ikusi.
- Ezin du idatzi giltzaperatzearen erroan, bakoitzak bere karpetan baizik.

![bckup SFTP giltzaperatuta](img/01-bckup-sftp.png)

## Gailu bakoitzaren metodoa

### Linux zerbitzariak (automatikoak)

**EN-CertServ**: script batek bere konfigurazioak (sshd, netplan, CA-ren konfigurazioa) `tar`-rekin paketatzen ditu eta SFTP bidez igotzen ditu, gako batekin (pasahitzik gabe). CA-ren gako pribatuak ez dira sartzen (`--exclude=private`). `cron` batek astero exekutatzen du.

![CertServ cron](img/02-certserv-cron.png)

![CertServ kopia igota](img/03-certserv-kopia.png)

**EN-Web**: DMZ-n dago, eta DMZ-tik barneko sarera ezin da konexiorik hasi. Horregatik, hemen alderantziz egiten da: **EN-backup-ek EN-Web-etik tiratzen du** (pull), ez EN-Web-ek bultzatu. Horrela konexioa barnetik DMZ-ra doa (baimendutako norabidea), eta DMZ-k ez du inoiz barrurako konexiorik hasten.

Gainera, EN-Web-eko gakoa komando bakar bati lotuta dago (`command="tar ..."`), beraz gako horrekin ezin da beste ezer egin, konfigurazioaren kopia atera baino. pfSense-n arau bat dago, `192.168.111.60` → `192.168.50.10` (SSH), hori ahalbidetzeko.

![EN-Web pull kopia](img/04-enweb-pull.png)

![pfSense araua (barnetik DMZ-ra)](img/05-pfsense-araua.png)

### Sare-gailuak (eskuzkoak)

pfSense, MikroTik eta bi Palo Alto-en konfigurazioa eskuz esportatzen da administrazio-ekipotik, eta SFTP bidez `bckup`-ekin igotzen da dagokion karpetara.

- **pfSense**: Diagnostics → Backup & Restore → Download configuration as XML (zifratuta).
- **PA-IT eta PA-OT**: Device → Setup → Operations → Export named configuration snapshot → `running-config.xml`.
- **MikroTik**: `/export file=mikrotik-<data>` eta fitxategia deskargatu.

![Kopiak igota](img/06-kopiak-igota.png)

## Berreskuratzea

- **Linux**: `tar xzf <fitxategia>` eta konfigurazio fitxategiak dagokien lekuan jarri.
- **pfSense**: Diagnostics → Backup & Restore → Restore, XML-a igota.
- **Palo Alto**: Device → Setup → Operations → Import named configuration snapshot, eta gero Load eta Commit.
- **MikroTik**: `/import file=<fitxategia>.rsc`.

## Hobekuntzak

- Kopiak zerbitzari dedikatu batean daude, ez kode-biltegian, sekretuak babesteko.
- `bckup` erabiltzailea SFTP-ra eta bere karpetara mugatuta dago.
- Linux zerbitzarietan prozesua automatizatuta dago (`cron`).
- DMZ-ko zerbitzaria pull bidez kopiatzen da, segmentazioa hautsi gabe.
- Gako pribatuak ez dira kopietan sartzen.
- Eskuzko kopiak egin ondoren, aldaketa garrantzitsu baten ostean eskuz ere exekuta daitezke, astero itxaron gabe.
