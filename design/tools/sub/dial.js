    function dial(center, from, to, majorEvery, W, H) {
      var ticks = [], cx = W / 2, R = 172, step = 0.105;
      for (var v = from; v <= to; v++) {
        var a = (v - center) * step;
        if (Math.abs(a) > 1.5) continue;
        var c = v === center, major = v % majorEvery === 0, depth = Math.cos(a);
        var h = c ? 52 : (major ? 40 : 26) * (0.55 + 0.45 * depth);
        var w = c ? 4 : (major ? 3 : 2) * (0.6 + 0.4 * depth);
        ticks.push({ x: (cx + R * Math.sin(a) - w / 2).toFixed(1), top: ((H - h) / 2).toFixed(1), h: h.toFixed(1), w: w.toFixed(1), c: c ? '#a8330f' : '#54463d', o: c ? 1 : (0.25 + 0.75 * depth * depth).toFixed(2) });
      }
      return ticks;
    }
