P=__import__('os').path.join(__import__('os').path.dirname(__import__('os').path.abspath(__file__)),'../../canvas/')
main=open(P+'Main.dc.html').read()
head=main[:main.index('</helmet>')+len('</helmet>')]
F="'Google Sans Flex', 'LINE Seed JP', sans-serif"
CODE="'Google Sans Code', monospace"
LV=['#e4dacd','#ffb59c','#e9805a','#c9522a','#a8330f']
W,H=1280,800
def ms(n,size=24,fill=True,extra=''):
  return f'<span class="ms{" fill" if fill else ""}" aria-hidden="true" style="font-size: {size}px{extra}">{n}</span>'
def rail(cur):
  items=[('Main','ホーム','home'),('Log','記録','history'),('Trail','統計','footprint')]
  r=['32px 32px 12px 12px','12px','12px 12px 32px 32px']
  btn=''
  for i,(f,l,ic) in enumerate(items):
    on=i==cur
    btn+=f'<a href="{f}.dc.html" aria-label="{l}"{" aria-current=\"page\"" if on else ""} style="width: 64px; height: 64px; border-radius: {"999px" if on else r[i]}; background: {"#a8330f" if on else "#ffdbcf"}; color: {"#fff" if on else "#3b0900"}; display: flex; align-items: center; justify-content: center; text-decoration: none">{ms(ic)}</a>'
  return f'''  <nav aria-label="メイン" style="position: absolute; left: 0; top: 0; bottom: 0; width: 112px; display: flex; flex-direction: column; align-items: center; gap: 40px; padding-top: 32px; box-sizing: border-box">
    <a href="Start.dc.html" aria-label="勉強を始める" style="width: 88px; height: 88px; border-radius: 28px; background: #ff6f61; color: #1f1a16; display: flex; align-items: center; justify-content: center; text-decoration: none; box-shadow: 0 4px 8px 3px rgba(31,26,22,0.10), 0 1px 3px rgba(31,26,22,0.20)">{ms("play_arrow",44)}</a>
    <div style="display: flex; flex-direction: column; gap: 4px">{btn}</div>
  </nav>
'''
def page(title,body,script=None):
  sc=script or f'''<script type="text/x-dc" data-dc-script data-props='{{"$preview":{{"width":{W},"height":{H}}}}}'>
class Component extends DCLogic {{
  renderVals() {{ return {{}}; }}
}}
</script>'''
  return head.replace('<title>wadachi Home</title>','<title>'+title+'</title>')+f'''
<div style="position: relative; width: {W}px; height: {H}px; overflow: hidden; background: #fbf6ee; color: #1f1a16; font-family: {F}">
{body}
</div>
</x-dc>
{sc}
</body>
</html>
'''
def tag(t,c='#ffdbcf',fg='#3b0900'): return f'<span style="padding: 2px 8px; border-radius: 999px; background: {c}; color: {fg}; font-size: 11px; line-height: 16px; font-weight: 700">{t}</span>'
SUBJ=[('数学','#a8330f'),('英語','#2c6765'),('物理','#7a4e8f'),('国語','#9a6b00')]
def chip(n,c,on=False,big=False):
  h=48 if big else 40
  return f'<button {"aria-pressed=\"true\" " if on else ""}style="display: flex; align-items: center; gap: 8px; height: {h}px; padding: 0 18px 0 14px; border: 0; border-radius: 999px; background: {"#ffdbcf" if on else "#ebe2d6"}; color: {"#3b0900" if on else "#1f1a16"}; font: 700 {15 if big else 14}px/20px {F}"><span style="width: 10px; height: 10px; border-radius: 999px; background: {c}"></span>{n}</button>'
def wave(w,frac,stroke='#a8330f'):
  x=4; d=f'M{x} 8'; end=w*frac
  first=True
  while x+14<=end:
    d+=(f' Q {x+7} 2 {x+14} 8' if first else f' T {x+14} 8'); first=False; x+=14
  return f'<svg width="{w}" height="16" viewBox="0 0 {w} 16" role="img" aria-label="1日の目標の83%"><path d="{d}" fill="none" stroke="{stroke}" stroke-width="5" stroke-linecap="round"></path><path d="M{x+14} 8 L{w-4} 8" stroke="#e4dacd" stroke-width="5" stroke-linecap="round"></path></svg>'
def row(sub,col,meta,t,sel=False,rad='16px'):
  return f'''<div style="display: flex; align-items: center; gap: 12px; padding: 12px 16px; border-radius: {rad}; background: {"#ffdbcf" if sel else "#f1e9df"}{"; outline: 2px solid #a8330f; outline-offset: -2px" if sel else ""}">
          <span style="width: 4px; align-self: stretch; border-radius: 2px; background: {col}"></span>
          <span style="flex: 1; display: flex; flex-direction: column; min-width: 0"><span style="font-size: 16px; line-height: 22px; font-weight: 700">{sub}</span><span style="font-size: 12px; line-height: 16px; color: #54463d; white-space: nowrap; overflow: hidden; text-overflow: ellipsis">{meta}</span></span>
          <span style="font-size: 17px; font-weight: 700; font-variant-numeric: tabular-nums; white-space: nowrap">{t}</span>
        </div>'''
def week(cells_h=96):
  lv=[3,4,2,0,'t',None,None]; ds='MTWTFSS'
  out=''
  for i,l in enumerate(lv):
    if l=='t': cell=f'<span style="height: {cells_h}px; border-radius: 999px; background: #c9522a; color: #fff; display: flex; align-items: center; justify-content: center; font-size: 16px; font-weight: 800">18</span>'
    elif l is None: cell=f'<span style="height: {cells_h}px; border-radius: 14px; background: #fbf6ee; opacity: .7"></span>'
    else: cell=f'<span style="height: {cells_h}px; border-radius: 14px; background: {LV[l]}"></span>'
    out+=f'<span style="flex: 1; display: flex; flex-direction: column; gap: 6px">{cell}<span style="text-align: center; font-family: {CODE}; font-size: 10px; color: #54463d">{ds[i]}</span></span>'
  return out

# ---------- HOME ----------
home=rail(0)+f'''  <div style="position: absolute; left: 112px; right: 0; top: 0; bottom: 0; display: flex; flex-direction: column; gap: 20px; padding: 24px 32px 32px 16px; box-sizing: border-box">
    <div style="display: flex; align-items: center; justify-content: space-between; height: 48px">
      <span style="font-size: 24px; font-weight: 700; letter-spacing: -0.5px">wadachi</span>
      <button aria-label="設定" style="width: 48px; height: 48px; border: 0; border-radius: 999px; background: #f1e9df; color: #54463d; display: flex; align-items: center; justify-content: center">{ms("settings")}</button>
    </div>
    <div style="flex: 1; display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); gap: 24px; min-height: 0">
      <div style="display: flex; flex-direction: column; justify-content: center; gap: 4px; padding: 0 4px 48px">
        <span style="font-family: {CODE}; font-size: 12px; line-height: 16px; letter-spacing: 1.2px; color: #54463d">12/18 FRI</span>
        <h1 aria-label="今日の勉強" style="margin: 0; font-size: 40px; line-height: 48px; font-weight: 800; letter-spacing: -0.5px">TODAY</h1>
        <div aria-label="2時間30分" style="margin: 4px 0 0 -4px; font-size: 168px; line-height: 160px; font-weight: 750; letter-spacing: -7px; font-variant-numeric: tabular-nums; white-space: nowrap">2<span style="font-size: 48px; font-weight: 600; letter-spacing: 0; color: #54463d; margin: 0 16px 0 6px">h</span>30<span style="font-size: 48px; font-weight: 600; letter-spacing: 0; color: #54463d; margin-left: 6px">m</span></div>
        <div style="margin-top: 20px">{wave(520,0.83)}</div>
        <div style="display: flex; justify-content: space-between; width: 520px; font-size: 14px; line-height: 20px; color: #54463d"><span>目標 3h まで、あと 30m</span><span style="font-weight: 600">83%</span></div>

      </div>
      <div style="display: flex; flex-direction: column; gap: 16px; min-height: 0">
        <section style="display: flex; flex-direction: column; gap: 16px; padding: 20px 20px 16px; border-radius: 28px; background: #ffdbcf; color: #3b0900">
          <div style="display: flex; justify-content: space-between; align-items: flex-start">
            <div style="display: flex; flex-direction: column"><h2 style="margin: 0; font-size: 20px; line-height: 28px; font-weight: 800">今週の轍</h2><span style="font-family: {CODE}; font-size: 10px; letter-spacing: 1.4px">THIS WEEK</span></div>
            <div style="display: flex; flex-direction: column; align-items: flex-end"><span style="font-size: 28px; line-height: 32px; font-weight: 800">18<span style="font-size: 14px; font-weight: 700">日連続</span></span><span style="display: flex; align-items: center; gap: 2px; font-size: 13px; font-weight: 700">{ms("shield",16)}おまもり 2</span></div>
          </div>
          <div style="display: flex; gap: 8px">{week()}</div>
        </section>
        <section style="flex: 1; display: flex; flex-direction: column; gap: 4px; min-height: 0">
          <div style="display: flex; justify-content: space-between; align-items: center; padding: 4px 4px 8px"><h2 style="margin: 0; font-size: 16px; line-height: 24px; font-weight: 700">今日の記録</h2><a href="Log.dc.html" style="font-size: 14px; font-weight: 700; text-decoration: none">すべて見る</a></div>
          {row('数学','#a8330f','ポモドーロ · 9:10〜10:55','1h 40m',rad='20px 20px 6px 6px')}
          {row('英語','#2c6765','ストップウォッチ · 13:20〜13:50','30m',rad='6px')}
          {row('物理','#7a4e8f','手動入力','20m',rad='6px 6px 20px 20px')}
        </section>
        <section style="margin-top: auto; padding: 0 4px">
          <h2 style="margin: 0 0 10px; font-size: 16px; line-height: 24px; font-weight: 700">すぐに始める</h2>
          <div style="display: flex; flex-wrap: wrap; gap: 8px">{''.join(chip(n,c,big=True) for n,c in SUBJ[:3])}</div>
        </section>
      </div>
    </div>
  </div>
'''
open(P+'TabletHome.dc.html','w').write(page('タブレット Home',home))

# ---------- LOG (list-detail) ----------
def dayhead(a,b,t): return f'<div style="display: flex; justify-content: space-between; align-items: baseline; padding: 12px 4px 6px"><span style="font-size: 16px; font-weight: 800">{a} <span style="font-size: 13px; font-weight: 600; color: #54463d">{b}</span></span><span style="font-size: 15px; font-weight: 700">{t}</span></div>'
def field(lab,val,on=False):
  return f'<div style="flex: 1; display: flex; flex-direction: column; gap: 2px; padding: 12px 16px; border-radius: 16px; background: {"#ffdbcf" if on else "#ebe2d6"}"><span style="font-size: 12px; font-weight: 700; color: #54463d">{lab}</span><span style="font-size: 28px; line-height: 34px; font-weight: 700; font-variant-numeric: tabular-nums">{val}</span></div>'
log=rail(1)+f'''  <div style="position: absolute; left: 112px; top: 0; bottom: 0; width: 448px; display: flex; flex-direction: column; padding: 24px 16px 0; box-sizing: border-box">
    <div style="display: flex; align-items: center; justify-content: space-between; height: 56px">
      <h1 style="margin: 0; font-size: 36px; line-height: 44px; font-weight: 800; letter-spacing: -0.5px">LOG</h1>
      <div style="display: flex; gap: 8px">
        <button aria-label="日付へ移動" style="width: 48px; height: 48px; border: 0; border-radius: 999px; background: #ebe2d6; color: #54463d; display: flex; align-items: center; justify-content: center">{ms("calendar_month")}</button>
        <button aria-label="手で足す" style="width: 48px; height: 48px; border: 0; border-radius: 16px; background: #ffdbcf; color: #3b0900; display: flex; align-items: center; justify-content: center">{ms("add")}</button>
      </div>
    </div>
    <div style="display: flex; gap: 4px; margin: 12px 0 4px">
      <button aria-pressed="true" style="display: flex; align-items: center; gap: 6px; height: 40px; padding: 0 18px; border: 0; border-radius: 999px; background: #a8330f; color: #fff; font: 700 14px/20px {F}">すべて</button>
      <button style="display: flex; align-items: center; gap: 4px; height: 40px; padding: 0 12px 0 18px; border: 0; border-radius: 12px; background: #ebe2d6; color: #1f1a16; font: 700 14px/20px {F}">科目{ms("expand_more",20)}</button>
    </div>
    <div style="display: flex; flex-direction: column; gap: 3px">
      {dayhead('今日','12/18','2h 30m')}
      {row('数学','#a8330f','ポモドーロ · 9:10〜10:55','1h 40m',sel=True,rad='20px 20px 6px 6px')}
      {row('英語','#2c6765','ストップウォッチ · 13:20〜13:50','30m',rad='6px')}
      {row('物理','#7a4e8f','手動入力','20m',rad='6px 6px 20px 20px')}
      {dayhead('昨日','12/17','0m')}
      {row('お休み','#85736a','週1日のお休み · 連続記録は続いています','—',rad='20px')}
      {dayhead('火曜日','12/16','2h 05m')}
      {row('英語','#2c6765','ポモドーロ · 19:00〜20:10','1h 15m',rad='20px 20px 6px 6px')}
      {row('未分類','#85736a','ストップウォッチ · 21:30〜22:20','50m',rad='6px 6px 20px 20px')}
    </div>
  </div>
  <section aria-label="記録の編集" style="position: absolute; left: 576px; right: 24px; top: 24px; bottom: 24px; display: flex; flex-direction: column; gap: 20px; padding: 28px 32px; border-radius: 32px; background: #f6efe6; box-sizing: border-box">
    <div style="display: flex; justify-content: space-between; align-items: flex-start">
      <div style="display: flex; flex-direction: column"><h2 style="margin: 0; font-size: 28px; line-height: 36px; font-weight: 800">記録の編集</h2><span style="font-family: {CODE}; font-size: 11px; letter-spacing: 1.4px; color: #54463d">EDIT · 12/18 FRI</span></div>
      <button aria-label="この記録を消す" style="width: 48px; height: 48px; border: 0; border-radius: 16px; background: #ffdad6; color: #93000a; display: flex; align-items: center; justify-content: center">{ms("delete")}</button>
    </div>
    <div style="display: flex; flex-direction: column; gap: 10px">
      <span style="font-size: 14px; font-weight: 700; color: #54463d">科目</span>
      <div style="display: flex; flex-wrap: wrap; gap: 8px">{chip('数学','#a8330f',on=True)}{chip('英語','#2c6765')}{chip('物理','#7a4e8f')}{chip('国語','#9a6b00')}{chip('未分類','#85736a')}</div>
    </div>
    <div style="display: flex; flex-direction: column; gap: 12px; padding: 20px; border-radius: 24px; background: #fbf6ee">
      <div style="display: flex; justify-content: space-between; align-items: baseline"><span style="font-size: 18px; font-weight: 800">時間</span><span style="font-size: 40px; line-height: 44px; font-weight: 750; letter-spacing: -1px">1<span style="font-size: 18px; color: #54463d; margin: 0 6px 0 2px">h</span>40<span style="font-size: 18px; color: #54463d; margin-left: 2px">m</span></span></div>
      <div style="display: flex; gap: 6px">{field('開始','9:10')}{field('終了','10:55')}</div>
      <span style="display: flex; align-items: center; gap: 6px; font-size: 13px; color: #54463d">{ms("timer",18)}ポモドーロ · 4セット（休憩は含みません）</span>
    </div>
    <div style="display: flex; flex-direction: column; gap: 10px">
      <span style="font-size: 14px; font-weight: 700; color: #54463d">メモ</span>
      <div style="padding: 14px 16px; height: 56px; border-radius: 16px; background: #ebe2d6; font-size: 15px; line-height: 22px; box-sizing: border-box">二次関数の応用問題 p.42〜48</div>
    </div>
    <div style="display: flex; gap: 8px; margin-top: auto; justify-content: flex-end">
      <button style="height: 56px; padding: 0 28px; border: 0; border-radius: 999px; background: #ebe2d6; color: #1f1a16; font: 700 16px/20px {F}">元に戻す</button>
      <button style="display: flex; align-items: center; gap: 8px; height: 56px; padding: 0 32px; border: 0; border-radius: 999px; background: #a8330f; color: #fff; font: 700 16px/20px {F}">保存する</button>
    </div>
  </section>
'''
open(P+'TabletLog.dc.html','w').write(page('タブレット Log',log))

# ---------- TRAIL ----------
levels=[2,3,1,4,3,0,2,3,3,2,4,0,1,3,4,2,0,3]
cal=''
for i in range(35):
  d=i  # Dec 1 2026 is Tuesday -> offset 1
  day=i-0  # index 0 = Mon Nov30
  dn=i
  if i==0 or i>31: cal+='<span></span>'; continue
  if dn<=18:
    l=levels[dn-1]
    if dn==18: cal+=f'<span style="height: 44px; border-radius: 999px; background: #c9522a; color: #fff; display: flex; align-items: center; justify-content: center; font-size: 16px; font-weight: 800">18</span>'
    elif l==0: cal+=f'<span style="height: 44px; border-radius: 12px; background: #e4dacd; color: #54463d; display: flex; align-items: center; justify-content: center; font-size: 12px; font-weight: 700">休</span>'
    else: cal+=f'<span style="height: 44px; border-radius: 12px; background: {LV[l]}"></span>'
  else: cal+='<span style="height: 44px; border-radius: 12px; border: 1px dashed #d9c7bc; box-sizing: border-box"></span>'
def statc(t,en,big,note,nc='#54463d'):
  return f'<div style="display: flex; flex-direction: column; gap: 4px; padding: 16px 18px; border-radius: 20px; background: #ebe2d6"><span style="font-size: 16px; font-weight: 800">{t} <span style="font-family: {CODE}; font-size: 10px; font-weight: 400; letter-spacing: 1.4px; color: #54463d">{en}</span></span><span style="font-size: 32px; line-height: 38px; font-weight: 700; white-space: nowrap">{big}</span><span style="font-size: 12px; font-weight: 600; color: {nc}">{note}</span></div>'
def hm(h,m): return f'{h}<span style="font-size: 16px; color: #54463d">h </span>{m:02d}<span style="font-size: 16px; color: #54463d">m</span>'
subs=[('数学','#a8330f',45,'17h 15m'),('英語','#2c6765',30,'11h 30m'),('物理','#7a4e8f',17,'6h 30m'),('その他','#85736a',8,'3h 05m')]
dow=[(118,'1h 58m'),(104,'1h 44m'),(125,'2h 05m'),(96,'1h 36m'),(142,'2h 22m'),(88,'1h 28m'),(38,'38m')]
dowh=''.join(f'<span style="flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: flex-end; gap: 4px; height: 100%"><span style="font-family: {CODE}; font-size: 9px; color: {"#a8330f" if v==142 else "#54463d"}; white-space: nowrap">{t}</span><span style="align-self: stretch; height: {round(v/142*220)}px; border-radius: 8px 8px 4px 4px; background: {"#a8330f" if v==142 else "#ffb59c"}"></span><span style="font-size: 11px; color: #54463d">{d}</span></span>' for (v,t),d in zip(dow,'月火水木金土日'))
trail=rail(2)+f'''  <div style="position: absolute; left: 112px; right: 0; top: 0; bottom: 0; display: flex; flex-direction: column; gap: 16px; padding: 24px 32px 24px 16px; box-sizing: border-box">
    <div style="display: flex; align-items: center; justify-content: space-between; height: 56px">
      <h1 style="margin: 0; font-size: 36px; line-height: 44px; font-weight: 800; letter-spacing: -0.5px">TRAIL</h1>
      <div role="group" aria-label="期間" style="display: flex; gap: 4px; width: 360px">
        <button style="flex: 1; height: 44px; border: 0; border-radius: 22px 10px 10px 22px; background: #ebe2d6; color: #1f1a16; font: 600 14px/20px {F}">週</button>
        <button aria-pressed="true" style="flex: 1; height: 44px; border: 0; border-radius: 999px; background: #a8330f; color: #fff; font: 600 14px/20px {F}">月</button>
        <button style="flex: 1; height: 44px; border: 0; border-radius: 10px 22px 22px 10px; background: #ebe2d6; color: #1f1a16; font: 600 14px/20px {F}">年</button>
      </div>
    </div>
    <div style="flex: 1; display: grid; grid-template-columns: 500px minmax(0, 1fr); gap: 20px; min-height: 0">
      <div style="display: flex; flex-direction: column; gap: 12px">
        <section style="display: flex; flex-direction: column; gap: 10px; padding: 16px 20px 18px; border-radius: 28px; background: #f6efe6">
          <div style="display: flex; align-items: center; justify-content: space-between">
            <button aria-label="前の月" style="width: 40px; height: 40px; border: 0; border-radius: 999px; background: transparent; color: #54463d; display: flex; align-items: center; justify-content: center">{ms("chevron_left")}</button>
            <h2 style="margin: 0; font-size: 17px; font-weight: 700">2026年 12月</h2>
            <button aria-label="次の月" style="width: 40px; height: 40px; border: 0; border-radius: 999px; background: transparent; color: #85736a; opacity: .4; display: flex; align-items: center; justify-content: center">{ms("chevron_right")}</button>
          </div>
          <div style="display: grid; grid-template-columns: repeat(7, 1fr); gap: 6px; font-size: 12px; color: #54463d; text-align: center">{''.join(f'<span>{d}</span>' for d in '月火水木金土日')}</div>
          <div role="img" aria-label="12月の轍" style="display: grid; grid-template-columns: repeat(7, 1fr); gap: 6px">{cal}</div>
          <div style="display: flex; justify-content: flex-end; align-items: center; gap: 4px; font-size: 11px; color: #54463d">少ない {''.join(f'<span style="width: 10px; height: 10px; border-radius: 3px; background: {c}"></span>' for c in LV)} 多い</div>
        </section>
        <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 8px">
          {statc('今月の合計','TOTAL',hm(38,20),'↑ 先月より 12% 多い','#1b6d3b')}
          {statc('連続記録','STREAK','18<span style="font-size: 16px; color: #54463d"> 日</span>','最長 41日 · おまもり 2')}
        </div>
        <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 8px">
          {statc('1回の平均','SESSION','38<span style="font-size: 16px; color: #54463d">m</span>','先月より 4分 長い')}
          {statc('いちばん長い','LONGEST',hm(1,52),'12/11 · 数学')}
        </div>
      </div>
      <div style="display: grid; grid-template-rows: auto auto 1fr; gap: 12px; min-height: 0">
        <section style="display: flex; flex-direction: column; gap: 12px; padding: 18px 20px; border-radius: 28px; background: #f6efe6">
          <h2 style="margin: 0; font-size: 16px; font-weight: 700">科目ごとの内訳</h2>
          <div style="display: flex; gap: 3px; height: 14px">{''.join(f'<span style="flex: {p}; border-radius: 999px; background: {c}"></span>' for n,c,p,t in subs)}</div>
          <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 6px 24px">{''.join(f'<span style="display: flex; align-items: center; gap: 8px; font-size: 14px"><span style="width: 10px; height: 10px; border-radius: 999px; background: {c}"></span><span style="flex: 1; font-weight: 600">{n}</span><span style="font-size: 12px; color: #54463d">{p}%</span><span style="font-weight: 700; font-variant-numeric: tabular-nums">{t}</span></span>' for n,c,p,t in subs)}</div>
        </section>
        <section style="display: flex; align-items: center; gap: 16px; padding: 16px 20px; border-radius: 28px; background: #f6efe6">
          <div style="display: flex; flex-direction: column"><h2 style="margin: 0; font-size: 16px; font-weight: 700">目標の達成</h2><span style="font-size: 28px; line-height: 34px; font-weight: 800">13<span style="font-size: 15px; color: #54463d"> / 15日</span></span></div>
          <div style="flex: 1; display: flex; flex-wrap: wrap; gap: 5px">{''.join(f'<span style="width: 18px; height: 18px; border-radius: {"999px" if k=="o" else "6px"}; background: {"#a8330f" if k=="o" else ("#ffb59c" if k=="x" else "#e4dacd")}"></span>' for k in "ooxoooroooooroxoor")}</div>
          {tag('87%')}
        </section>
        <section style="display: flex; flex-direction: column; gap: 8px; padding: 16px 20px; border-radius: 28px; background: #f6efe6; min-height: 0">
          <div style="display: flex; justify-content: space-between; align-items: baseline"><h2 style="margin: 0; font-size: 16px; font-weight: 700">曜日ごとの平均</h2><span style="font-size: 12px; color: #54463d">金曜がいちばん長い</span></div>
          <div role="img" aria-label="曜日ごとの平均。金曜が2時間22分でいちばん長い" style="flex: 1; display: flex; gap: 20px; padding: 0 8px; min-height: 0">{dowh}</div>
        </section>
      </div>
    </div>
  </div>
'''
open(P+'TabletTrail.dc.html','w').write(page('タブレット Trail',trail))

# ---------- TIMER ----------
t=open(P+'Timer.dc.html').read()
script=t[t.index('<script type="text/x-dc"'):t.index('</body>')].replace('"width":390,"height":844','"width":1280,"height":800')
timer=f'''  <div style="position: absolute; left: 40px; top: 32px; display: flex; align-items: center; gap: 12px">
    <a href="TabletHome.dc.html" aria-label="ホームに戻る（計測は続きます）" style="width: 48px; height: 48px; border-radius: 999px; background: #f1e9df; color: #54463d; display: flex; align-items: center; justify-content: center; text-decoration: none">{ms("keyboard_arrow_down",24)}</a>
  </div>
  <div style="position: absolute; left: 80px; top: 50px; width: 600px; height: 700px; display: flex; align-items: center; justify-content: center">
    <div style="position: relative; width: 600px; height: 600px">
      <svg width="600" height="600" viewBox="0 0 340 340" aria-hidden="true" style="position: absolute; inset: 0">
        <path d="{{{{track}}}}" fill="none" stroke="#e4dacd" stroke-width="7" stroke-linecap="round"></path>
        <path d="{{{{wave}}}}" fill="none" stroke="#a8330f" stroke-width="7" stroke-linecap="round" stroke-linejoin="round"></path>
      </svg>
      <svg width="600" height="600" viewBox="0 0 340 340" aria-hidden="true" style="position: absolute; inset: 0">
        <path d="{{{{cookie}}}}" fill="#ffdbcf"></path>
      </svg>
      <div role="timer" aria-label="残り18分42秒（25分中）" style="position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; color: #3b0900; font-variant-numeric: tabular-nums; font-size: 148px; line-height: 150px; font-weight: 750; letter-spacing: -6px">18:42</div>
    </div>
  </div>
  <div style="position: absolute; left: 740px; right: 56px; top: 0; bottom: 0; display: flex; flex-direction: column; justify-content: center; gap: 28px">
    <span style="align-self: flex-start; display: flex; align-items: center; gap: 8px; height: 40px; padding: 0 16px 0 14px; border-radius: 999px; background: #ffdbcf; color: #3b0900; font-size: 15px; line-height: 20px; font-weight: 700"><span style="width: 10px; height: 10px; border-radius: 999px; background: #a8330f"></span>数学</span>
    <h1 style="margin: -12px 0 0; font-size: 36px; line-height: 44px; font-weight: 800">集中しています</h1>
    <div style="display: flex; flex-direction: column; gap: 10px">
      <div aria-label="4セット中2セット目" style="display: flex; gap: 10px">
        <sc-for list="{{{{sets}}}}" as="s" hint-placeholder-count="4">
          <svg width="32" height="32" viewBox="0 0 28 28" aria-hidden="true"><path d="{{{{s.d}}}}" fill="{{{{s.fill}}}}" stroke="{{{{s.stroke}}}}" stroke-width="2"></path></svg>
        </sc-for>
      </div>
      <p style="margin: 0; font-size: 16px; line-height: 24px; color: #54463d">2 / 4 セット目 · 次は 5分 の休憩<br>今日の合計 <span style="font-weight: 700; color: #1f1a16">2h 36m</span>（目標 3h まで あと 24m）</p>
    </div>
    <div role="group" aria-label="計測の操作" style="display: flex; gap: 4px; height: 88px">
      <button aria-label="終了して保存する" style="width: 104px; border: 0; border-radius: 44px 16px 16px 44px; background: #ebe2d6; color: #1f1a16; display: flex; align-items: center; justify-content: center">{ms("stop",32)}</button>
      <button style="flex: 1; border: 0; border-radius: 16px; background: #a8330f; color: #fff; display: flex; align-items: center; justify-content: center; gap: 10px; font: 700 20px/24px {F}">{ms("pause",36)}一時停止</button>
      <button aria-label="休憩へ進む" style="width: 104px; border: 0; border-radius: 16px 44px 44px 16px; background: #ebe2d6; color: #1f1a16; display: flex; align-items: center; justify-content: center">{ms("skip_next",32)}</button>
    </div>
  </div>
'''
open(P+'TabletTimer.dc.html','w').write(page('タブレット 計測中',timer,script))
