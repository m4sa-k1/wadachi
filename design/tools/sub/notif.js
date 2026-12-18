    var ICON = '<svg width="14" height="14" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2.5l2.3 1.6 2.8-.2 1.1 2.6 2.4 1.4-.4 2.8 1.3 2.5-1.9 2.1-.1 2.8-2.7.7-1.6 2.3-2.6-1-2.6 1-1.6-2.3-2.7-.7-.1-2.8L3.6 13l1.3-2.5-.4-2.8 2.4-1.4 1.1-2.6 2.8.2z" fill="#fff"/><path d="M11 7.5 8.2 16.5M13 7.5l2.8 9" stroke="#a8330f" stroke-width="2" stroke-linecap="round"/></svg>';
    function seg(list, at) { return { segs: list.map(function (s) { return { flex: s[0], bg: s[1] }; }), at: at }; }
    var POMO = seg([[25, '#a8330f'], [5, '#ffb59c'], [25, '#a8330f'], [5, '#ffb59c'], [25, '#a8330f'], [5, '#ffb59c'], [25, '#a8330f'], [15, '#e4dacd']], '20.6%');
    var GOAL = seg([[83, '#a8330f'], [17, '#e4dacd']], '83%');
    function card(o) {
      return { label: o.label || '', note: o.note || '', state: o.state, title: o.title, text: o.text, big: o.big || '', bigSub: o.bigSub || '', hasBig: !!o.big,
        hasBar: !!o.bar, segs: o.bar ? o.bar.segs : [], at: o.bar ? o.bar.at : '0%', barNote: o.barNote || '',
        actions: (o.actions || []).map(function (a, i) { return { t: a, bg: i === 0 ? '#ffdbcf' : '#ebe2d6', fg: i === 0 ? '#3b0900' : '#1f1a16' }; }),
        time: o.time || '', chev: o.chev || 'expand_less' };
    }
