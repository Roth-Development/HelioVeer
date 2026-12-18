<p align="center">
  <img src="../app/res/drawable-nodpi/ic_helioveer.png" alt="Logo HelioVeer" width="200">
</p>

# HelioVeer

Il tema delle mappe, al ritmo del sole. HelioVeer è un'app Android nativa che regola la preferenza giorno/notte di Maps in Android Auto rispetto ad alba e tramonto. Puoi usare la posizione del telefono o una città e impostare anticipi e ritardi indipendenti.

[Scarica l'ultima versione](https://github.com/MaskenNetwork/HelioVeer/releases/latest) · [English](../README.md) · [Privacy](../PRIVACY.md)

## Funzioni

* Calcolo di alba e tramonto sul telefono, senza API meteo.
* Due cursori indipendenti, da −120 a +120 minuti, con intervalli di 5 minuti.
* Anteprime della home in tempo reale, con sole, luna e cielo collegati ai cursori e confronto tra orario naturale e orario del cambio. Tocca l’orario naturale per ripristinarlo. La home si adatta all’altezza disponibile e resta scorrevole sugli schermi piccoli o con testo ingrandito.
* Ricerca mondiale tramite Open-Meteo, con dati GeoNames, oppure posizione del telefono.
* Catalogo GeoNames offline facoltativo, con i nomi italiani, inglesi e locali disponibili. Aggiorna un catalogo precedente per aggiungere i nomi alternativi. La città già salvata funziona senza rete anche senza scaricarlo.
* Interfaccia in italiano, inglese e tedesco (con supporto alle impostazioni lingua per app su Android 13+): tocca la bandiera nel menu per cambiare tra italiano, inglese e tedesco. La scelta viene salvata indipendentemente dalla lingua del telefono; il selettore è disponibile anche nella configurazione iniziale.
* Aspetto chiaro, scuro o secondo il telefono, indipendente dal tema Maps.
* Impostazioni conservate dopo riavvii e riprova dopo almeno 30 secondi per i tentativi interrotti.
* Nessun account HelioVeer, server dedicato, pubblicità o SDK di analisi.

## Come si usa

1. Installa l'[APK della versione 0.4.3](https://github.com/MaskenNetwork/HelioVeer/releases/download/v0.4.3/HelioVeer-0.4.3.apk).
2. Scegli una città o usa la posizione del telefono.
3. Regola i cursori per alba e tramonto e premi **Salva**.
4. Dal menu completa la configurazione: servizio di accessibilità e orari precisi. La posizione in background è facoltativa e serve per aggiornare gli orari durante i viaggi.
5. Attiva **Automazione**. Con Android Auto collegato e telefono sbloccato, HelioVeer apre le impostazioni Android Auto e cambia la preferenza giorno/notte.

Usa il telefono soltanto da fermo. L'app non sblocca il telefono, non accende lo schermo e non mostra popup sul display dell'auto. Se il telefono non è disponibile, il cambio rimane in attesa.

## Installazione

Serve **Android 9 o successivo**. L'automazione attuale riconosce le etichette delle impostazioni Android Auto in **italiano, inglese e tedesco**. La lingua scelta in HelioVeer non modifica quella del telefono. È una versione iniziale: il comportamento delle impostazioni Android Auto può variare tra versioni e dispositivi. Verifica il funzionamento da fermo con la tua combinazione telefono e autoradio.

Scarica l'APK dalla sezione **Assets** di [Releases](https://github.com/MaskenNetwork/HelioVeer/releases/latest) e consenti l'installazione dal browser o gestore file quando Android lo richiede. Insieme all'APK trovi il file `SHA256SUMS` per verificarne l'integrità.

Da Android 13 può essere necessario aprire **Informazioni app → menu → Consenti impostazioni con limitazioni** per abilitare il servizio di accessibilità. Leggi la [spiegazione di Android](https://support.google.com/android/answer/12623953?hl=it) e procedi soltanto se ritieni affidabile l'app.

Il pacchetto è `it.helioveer.app`, con nome visibile HelioVeer. L’aggiornamento dalla versione ufficiale 0.4.2 alla 0.4.3 conserva impostazioni e permessi. Le build di sviluppo locali hanno una firma differente.

## Compilazione

Servono Python 3.10+, JDK 17, Android SDK Platform 36 e Build Tools 36.0.0. Imposta `JAVA_HOME` e `ANDROID_HOME` secondo la tua installazione.

```bash
git clone https://github.com/MaskenNetwork/HelioVeer.git
cd HelioVeer
python scripts/check.py
python scripts/build.py --debug
```

L'APK di sviluppo si trova in `app/build/HelioVeer-0.4.3-debug.apk`. Non servono Gradle, Kotlin, framework web o pacchetti Python esterni. Per una release firmata con una propria chiave, consulta le [istruzioni complete](../README.md#4-build-a-signed-release).

## Crediti

* [Open-Meteo Geocoding](https://open-meteo.com/en/docs/geocoding-api): ricerca città online, con dati GeoNames. Si applicano le [condizioni del servizio](https://open-meteo.com/en/terms), indipendentemente dalla licenza del codice.
* [GeoNames](https://www.geonames.org/): dati geografici e catalogo offline facoltativo, con licenza [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Nessun catalogo è incorporato nell'APK.
* Android Geocoder: risoluzione del nome della posizione GPS tramite il fornitore del dispositivo. I dettagli sono nella [pagina Privacy](../PRIVACY.md).

HelioVeer è un progetto indipendente, non affiliato a Google, Android Auto, Google Maps, Open-Meteo o GeoNames.

## Contribuire

Puoi aprire una issue o proporre una pull request. Esegui `python scripts/check.py` prima di inviare modifiche. Rimuovi coordinate, identificativi del dispositivo, credenziali e dati privati da eventuali schermate o log condivisi.

## Supporta il progetto

Se l'app ti è utile, puoi [sostenere il progetto con una donazione](https://paypal.me/maskennetwork).

## Licenza

Il codice è distribuito con [licenza MIT](../LICENSE). Servizi, dati e marchi di terze parti conservano le proprie condizioni.
