(function() {
  'use strict';
  function text(el) {
    return el ? String(el.innerText || el.textContent || '').trim().replace(/\s+/g, ' ') : '';
  }
  function num(s) {
    var m = String(s || '').replace(',', '.').match(/(?:^|\s)(\d{1,2}\.\d{1,3})(?:\s|$)/);
    if (!m) return null;
    var n = Number(m[1]);
    return n > 1 && n < 100 ? n : null;
  }
  function firstText(row, selectors) {
    for (var s of selectors) {
      var element = row.querySelector(s);
      if (text(element)) return text(element);
    }
    return '';
  }
  function firstOdd(row, selectors) {
    for (var s of selectors) {
      var el = row.querySelector(s);
      if (el) {
        var n = num(text(el));
        if (n !== null) return n;
      }
    }
    return null;
  }
  var rows = Array.from(document.querySelectorAll('.event__match, [data-testid="match-row"]'));
  var matches = [], visible = 0;
  for (var row of rows) {
    var rect = row.getBoundingClientRect();
    if (rect.height === 0 || rect.bottom < 0 || rect.top > window.innerHeight) continue;
    visible++;
    var home = firstText(row, ['.event__participant--home', '.event__homeParticipant', '[data-testid="home-team"]']);
    var away = firstText(row, ['.event__participant--away', '.event__awayParticipant', '[data-testid="away-team"]']);
    if (!home || !away) continue;
    var one = firstOdd(row, ['.event__odd--odd1', '[class*="event__odd--odd1"]', '[data-testid="odds-home"]']);
    var draw = firstOdd(row, ['.event__odd--oddX', '[class*="event__odd--oddX"]', '[data-testid="odds-draw"]']);
    var two = firstOdd(row, ['.event__odd--odd2', '[class*="event__odd--odd2"]', '[data-testid="odds-away"]']);
    if (one === null || two === null) {
      var all = Array.from(row.querySelectorAll('[class*="event__odd"], [data-testid^="odds-"]'))
        .map(function(e) { return num(text(e)); }).filter(function(v) { return v !== null; });
      if (all.length === 3) { one = all[0]; draw = all[1]; two = all[2]; }
    }
    if (one !== null && two !== null) matches.push({home:home, away:away, one:one, draw:draw, two:two});
  }
  return JSON.stringify({
    totalNodes: rows.length, visibleRows:visible, matches:matches,
    note: rows.length === 0 ? 'Nessuna riga riconosciuta nel sito: selettori da adattare.' :
          !matches.length ? 'Righe trovate ma nomi o quote non identificati.' : ''
  });
})()