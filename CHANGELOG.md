# Changelog

Novità del fork italiano, la più recente in alto. Il workflow Release pubblica come note della release la sezione `## [VERSIONE]` della versione; l'app la mostra in Impostazioni → Aggiornamenti → Mostra le novità. Le note di upstream sono nelle sue [release](https://github.com/techgenius1/tvOS-Launcher/releases).

## [2.2.7]

- Fire TV: con la correzione del tasto Home attiva si aprono di nuovo le Impostazioni di Fire OS. Stanno nello stesso pacchetto della Home Amazon (`com.amazon.tv.launcher`), quindi la correzione ora rimanda a tvOS Launcher solo la Home vera e propria, come già faceva su Google TV.
- Fire TV: premendo Home, tvOS Launcher compare prima (circa mezzo secondo invece di un secondo e mezzo). L'attesa resta solo quando si stanno aprendo le Impostazioni.
- Sorgenti configurabili dalla TV: «Modifica sorgenti» nel popup (o Impostazioni Home → widget → Sorgenti) per scegliere nome, ingresso (HDMI, AV, antenna), immagine e ordine, aggiungere o togliere sorgenti (fino a 4) e tornare a quelle predefinite. Le immagini tue si copiano in `Android/data/com.techgenius.tvoslauncher/files/sources/`.
- Il popup Sorgenti non taglia più i bordi della tessera selezionata.
- Fire TV: HDMI e AV si aprono in un riproduttore a tutto schermo del launcher, perché il riproduttore di Amazon accetta solo le sue app; l'antenna si apre in TV in diretta senza chiedere ogni volta con quale app.

## [2.2.6]

- Gli aggiornamenti arrivano da questo fork: l'app controlla le release di `1r0n51uv/tvOS-Launcher`, non più quelle di upstream.
- Card Sorgenti nella Home (Switch, PS5 e PC su HDMI 1, 2 e 3), tema stagionale di Natale, calcio solo europeo con il Napoli come squadra preferita, tolti i widget e le lingue non occidentali.
- Italiano completo, con tutti i testi che prima restavano in inglese.
