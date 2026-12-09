# Football Scanner 365 - Preferiti di Diretta.it (prova Android)

Un'app **companion** installata insieme all'app originale Diretta.it, senza alterare il codice dell'app proprietaria.

## Funzionamento
- Attiva il servizio di accessibilità Football Scanner 365 nelle impostazioni Android.
- Apri Diretta.it e visualizza un campionato con le quote 1X2.
- Football Scanner 365 prova a leggere i testi **disponibili all'accessibilità**, senza screenshot né OCR.
- Compare un piccolo pulsante flottante ⭐ quando Diretta.it è sullo schermo: toccalo per aprire i Preferiti filtrati.
- I Preferiti vengono calcolati da 3 categorie indipendenti e da 3 liste di esclusioni (modificabili).
- Le partite lette e le soglie sono memorizzate **solo localmente** per massimo 24 ore (nessun database remoto).

## Filtri
1. Le quote 1 e 2 devono essere entrambe <= 3.00.
2. La quota più alta tra 1 e 2 deve essere > 4.00 e < 7.50.
3. Le quote 1 e 2 devono essere entrambe fra 2.80 e 4.00 (estremi inclusi). La X non entra nel filtro.

## Limiti della prova
- Non è possibile aggiungere una scheda direttamente **dentro** l'APK originale Diretta.it senza modificarlo; il pulsante flottante e l'elenco sono nella nostra app separata.
- La lettura non è verificata con l'ultima versione di Diretta.it su un telefono reale: può mostrare "dati insufficienti".
- La vista di un campionato può richiedere scorrimento manuale; niente riconoscimento automatico delle partite fuori schermo.
- Il bookmaker non è mostrato nell'elenco: **non si può certificare che tutte le quote siano Bet365**.
- La lettura funziona solo con Diretta.it visibile e con il servizio abilitato. Android non garantisce letture a schermo spento o mentre si usano altre app.
- Non è integrato un feed dati, non vengono effettuate scommesse e non è garantito che un accesso automatizzato ai contenuti sia consentito dai termini del servizio.
