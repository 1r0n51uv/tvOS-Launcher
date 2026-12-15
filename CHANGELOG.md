# Changelog

Novità del fork italiano, la più recente in alto. Il workflow Release pubblica come note della release la sezione `## [VERSIONE]` della versione; l'app la mostra in Impostazioni → Aggiornamenti → Mostra le novità. Le note di upstream sono nelle sue [release](https://github.com/techgenius1/tvOS-Launcher/releases).

## [2.5.10]

Del fork:

- Sfondi animati di Reddit: corretto lo schermo nero. Il video non partiva perché la sua superficie non veniva mai creata; ora parte, e lo sfondo fisso resta finché il video non è davvero a schermo (se il video non parte si vede l'immagine).

## [2.5.9]

Del fork:

- «Sfondi animati di Reddit» ora ha una sezione tutta sua («Sfondi animati»), subito sotto la scelta dell'aspetto in Impostazioni → Aspetto e scene; prima era in fondo, dentro Liquid Glass, e non si trovava.

## [2.5.8]

Del fork:

- Sfondi animati di Reddit: se tra i post dei subreddit scelti ci sono brevi video o GIF (convertite in video), vengono scaricati e riprodotti in loop, senza audio, dietro l'orologio e il dock, sia nella Home con le scene sia in quella classica. Il vetro di dock e widget usa un fotogramma fisso del video. Si regola in Impostazioni → Aspetto e scene → Sfondi animati di Reddit: Spento, Leggero (fino a 720p e 15 secondi) o Pieno (fino a 1080p e 30 secondi). Con Spento restano solo le immagini fisse. Se un video non si scarica o non è adatto, resta l'immagine.

## [2.5.7]

Del fork:

- Tema Natale e Capodanno più leggeri: il festone è disegnato una volta sola (si animano solo le lucine, molte meno di prima), la neve ha meno fiocchi, Babbo Natale e le banconote non fanno ridisegnare lo schermo quando non ci sono, e le animazioni girano a frequenza più bassa.
- Tema Natale: Babbo Natale passa più spesso (ogni 15-35 secondi circa) e a quote, pendenze e dimensioni diverse, non più sempre in alto.
- Liquid Glass nelle Impostazioni ovunque: oltre alle righe, ora anche la barra laterale con le sue icone e le barre dei messaggi e dei suggerimenti.

## [2.5.6]

Del fork:

- Liquid Glass anche nelle Impostazioni: nuova voce in Aspetto e scene → Liquid Glass nelle Impostazioni. Le righe diventano vetro vero, con la profondità scelta in «Rifrazione sui bordi» (spenta = vetro piatto).

## [2.5.5]

Del fork:

- Tema Natale: in alto ora c'è un festone di abete con palline, fiocchi rossi e lucine colorate che cambiano gioco (prima le luci erano uguali a quelle di Capodanno). Tolta la neve sopra widget e app.
- Musica di sottofondo sulla Home, a tema: Jingle Bells a Natale, Auld Lang Syne a Capodanno, un carillon negli altri giorni. Si regola o si spegne da Impostazioni → Aspetto e scene → Musica di sottofondo; si ferma quando apri un'app.
- Liquid Glass: tolta la «Lente liquida» sperimentale; nuova regolazione della sfocatura a 4 livelli (leggera, normale, forte, massima).
- Impostazioni: la barra a sinistra ora scorre, così si raggiungono tutte le voci.

## [2.5.4]

Del fork:

- Calcio, widget: la prossima partita di ogni squadra preferita arriva dal calendario della squadra (tutte le competizioni, anche oltre la settimana e anche se il campionato è nascosto) ed è sempre in cima. Ogni riga mostra il campionato (Serie A, Coppa Italia, Champions…). Le richieste fallite si riprovano una volta.
- Tema Natale: le luci cambiano gioco ogni pochi secondi (scintillio, rincorsa, alternate, respiro, onda di colori) e hanno la forma delle lampadine a goccia; la neve cade in forme diverse (fiocchi, cristalli, stelline) e si posa sopra i widget e le app, con forme diverse per ciascuno (cumulo, cresta, ghiaccioli, accumulo su un lato); ogni tanto passa Babbo Natale con la slitta e le renne, Rudolph in testa.
- Tema Capodanno: molti più fuochi e di tipi diversi (peonia, crisantemo, salice dorato, anello, doppio anello, palma, glitter, crossette), anche a raffica; ogni tanto piovono banconote e monete.
- Impostazioni → Aspetto e scene → Liquid Glass: rifrazione sui bordi, luce sul bordo, tinta del vetro e la «Lente liquida» sperimentale (frange di colore sui bordi e due riflessi, ispirata a Liquid-Glass-Android).
- Sfondi da Reddit: la Home non resta più ferma sull'immagine di passaggio quando la dissolvenza tra due sfondi si interrompe, che teneva fermo anche l'orologio.

## [2.5.3]

Del fork:

- Calcio, widget: mostra la prossima partita di ogni squadra preferita e poi le prossime partite dei campionati attivi nelle Impostazioni. Non dipende più dal campionato scelto nel popup, e non cambia più da solo: se una richiesta fallisce restano le partite già caricate.
- Calcio, popup: se non ci sono ancora partite le carica (prima restava vuoto).
- Home con le scene: torna il pulsante rete (Wi-Fi/Ethernet) in alto a destra, a sinistra del meteo; OK apre le impostazioni Wi-Fi.
- Tema Capodanno: luci dorate in alto e fuochi d'artificio al posto della neve. In automatico dal 31 dicembre al 6 gennaio (il Natale ora va dall'1 al 30 dicembre); si può scegliere da Impostazioni → Aspetto e scene → Tema stagionale.
- Impostazioni: nuove voci «Dock» e «Widget» nella barra a sinistra, con tutto quello che prima stava in «Aspetto e scene».

## [2.5.2]

Del fork:

- Calcio, widget: restano fisse le prossime partite delle squadre preferite (di tutti i campionati attivi), poi quelle del campionato scelto, dalle Impostazioni o dal popup del widget. Prima le partite live, poi per orario.

## [2.5.1]

Del fork:

- Calcio, widget: mostra le prossime partite e quelle in corso di tutti i campionati attivi (prima le live, poi le tue preferite, poi le altre per orario) e non cambia più in base al campionato guardato nella finestra. Le partite finite non compaiono più.
- Calcio: l'elenco copre i prossimi sette giorni di ogni campionato, quindi le partite delle preferite ci sono anche se non sono nella giornata in corso.
- Calcio, finestra: il campionato scelto vale solo lì dentro, senza toccare il widget.

## [2.5.0]

Da upstream (2.5.0):

- **Pannello delle notifiche** nella Home, con scelta delle app da nascondere, e **blocco app con PIN** a 4 cifre.
- **Tutte le app** apribile da Button Mapper e Pannello di controllo, e **opzioni di alimentazione** (riavvia, spegni).
- Colore dell'orologio a scelta (Liquid Glass, bianco, oro, azzurro, menta, rosa, lavanda) e due stili di dock: Banner e Quadrato compatto.
- Qualità dello sfondo: compressa o a risoluzione nativa massima (usa più RAM sui box da 1 GB).
- Correzioni al Button Mapper su alcune TV e alla Home su Xiaomi (FallbackHome).

Del fork: il widget «Versetto del giorno» e i paesi extraeuropei delle notizie restano fuori; solo inglese e italiano.

## [2.3.2]

Del fork:

- Calcio: il campionato e il filtro si scelgono da un popup, non girano più al successivo a ogni tocco. La finestra resta aperta e, mentre carica, mostra degli scheletri invece di chiudersi e riaprirsi. Anche toccare una partita per i preferiti aggiorna l'elenco sul posto.
- Impostazioni → Widget → «Campionati di calcio»: puoi nascondere i campionati che non ti interessano. Spariscono dal widget, dal selettore e da «All Leagues & Cups».
- Home: l'icona di rete in alto a destra è ora un pulsante a sé, accanto all'ora. Mostra se c'è internet e, premendo OK, apre le impostazioni di rete.

## [2.3.1]

Del fork:

- Fire TV: le Impostazioni di Fire OS si aprono al primo tocco. Prima, se la Home Amazon compariva senza una finestra di passaggio, la correzione del tasto Home la rimandava subito a tvOS Launcher e servivano più tentativi.
- Fire TV: nuova voce «Home di Fire TV» nel Pannello di controllo e nelle Impostazioni Home, accanto a «Apri impostazioni Android TV», per aprire la Home Amazon. Il tasto Home riporta a tvOS Launcher.

## [2.3.0]

Da upstream (2.3.0):

- Quattro widget nuovi nella Home: **Pulizia memoria** (anello con la RAM usata, un tocco libera memoria), **Al cinema** (film in sala con voto IMDb e trailer), **Note** e **Calendario** (anche iCal).
- **ADB Wi‑Fi** con abbinamento per Android 11 e successivi, anche dove la porta 5555 è chiusa.
- **Ricerca** sopra qualsiasi app (dal Button Mapper o dal Pannello di controllo) e ricerca a schede (Tutto, Film e serie, nelle app).
- Dock su più righe con spostamento verticale delle app, ingressi TV senza le app di streaming finte, e il widget su cui eri torna selezionato.
- Aggiornamento automatico via ADB più affidabile, con installazione manuale di riserva.
- APK più piccolo e Home più leggera a riposo (niente ridisegni inutili, meno CPU nel servizio dei tasti).

Del fork:

- Fire TV: con la correzione del tasto Home attiva si aprono di nuovo le Impostazioni di Fire OS. Stanno nello stesso pacchetto della Home Amazon (`com.amazon.tv.launcher`), quindi la correzione ora rimanda a tvOS Launcher solo la Home vera e propria, come già faceva su Google TV.
- Fire TV: premendo Home, tvOS Launcher compare prima (circa mezzo secondo invece di un secondo e mezzo). L'attesa resta solo quando si stanno aprendo le Impostazioni.
- Sorgenti configurabili dalla TV: «Modifica sorgenti» nel popup (o Impostazioni Home → widget → Sorgenti) per scegliere nome, ingresso (HDMI, AV, antenna), immagine e ordine, aggiungere o togliere sorgenti (fino a 4) e tornare a quelle predefinite. Le immagini tue si copiano in `Android/data/com.techgenius.tvoslauncher/files/sources/`.
- Il popup Sorgenti non taglia più i bordi della tessera selezionata.
- Fire TV: HDMI e AV si aprono in un riproduttore a tutto schermo del launcher, perché il riproduttore di Amazon accetta solo le sue app; l'antenna si apre in TV in diretta senza chiedere ogni volta con quale app.
- Lingue: restano solo italiano e inglese (upstream ne ha 20); l'italiano dei testi di upstream ora viene da upstream.

## [2.2.6]

- Gli aggiornamenti arrivano da questo fork: l'app controlla le release di `1r0n51uv/tvOS-Launcher`, non più quelle di upstream.
- Card Sorgenti nella Home (Switch, PS5 e PC su HDMI 1, 2 e 3), tema stagionale di Natale, calcio solo europeo con il Napoli come squadra preferita, tolti i widget e le lingue non occidentali.
- Italiano completo, con tutti i testi che prima restavano in inglese.
