# SIEM Azpiegituraren Deskribapena: Splunk Enterprise eta Alerta Sistema

Dokumentu honek azpiegituran ezarrita dagoen monitorizazio- eta segurtasun-sistemaren (SIEM) ikuspegi orokorra eskaintzen du. Helburua zerbitzarietan gertatzen diren gertaera garrantzitsuak leku bakar batean zentralizatzea, aztertzea eta gorabeheren aurrean alerta automatikoak sortzea da.

## 1. Zer dago ezarrita? (Ikuspegi Orokorra)

Azpiegitura **bezero-zerbitzari** arkitektura batean oinarritzen da, bi osagai nagusirekin:

* **Splunk Enterprise (SIEM Zentrala):** Sare lokaleko zerbitzari nagusi batean dago kokatuta. Azpiegituraren "garuna" da: gainerako zerbitzarietatik datozen erregistroak (log-ak) jasotzen ditu, biltegiratzen ditu, bilaketak egiteko aukera ematen du eta etengabe aztertzen ditu anomaliak edo erroreak detektatzeko.

* **Splunk Universal Forwarder (Agenteak):** Monitorizatutako Linux zerbitzari bakoitzean instalatuta dauden agente arinak dira. Zerbitzari horien baliabideak ia kontsumitu gabe, sistemako eta zerbitzuetako erregistro-fitxategiak irakurtzen dituzte eta denbora errealean SIEM zentralera bidaltzen dituzte.

## 2. Zer monitorizatzen da?

Gaur egun, bezero-zerbitzarietatik lau informazio-iturri nagusi biltzen dira Splunk zerbitzarira:

### 2.1. Sarbide-kontrola eta Autentifikazioa

Sistemako autentifikazio-erregistroak monitorizatzen dira. Horri esker, badakigu noiz eta nondik saiatzen den norbait zerbitzarietara sartzen (SSH bidez edo administratzaile-baimenak eskatuz), bai sarbide zuzenak, bai pasahitz okerrengatik huts egindako saiakerak.

### 2.2. Softwarearen eta Sistemaren Aldaketak

Pakete-kudeatzailearen (`apt` / `dpkg`) historia kontrolatzen da. Honek zerbitzarietan egiten den edozein aldaketaren auditoria osoa eskaintzen du: zein programa instalatu den, zein eguneratu den edo zein desinstalatu den.

### 2.3. Docker Edukiontzien Egoera eta Erroreak

Zerbitzarietan exekutatzen diren Docker edukiontzi guztien irteera-erregistroak zentralizatzen dira. Honek edukiontzien funtzionamendu arrunta ikusteaz gain, aplikazioek sortzen dituzten errore-mezu kritikoak (`stderr`) berehala atzematea ahalbidetzen du, edukiontzi bakoitza bereiziz.

### 2.4. Web Zerbitzaria (Apache)

Webgunea ostatatzen duen zerbitzarian, Apache web zerbitzariaren sarbide- eta errore-erregistroak monitorizatzen dira. Horri esker, web trafikoaren jarraipena egiteaz gain, zerbitzuaren barne-egoera eta konfigurazio-aldaketak kontrolatzen dira.

## 3. Nola funtzionatzen dute Alerta Automatikoek?

Datuak biltzeaz gain, Splunk konfiguratu da informazio hori modu aktiboan aztertzeko eta administratzaileari abisuak emateko (*Triggered Alerts* panelean):

* **Indar Gordinaren (Brute-Force) Detekzioa:** Sistema adi dago norbaitek zerbitzari batean saioa hasteko pasahitza behin eta berriz huts egiten badu. Muga jakin bat gainditzean, alertak erasotzailearen IP helbidea eta erasotako zerbitzaria identifikatzen ditu.

* **Software Aldaketen Kontrol-alerta:** Zerbitzari batean software berria instalatzen edo kentzen den bakoitzean, sistemak abisu bat sortzen du aldaketa horren berri emateko eta baimendu gabeko aldaketak saihesteko.

* **Edukiontzien Hutsegiteen Alerta:** Docker edukiontzi batek errore bat sortzen duenean edo ustekabean gelditzen denean, alerta automatikoki aktibatzen da, arazoa zein zerbitzaritan eta zein edukiontzitan gertatu den zehaztuz.

* **Apache Zerbitzuaren Berkarga (*Reload*) Alerta:** Webgunea ostatatzen duen zerbitzarian Apache zerbitzua berkargatzen den bakoitzean, sistemak abisu automatiko bat sortzen du. Horrek aukera ematen du web zerbitzariaren konfigurazio-berritzeak edo ustekabeko berkargak denbora errealean kontrolatzeko.

## 4. Sistemak ematen dituen onurak

* **Zentralizazioa:** Ez da beharrezkoa zerbitzari bakoitzera banan-banan konektatzea zer gertatzen ari den ikusteko; informazio guztia web interfaze bakar batean dago.

* **Erreakzio-denbora azkarra:** Alerta automatikoei esker, segurtasun-erasoak edo zerbitzuen erorketak minutu gutxitan (edo denbora errealean) detektatzen dira.

* **Trazabilitatea eta Auditoria:** Sisteman egiten diren aldaketa, zerbitzu-berkarga eta sarbide guztien erregistro historikoa gordetzen da, gorabeherak ikertzeko ezinbestekoa dena.