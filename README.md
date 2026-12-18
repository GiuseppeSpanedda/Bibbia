# Bibbia CEI 2008 per Android

App personale in italiano, versione 1.7, per Android 8 o successivi. La lettura e le voci installate funzionano senza account e senza connessione. L’ascolto prosegue anche con lo schermo spento.

Il repository pubblico contiene il codice dell’app e gli strumenti di preparazione. Il PDF, il testo estratto, i modelli, gli audio e l’APK restano locali. Per compilare dal repository leggi [Per ricompilare](#per-ricompilare).

## Installazione

1. Copia **Bibbia-CEI-2008-v1.7-arm64-v8a.apk** sul telefono, per esempio tramite USB. Il file per ARM64 pesa circa 278 MB. Per dispositivi ARM a 32 bit usa la variante armeabi-v7a. Aprilo dall’app File. Se hai già l’app, scegli **Aggiorna** senza disinstallare la versione precedente.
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

## Assistente per lo studio

Tocca un versetto e scegli **Spiega il versetto · AI**. La guida di base è già inclusa. Mostra il testo CEI, la pagina del PDF, i versetti vicini e una nota sul passo, un tema o una breve introduzione al libro. Le note sono materiale di studio redatto per l’app e non costituiscono un commento ufficiale della CEI. I rimandi «Parole in comune» si basano sulla somiglianza lessicale e non implicano un legame teologico. I 16 riferimenti senza testo mantengono il collegamento al PDF.

### Attivare la chat facoltativa

1. Apri **Configura la chat offline** oppure **Aa → Assistente AI offline**. Il test locale valuta l’architettura, la memoria totale e disponibile, lo spazio libero, i processori e una breve prova di calcolo. La scelta automatica è una stima e può cambiare se ci sono altre app aperte. Se una risposta è lenta, la successiva valutazione può consigliare un modello più leggero. L’app conserva soltanto un indicatore di lentezza per ciascun modello. Si può scegliere manualmente un altro modello compatibile.
2. Controlla la dimensione e conferma **Scarica**. Usa preferibilmente il Wi-Fi e lascia aperta la schermata. Il download da Hugging Face può essere ripreso se il server supporta le richieste parziali. In alternativa copia il file GGUF indicato dal PC e usa **Usa un file dal dispositivo**. Gli indirizzi esatti sono in **Modelli e licenze**.
3. Il controllo della dimensione e dell’impronta SHA-256 precede l’attivazione. Un nuovo modello sostituisce il precedente solo dopo la verifica. Per liberare spazio usa **Rimuovi modello** o elimina un download parziale. Le copie in Download restano tue.
4. Anche in modalità aereo, torna al versetto e scegli una spiegazione semplice, il contesto, un’applicazione pratica o scrivi una domanda. Puoi interrompere la generazione. Il modello vede il passo, una selezione di note e riferimenti locali e parte dello scambio precedente. Non consulta Internet e non legge il diario. Alla chiusura del pannello la conversazione non viene salvata.

| Modello Qwen3 Q4_K_M | File | RAM totale minima rilevata | RAM disponibile oltre la soglia Android |
| --- | ---: | ---: | ---: |
| 0.6B | 397 MB | 3.000 MiB | 760 MiB |
| 1.7B | 1,11 GB | 3.650 MiB | 1.620 MiB |
| 4B | 2,50 GB | 6.800 MiB | 3.200 MiB |
| 8B | 5,03 GB | 10.240 MiB | 6.050 MiB |

La chat usa la CPU su ARM64 e x86_64. Le varianti a 32 bit e i dispositivi con risorse insufficienti mantengono la guida locale. L’app lascia un margine di 350 MB su disco per l’installazione. Il permesso Internet è utilizzato per scaricare il modello su richiesta. Il fornitore del file riceve i normali dati di connessione. Nessuna domanda, risposta o nota personale viene trasmessa.

I modelli sono generalisti. L’app fornisce il contesto biblico a ogni domanda. Le risposte possono contenere errori linguistici e interpretativi o citazioni inesatte, soprattutto con il modello più piccolo. Controlla il testo e i rimandi nel PDF. Le quattro voci dell’audiolibro continuano a leggere il testo biblico.

Motore [llama.cpp b6500](https://github.com/ggml-org/llama.cpp/tree/b6500) con licenza MIT. Pesi di Alibaba Cloud Qwen3 in formato GGUF con licenza Apache 2.0, da [Unsloth 0.6B](https://huggingface.co/unsloth/Qwen3-0.6B-GGUF), [Unsloth 1.7B](https://huggingface.co/unsloth/Qwen3-1.7B-GGUF), [Qwen 4B](https://huggingface.co/Qwen/Qwen3-4B-GGUF) e [Qwen 8B](https://huggingface.co/Qwen/Qwen3-8B-GGUF). Revisioni e hash sono fissati in StudyModel.java.

## Ascolto offline

### Usare il telefono come un audiolibro

1. Premi **Ascolta** oppure tocca il versetto desiderato e scegli **Ascolta da qui**. La lettura prosegue in ordine, anche fra capitoli e libri.
2. Puoi cambiare app o spegnere lo schermo. Riaccendilo e usa **Pausa**, **Riprendi** o le frecce sulla schermata di blocco. Le frecce cambiano versetto. Android mostra il riferimento del passo. Se i pulsanti sono nascosti, verifica le impostazioni del telefono per il lettore multimediale nella schermata di blocco.
3. Riaprendo l’app ritrovi il versetto in ascolto. Per terminare premi la **X** sul lettore. Se stacchi le cuffie o un’altra app prende il controllo dell’audio, la lettura può andare in pausa. Premi **Riprendi** per continuare.

Durante l’ascolto il servizio audio mantiene attivo il processore a schermo spento. La pausa rilascia questo blocco. Se Android termina l’app, potrai rilanciare l’ascolto dal versetto salvato. Il punto esatto all’interno del versetto è temporaneo.

### Quattro voci incluse

**Nicola** e **Sara** sono le voci consigliate. **Voce 5** (femminile) e **Voce 10** (maschile) corrispondono ai provini originali. Tutte e quattro sono pronte anche al primo avvio in modalità aereo. Non servono file da importare.

L’aggiornamento mantiene la voce scelta se è tra le quattro incluse, altrimenti imposta Nicola. Al primo avvio l’app elimina dalla propria memoria privata le copie dei vecchi pacchetti vocali. Eventuali file in Download restano al loro posto.

### Scegliere una voce

1. Apri **Aa → Voci e ritmo**.
2. Scegli lo stile **Naturale** (1×), **Calma** (0,9×, tono leggermente più basso e 450 ms di pausa aggiunta tra versetti) oppure **Meditativa** (0,75×, tono più basso e 900 ms di pausa).
3. Premi il triangolo a destra per confrontare i timbri con i primi due versetti del Salmo 23. Le anteprime sintetiche incluse sono già pronte e hanno una pausa interna fissa. Il testo del lettore viene invece sintetizzato al momento. Può suonare leggermente diverso.
4. Tocca il nome e conferma con il pulsante in basso, ad esempio **Usa Sara · Calma**. Chiudendo con la X conservi la scelta precedente. Una nuova installazione parte con Nicola in stile Calma. La voce scelta viene salvata.
5. Durante la lettura usa l’icona delle onde per cambiare narratore e il numero a sinistra per variare la velocità. La barra sottile sopra i comandi indica che il dispositivo sta preparando l’audio. La prima lettura può richiedere alcuni secondi. I brani lunghi vengono suddivisi e la cache conserva fino a 16 frammenti per un massimo di 8 MB.

La sintesi usa suggerimenti per gli accenti, per esempio “Dàvide”, e privilegia le pause alla punteggiatura. Il testo visualizzato e copiato rimane invariato. Le voci sintetiche possono ancora sbagliare accenti, pronunce o parole. Il tono può variare rispetto ai provini sul PC. Su telefoni con poca memoria o processori lenti sono possibili attese fra versetti.

### Componenti vocali

Le voci sono sintetiche. L’app usa ONNX Runtime Android 1.23.2. I crediti e le licenze si trovano in **Aa → Licenze delle voci**.

- **Nicola e Sara** usano [Kokoro 82M di hexgrad](https://huggingface.co/hexgrad/Kokoro-82M), in [formato ONNX INT8](https://huggingface.co/onnx-community/Kokoro-82M-v1.0-ONNX), Apache 2.0. Il programma di preparazione usa eSpeak NG sul PC per convertire il testo in fonemi italiani.
- **Voce 5 e Voce 10** usano [Supertonic 3 di Supertone](https://huggingface.co/Supertone/supertonic-3), nella [versione INT8 di sherpa-onnx](https://k2-fsa.github.io/sherpa/onnx/tts/all/Italian/supertonic-3-it.html). L’uso del modello è soggetto alla licenza Open RAIL-M e alle restrizioni dell’allegato A.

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

- Nella 1.6 il Pixel 9 virtuale ha mantenuto Sara e un segnalibro di prova dopo l’aggiornamento dalla 1.5. In modalità aereo con Wi-Fi spento sono stati verificati l’avanzamento della Genesi con tutti e quattro i narratori, la persistenza di Voce 10 dopo il riavvio e i comandi multimediali di pausa e ripresa. Per tutte e quattro le architetture sono stati controllati firma, testo, PDF, profili e anteprime.

- Nella 1.7 sono stati verificati i profili simulati di RAM e spazio disponibile, la corrispondenza delle quattro firme con la 1.6 e la presenza del motore solo nelle varianti a 64 bit. Sul Pixel 9 virtuale sono stati provati l’importazione di Qwen3-0.6B, il download di Qwen3-1.7B, la sostituzione del modello e la generazione in modalità aereo. I modelli da 4B e 8B non sono stati provati in esecuzione.
- I controlli della guida verificano i libri e i riferimenti. Le note o i temi coprono 19.267 righe, i rimandi lessicali 28.301. Le due categorie si sovrappongono. Le spiegazioni personalizzate vengono generate a richiesta.

Nessuna prova su un telefono fisico, nessuna rilettura manuale integrale e nessuna prova di ascolto continuativo dell’intero volume.

## Per ricompilare

Il progetto Android nativo Java include il Gradle Wrapper 9.5.0. Configurazione provata su Windows con JDK 21, Android SDK 36 e Android Gradle Plugin 9.3.3. Apri la cartella in Android Studio o imposta ANDROID_HOME sulla cartella dell’SDK. Il primo avvio di Gradle potrebbe dover scaricare le dipendenze di compilazione.

### Preparare un clone del repository

Questo passaggio serve solo se parti dal codice pubblico. L’archivio privato dei sorgenti comprende già tutti gli elementi necessari. Usa la tua copia del PDF in `source/Bibbia_CEI_2008.pdf`. Il programma di estrazione dipende dall’impaginazione di questa precisa edizione e controlla che lo SHA-256 sia `d1ce24279cbc0a512a2efcf73e649ffd60fefb14672f92d0601c03dfb4583f0d`. La cartella `source/four` contiene le risorse della versione con quattro voci.

Dalla radice del progetto, con Python 3.14 su Windows e con java e javac nel PATH, esegui questi comandi. Lo script estrae e verifica il testo in locale, scarica ONNX Runtime, i modelli e le licenze, verifica gli hash e genera i quattro esempi. I passaggi di preparazione richiedono la connessione per il primo download. Il testo non viene inviato ai fornitori delle voci.

```powershell
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install pymupdf==2.2 numpy==2.4.3 onnxruntime==1.32.0 espeakng-loader==0.2.4 imageio-ffmpeg==0.8.2
.\.venv\Scripts\python.exe tools/prepare.py
```

Per aggiornare le risorse in source/four dopo una modifica dei modelli, delle anteprime o dell’indice esegui `python tools/packs.py` nell’ambiente virtuale. Gradle genera un APK separato per ciascuna architettura.

### Motore della chat

Usa Android NDK 27.1.12297006 e CMake 3.22.1 installati nell’SDK indicato da ANDROID_HOME. Prima di Gradle, esegui il comando seguente anche dopo ogni modifica al codice C++.

```powershell
python tools/ai.py
```

Lo script scarica e verifica i sorgenti di llama.cpp, poi compila le librerie per le due architetture a 64 bit in app/libs/ai. I modelli GGUF restano esterni all’APK.

### Compilazione e verifiche

Se modifichi il testo, il dizionario o i confini dei segmenti in Pronunciation.java, esegui nuovamente `python tools/italian.py` e poi `python tools/packs.py` con l’ambiente virtuale attivo. L’indice fonetico locale deve corrispondere al testo e alle posizioni dei segmenti del lettore.

```powershell
.\gradlew.bat :app:assembleDebug
python tools/verify.py app/build/outputs/apk/debug/app-arm64-v8a-debug.apk
$src = "app/src/main/java/it/giuseppe/bibbia"
javac -encoding UTF-8 -d tmp/classes "$src/Bible.java" "$src/Pronunciation.java" tools/CheckPronunciation.java
java -cp tmp/classes it.giuseppe.bibbia.CheckPronunciation
javac -encoding UTF-8 -d tmp/classes "$src/Bible.java" "$src/Study.java" "$src/StudyModel.java" tools/CheckStudy.java
java -cp tmp/classes it.giuseppe.bibbia.CheckStudy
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
