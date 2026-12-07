# Football Scanner 365 - Android diagnostic test

Versione sperimentale di verifica lettura quote **dalla pagina web visibile** su Diretta.it.

- Apri un campionato nell'app.
- Scorri alla pagina con partite e quote.
- Premi **Leggi quote visibili**.
- Filtra in categoria 1 (entrambe <= 3), 2 (quota maggiore >4 e <7.5), 3 (entrambe tra 2.8 e 4 inclusi).
- Le squadre escluse sono salvate separatamente per categoria.

## Limitazioni
Il lettore usa selettori HTML sperimentali e può non trovare i valori; le quote non sono certificate come Bet365.
Non è una soluzione di raccolta automatica ogni minuto né in background, e non può garantire la compatibilità con il sito. 
Prima di creare un servizio di raccolta sistematica verificare i termini d'uso e le autorizzazioni necessarie.

## APK
GitHub Actions crea un APK di test in **Artifacts > FootballScanner365-Test-APK**.
