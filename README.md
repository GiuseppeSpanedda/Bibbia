# Bibbia CEI 2008 per Android

App personale in italiano, versione 1.5, per Android 8 o successivi. La lettura e le voci installate funzionano senza account e senza connessione. L’ascolto prosegue anche con lo schermo spento.

Il repository pubblico contiene il codice dell’app e gli strumenti di preparazione. Il PDF, il testo estratto, i modelli, gli audio e l’APK restano locali. Per compilare dal repository leggi [Per ricompilare](#per-ricompilare).

## Installazione

1. Copia **Bibbia-CEI-2008-v1.5-arm64-v8a.apk** sul telefono, per esempio tramite USB. Il file per ARM64 pesa circa 134 MB. Per dispositivi ARM a 32 bit usa la variante armeabi-v7a. Aprilo dall’app File. Se hai già l’app, scegli **Aggiorna** senza disinstallare la versione precedente.
2. Se Android lo chiede, consenti a File di installare questa app. Puoi togliere il permesso subito dopo.
3. Premi **Installa** e poi **Apri**. Il testo e il PDF sono già inclusi.
4. Per provare l’ascolto premi **Ascolta**. Puoi cambiare narratore dall’icona delle onde sonore o da **Aa → Voci e ritmo**.

## Leggere e studiare

- Scorri dall’alto verso il basso nel testo per passare da un libro al successivo. Alla riapertura ritrovi il punto di lettura.
- Tocca il titolo in alto per scegliere il capitolo. **Indice** apre i libri dei due Testamenti. **Leggi** riporta all’inizio del capitolo corrente.
- Con **Aa** scegli la dimensione da 15 a 39 sp, il carattere classico o moderno e lo sfondo avorio, seppia o notte.
- In **Cerca** puoi digitare una frase, una parola come “misericordia” oppure un riferimento come “Giovanni 3,16”, “Salmo 23” o “1 Corinzi 13”. Usa i nomi dell’indice. La ricerca del testo ignora accenti e maiuscole e opera all’interno del singolo versetto.
- Tocca un versetto per evidenziarlo, salvarlo, copiarlo, ascoltarlo o leggere la pagina del PDF da cui comincia. Per una riflessione scrivi nel campo e premi **Salva nota**. Per cancellarla svuota il campo e salva. **Diario** raccoglie segnalibri, colori e note. Tocca una voce e poi **Leggi nel capitolo** per tornare al passo.
- Nel PDF, usa le frecce per cambiare pagina e i tasti più e meno per lo zoom. Qui trovi anche note, varianti, titoli e impaginazione della fonte.

**I dati personali restano nell’app sul telefono.** Disinstallare l’app o cancellare i dati elimina diario e preferenze. Non ci sono sincronizzazione, recupero online o esportazione. Per un aggiornamento conserva l’installazione e usa un APK con la stessa firma.

## Ascolto offline

### Usare il telefono come un audiolibro

1. Premi **Ascolta** oppure tocca il versetto desiderato e scegli **Ascolta da qui**. La lettura prosegue in ordine, anche fra capitoli e libri.
2. Puoi cambiare app o spegnere lo schermo. Riaccendilo e usa **Pausa**, **Riprendi** o le frecce sulla schermata di blocco. Le frecce cambiano versetto. Android mostra il riferimento del passo. Se i pulsanti sono nascosti, verifica le impostazioni del telefono per il lettore multimediale nella schermata di blocco.
3. Riaprendo l’app ritrovi il versetto in ascolto. Per terminare premi la **X** sul lettore. Se stacchi le cuffie o un’altra app prende il controllo dell’audio, la lettura può andare in pausa. Premi **Riprendi** per continuare.

Durante l’ascolto il servizio audio mantiene attivo il processore a schermo spento. La pausa rilascia questo blocco. Se Android termina l’app, potrai rilanciare l’ascolto dal versetto salvato. Il punto esatto all’interno del versetto è temporaneo.

### Due narratori inclusi e dodici facoltativi

Nicola e Sara sono già installati. Puoi provare tutte le altre voci senza installare nulla. I modelli opzionali sono nei due file della cartella **Consegna/Pacchetti** sul PC.

- **Classiche.bin** occupa 145 MB e comprende le voci da 1 a 10.
- **Giovanni-Anna.bin** occupa 424 MB e comprende Giovanni e Anna.

Copia solo il file che ti interessa in Download sul telefono. In **Aa → Voci e ritmo** premi **Importa** accanto al gruppo, poi **Scegli file**. Seleziona il file .bin. L’app ne verifica dimensioni e impronta SHA-256 prima di installarlo. Al termine conferma la voce desiderata. Per risparmiare spazio puoi cancellare la copia in Download dopo l’importazione, conservando il file sul PC.

Con **Rimuovi** puoi liberare lo spazio utilizzato dal gruppo. Se manca il pacchetto della voce usata prima dell’aggiornamento, l’app legge con Nicola fino all’importazione o alla scelta di un’altra voce.

### Scegliere una voce

1. Apri **Aa → Voci e ritmo → Narratori · 14**. In alto trovi le voci consigliate **Nicola** e **Sara**. Sotto puoi provare **Giovanni**, **Anna** e tutte le **Voci classiche** da 1 a 10, comprese le voci 5 e 10 dei provini.
2. Scegli lo stile **Naturale** (1×), **Calma** (0,9×, tono leggermente più basso e 450 ms di pausa aggiunta tra versetti) oppure **Meditativa** (0,75×, tono più basso e 900 ms di pausa).
3. Premi il triangolo a destra per confrontare i timbri con i primi due versetti del Salmo 23. Le anteprime sintetiche incluse sono già pronte e hanno una pausa interna fissa. Il testo del lettore viene invece sintetizzato al momento. Può suonare leggermente diverso.
4. Tocca il nome e conferma con il pulsante in basso, ad esempio **Usa Sara · Calma**. Chiudendo con la X conservi la scelta precedente. Una nuova installazione parte con Nicola in stile Calma. La voce scelta viene salvata.
5. Durante la lettura usa l’icona delle onde per cambiare narratore e il numero a sinistra per variare la velocità. La barra sottile sopra i comandi indica che il dispositivo sta preparando l’audio. La prima lettura può richiedere alcuni secondi. I brani lunghi vengono suddivisi e la cache conserva fino a 16 frammenti per un massimo di 8 MB.

La sintesi usa suggerimenti per gli accenti, per esempio “Dàvide”, e privilegia le pause alla punteggiatura. Il testo visualizzato e copiato rimane invariato. Le voci sintetiche possono ancora sbagliare accenti, pronunce o parole. Il tono può variare rispetto ai provini sul PC. Su telefoni con poca memoria o processori lenti sono possibili attese fra versetti. Se l’ascolto procede a scatti, prova le voci classiche o la scheda **Android**.

### Voci Android facoltative

La scheda **Android** elenca le voci italiane disponibili localmente nel motore del dispositivo. Per installarle una prima volta può servire la rete. Le voci installate restano disponibili a prescindere dai pacchetti Android.

1. Premi **Aa → Voci e ritmo**, scorri fino a **Gestisci le voci Android** e scegli **Apri sintesi vocale**.
2. Nelle impostazioni del motore tocca l’ingranaggio e cerca **Installa dati vocali**. Seleziona **Italiano (Italia)**, scarica e attendi il completamento. I nomi dei menu possono cambiare secondo il produttore.
3. Torna nella Bibbia. Attiva la modalità aereo e spegni il Wi-Fi per provare **Ascolta**. Per partire da un versetto preciso toccalo e scegli **Ascolta da qui**.
4. Il lettore evidenzia il versetto corrente. I pulsanti permettono di mettere in pausa, riprendere, cambiare velocità, passare al versetto successivo o precedente e chiudere con la X.

A seconda del motore, la ripresa può ripetere una parola o ricominciare il versetto. L’app non usa voci che dichiarano di aver bisogno della rete.

### Componenti vocali

Le voci sono sintetiche. L’app usa ONNX Runtime Android 1.23.2. I crediti e le licenze si trovano in **Aa → Licenze delle voci**.

- **Nicola e Sara** usano [Kokoro 82M di hexgrad](https://huggingface.co/hexgrad/Kokoro-82M), in [formato ONNX INT8](https://huggingface.co/onnx-community/Kokoro-82M-v1.0-ONNX), Apache 2.0. Il programma di preparazione usa eSpeak NG sul PC per convertire il testo in fonemi italiani.
- **Giovanni e Anna** usano [Pocket TTS di Kyutai](https://huggingface.co/kyutai/pocket-tts-without-voice-cloning) con il [modello italiano a 24 livelli convertito da stephvax](https://huggingface.co/stephvax/pocket-tts-onnx), [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). I profili predefiniti sono convertiti in FP16. Per l’origine dei campioni, consulta il [catalogo di Kyutai](https://github.com/kyutai-labs/pocket-tts).
- **Voci 1–10** usano [Supertonic 3 di Supertone](https://huggingface.co/Supertone/supertonic-3), nella [versione INT8 di sherpa-onnx](https://k2-fsa.github.io/sherpa/onnx/tts/all/Italian/supertonic-3-it.html). L’uso del modello è soggetto alla licenza Open RAIL-M e alle restrizioni dell’allegato A.

## Fonte e criteri editoriali

*La Sacra Bibbia*, versione ufficiale CEI 2008, Conferenza Episcopale Italiana. PDF personale attribuito a [Preghiamo.org](https://www.preghiamo.org/bibbia-download.php). L’indicazione sulla fonte è “Diffusione gratuita. Vietata la commercializzazione.” L’edizione con il testo incluso è destinata all’uso personale.

L’APK personale include il PDF di 1.715 pagine. Il testo scorrevole riproduce i 73 libri in ordine, con 74 voci nell’indice perché Ester ha una forma greca e una ebraica. Le due forme contano separatamente nei 1.338 capitoli. Le 35.727 righe comprendono il prologo del Siracide, l’introduzione alla Lettera di Geremia e 16 riferimenti tra parentesi quadre privi di testo. Questi ultimi sono visualizzati con un trattino e saltati durante l’ascolto.

La trascrizione ricompone le righe per versetto. Intestazioni, piè di pagina, lettere marginali degli acrostici, note critiche e numerazioni alternative dei Salmi restano consultabili nel PDF. Sono stati corretti alcuni glifi ambigui e ricostruiti alcuni confini di versetto. Le eccezioni sono nel codice di estrazione. L’ordine talvolta non progressivo e i salti della fonte, come Ester greco 9,29 e 9,31, sono conservati. La verifica è automatica e a campione. Per uno studio puntuale confronta la pagina originale, perché sono possibili refusi.

## Verifiche svolte

- Compilazione Gradle e verifica della firma APK con apksigner. Verifica della corrispondenza byte per byte di PDF e testo fra progetto e APK.
- Controlli automatici su riferimenti duplicati, ordine delle pagine, sequenza dei capitoli, 176 versetti del Salmo 119, passaggio di pagina in Genesi 1,26 e passi campione fino ad Apocalisse 22,21.
- Su emulatore Android Pixel 9, apertura e navigazione senza rete, caratteri fino a 39 sp, tema notte, ricerca per testo e riferimento, indice, diario e persistenza dopo riavvio, apertura e zoom del PDF.
- Verificata la guida quando manca la voce. Dopo il download della voce italiana di Google, controllati in modalità aereo con Wi-Fi spento l’avanzamento tramite il motore TTS, la pausa, la ripresa, la velocità, il passaggio da Genesi a Esodo e l’arresto alla fine dell’Apocalisse. La pronuncia e la qualità acustica non sono state valutate.
- Per la versione 1.2 sono stati verificati l’aggiornamento della build, le anteprime, la scelta della voce 10 dopo il riavvio, la generazione offline di passi della Genesi, la pausa, la ripresa e il cambio fra narratori integrati e Android. Il collaudo ha usato il Pixel 9 virtuale x86_64. I provini sono stati ascoltati a campione sul PC.

- Nella 1.3, sul Pixel virtuale in modalità aereo con Wi-Fi spento, verificati avanzamento a schermo spento con entrambe le sintesi, passaggio a un’altra app, pausa e ripresa dal blocco, cambio del versetto, arresto e riavvio. Il test Java ha verificato la conservazione di lettere e posizioni su 35.727 righe e i limiti di 52.913 segmenti. Provini di pronuncia ascoltati a campione sul PC.

- Nella 1.4 ho verificato la generazione delle quattro nuove voci sulla Genesi e sul Salmo 23, la selezione sul Pixel virtuale, la riproduzione in modalità aereo, la pausa dal blocco e la persistenza della scelta. Aggiornando dalla 1.3 sono rimasti il segnalibro di prova e la voce selezionata.

Nessuna prova su un telefono fisico, nessuna rilettura manuale integrale e nessuna prova di ascolto continuativo dell’intero volume.

## Per ricompilare

Il progetto Android nativo Java include il Gradle Wrapper 9.5.0. Configurazione provata su Windows con JDK 21, Android SDK 36 e Android Gradle Plugin 9.3.3. Apri la cartella in Android Studio o imposta ANDROID_HOME sulla cartella dell’SDK. Il primo avvio di Gradle potrebbe dover scaricare le dipendenze di compilazione.

### Preparare un clone del repository

Questo passaggio serve solo se parti dal codice pubblico. L’archivio privato dei sorgenti comprende già tutti gli elementi necessari. Usa la tua copia del PDF in `source/Bibbia_CEI_2008.pdf`. Il programma di estrazione dipende dall’impaginazione di questa precisa edizione e controlla che lo SHA-256 sia `d1ce24279cbc0a512a2efcf73e649ffd60fefb14672f92d0601c03dfb4583f0d`. La cartella `source/light` contiene le risorse della versione leggera.

Dalla radice del progetto, con Python 3.14 su Windows e con java e javac nel PATH, esegui questi comandi. Lo script estrae e verifica il testo in locale, scarica ONNX Runtime, i modelli e le licenze, verifica gli hash e genera i 14 esempi. I passaggi di preparazione richiedono la connessione per il primo download. Il testo non viene inviato ai fornitori delle voci.

```powershell
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install pymupdf==2.2 numpy==2.4.3 onnxruntime==1.32.0 espeakng-loader==0.2.4 tokenizers==0.22.2 safetensors==0.8.0 imageio-ffmpeg==0.8.2
.\.venv\Scripts\python.exe tools/prepare.py
```

Lo script prepara anche i pacchetti facoltativi in Consegna/Pacchetti. Per rigenerarli insieme a source/light dopo una modifica dei modelli, delle anteprime o dell’indice esegui `python tools/packs.py` nell’ambiente virtuale. Gradle genera un APK separato per ciascuna architettura.

### Compilazione e verifiche

Se modifichi il testo, il dizionario o i confini dei segmenti in Pronunciation.java, esegui nuovamente `python tools/italian.py` con l’ambiente virtuale attivo. L’indice fonetico locale deve corrispondere al testo e alle posizioni dei segmenti del lettore.

```powershell
.\gradlew.bat :app:assembleDebug
python tools/verify.py app/build/outputs/apk/debug/app-arm64-v8a-debug.apk
$src = "app/src/main/java/it/giuseppe/bibbia"
javac -encoding UTF-8 -d tmp/classes "$src/Bible.java" "$src/Pronunciation.java" tools/CheckPronunciation.java
java -cp tmp/classes it.giuseppe.bibbia.CheckPronunciation
```

L’APK debug usa una firma diversa e non aggiorna quello personale. Per produrre la release sul PC originale usa `.\gradlew.bat :app:assembleRelease`. La cartella privata **firma-locale** contiene la chiave e la password per firmare gli aggiornamenti. Conservala in una copia protetta separata dai sorgenti. Non condividerla. È esclusa dall’archivio ZIP. Senza questa cartella il progetto può creare una build debug o una release non firmata.

### Riproduzione facoltativa degli asset

Il testo e il panorama sono già pronti. Per ripetere l’estrazione dal PDF incluso con Python e PyMuPDF 2.2, dalla radice del progetto esegui i comandi seguenti.

```powershell
.\.venv\Scripts\python.exe tools/spans.py
.\.venv\Scripts\python.exe tools/extract.py
python tools/verify.py
python tools/ascolta.py
java "-Djava.awt.headless=true" tools/Paesaggio.java
```

Il file temporaneo tmp/check.txt elenca le transizioni numeriche da controllare, comprese le lettere nei riferimenti, le parentesi e le sequenze non progressive. Il disegno delle colline è generato localmente da tools/Paesaggio.java.
