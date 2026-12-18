import datetime, random
P=__import__('os').path.join(__import__('os').path.dirname(__import__('os').path.abspath(__file__)),'../../canvas/')
src=open(P+'Trail.dc.html').read()
head=src[:src.index('<div style="position: relative; width: 390px; height: {{h}}')]
navs=src.index('  <div class="pb"'); nave=src.index('</x-dc>')
nav=src[navs:nave].replace('{{fab}}','#ff6f61').replace('{{fabOn}}','#1f1a16')
FONT="'Google Sans Flex', 'LINE Seed JP', sans-serif"
LV=['#e4dacd','#ffb59c','#e9805a','#c9522a','#a8330f']
SUB=[('数学','#a8330f'),('英語','#2c6765'),('物理','#7a4e8f'),('その他','#85736a')]
def seg(sel):
  out='<div role="group" aria-label="期間" style="display: flex; gap: 4px">'
  r=['22px 10px 10px 22px','10px','10px 22px 22px 10px']
  for i,t in enumerate(['週','月','年']):
    on=i==sel
    out+=f'<button {"aria-pressed=\"true\" " if on else ""}style="flex: 1; height: 44px; border: 0; border-radius: {"999px" if on else r[i]}; background: {"#a8330f" if on else "#ebe2d6"}; color: {"#fff" if on else "#1f1a16"}; font: 600 14px/20px {FONT}">{t}</button>'
  return out+'</div>'
def pager(title,next_dim=True):
  return f'''<div style="display: flex; align-items: center; justify-content: space-between">
        <button aria-label="前へ" style="width: 40px; height: 40px; border: 0; border-radius: 999px; background: transparent; color: #54463d; display: flex; align-items: center; justify-content: center"><span class="ms" aria-hidden="true">chevron_left</span></button>
        <h2 style="margin: 0; font-size: 16px; line-height: 24px; font-weight: 600">{title}</h2>
        <button aria-label="次へ" style="width: 40px; height: 40px; border: 0; border-radius: 999px; background: transparent; color: #85736a; opacity: .4; display: flex; align-items: center; justify-content: center"><span class="ms" aria-hidden="true">chevron_right</span></button>
      </div>'''
def stat(title,en,big,note,noteColor='#54463d',icon=''):
  ic=f'<span class="ms" aria-hidden="true" style="font-size: 16px">{icon}</span>' if icon else ''
  return f'''<div style="display: flex; flex-direction: column; gap: 6px; padding: 16px; border-radius: 16px; background: #ebe2d6">
        <div style="display: flex; flex-direction: column"><span style="font-size: 17px; line-height: 24px; font-weight: 800">{title}</span><span aria-hidden="true" style="font-family: 'Google Sans Code', monospace; font-size: 10px; line-height: 14px; letter-spacing: 1.4px; color: #54463d">{en}</span></div>
        <span style="font-size: 28px; line-height: 32px; font-weight: 700; letter-spacing: -0.5px; font-variant-numeric: tabular-nums; white-space: nowrap">{big}</span>
        <span style="display: flex; align-items: center; gap: 4px; font-size: 12px; line-height: 16px; font-weight: 600; color: {noteColor}">{ic}{note}</span>
      </div>'''
def hm(h,m): return f'{h}<span style="font-size: 16px; color: #54463d">h </span>{m:02d}<span style="font-size: 16px; color: #54463d">m</span>'
def page(sel,body,title):
  return head.replace('<title>Trail</title>','<title>'+title+'</title>').replace('{{h}}','844px')+f'''<div style="position: relative; width: 390px; height: 844px; overflow: hidden; background: #fbf6ee; color: #1f1a16; font-family: {FONT}">
  <div style="display: flex; flex-direction: column; gap: 20px; padding: 20px 16px 140px">
    <h1 style="margin: 0; padding: 0 4px; font-size: 32px; line-height: 40px; font-weight: 800; letter-spacing: -0.5px">TRAIL</h1>
    {seg(sel)}
{body}
  </div>
{nav}</x-dc>
<script type="text/x-dc" data-dc-script data-props='{{"$preview":{{"width":390,"height":844}}}}'>
class Component extends DCLogic {{
  renderVals() {{ return {{}}; }}
}}
</script>
</body>
</html>
'''
# ---------- WEEK ----------
days=[('月','14',[60,30,25,0]),('火','15',[45,50,0,10]),('水','16',[0,75,0,50]),('木','17',[0,0,0,0]),('金','18',[100,30,20,0]),('土','19',None),('日','20',None)]
goal=180; H=150; maxm=240
bars=''
for d,n,v in days:
  today=n=='18'
  if v is None:
    col=f'<span style="height: 24px; border-radius: 10px; border: 1px dashed #d9c7bc; box-sizing: border-box"></span>'; tot='&nbsp;'
  elif sum(v)==0:
    col=f'<span style="height: 24px; border-radius: 10px; background: #e4dacd; display: flex; align-items: center; justify-content: center; font-size: 10px; font-weight: 700; color: #54463d">休</span>'; tot='0m'
  else:
    segs=''.join(f'<span style="height: {round(m/maxm*H)}px; border-radius: 5px; background: {c}"></span>' for (nm,c),m in reversed(list(zip(SUB,v))) if m>0)
    col=f'<span style="display: flex; flex-direction: column; gap: 2px">{segs}</span>'
    t=sum(v); tot=(f'{t//60}h {t%60:02d}m' if t>=60 else f'{t}m')
  lab=f'<span style="width: 26px; height: 26px; border-radius: 999px; background: {"#a8330f" if today else "transparent"}; color: {"#fff" if today else "#54463d"}; display: flex; align-items: center; justify-content: center; font-size: 12px; font-weight: 700">{d}</span>'
  bars+=f'''<span style="flex: 1 1 0; display: flex; flex-direction: column; justify-content: flex-end; gap: 6px; height: 100%">
          <span style="font-family: 'Google Sans Code', monospace; font-size: 9px; line-height: 12px; font-weight: 600; text-align: center; white-space: nowrap; color: {"#a8330f" if today else "#54463d"}">{tot}</span>
          {col}
          <span style="display: flex; justify-content: center">{lab}</span>
        </span>'''
goaly=round(goal/maxm*H)+32
week_body=f'''    <section style="display: flex; flex-direction: column; gap: 12px; padding: 20px; border-radius: 28px; background: #f6efe6">
      {pager('12/14 – 12/20')}
      <div role="img" aria-label="今週の日ごとの勉強時間。科目ごとに積み上げ。点線は1日の目標 3時間" style="position: relative; display: flex; align-items: flex-end; gap: 8px; height: 216px">
        <span aria-hidden="true" style="position: absolute; left: -4px; right: -4px; bottom: {goaly}px; border-top: 2px dashed #a8330f; opacity: .55"></span>
        <span aria-hidden="true" style="position: absolute; right: -2px; bottom: {goaly+4}px; padding: 1px 6px; border-radius: 999px; background: #ffdbcf; color: #3b0900; font-size: 10px; font-weight: 700">目標 3h</span>
        {bars}
      </div>
      <div style="display: flex; flex-wrap: wrap; gap: 6px 14px; font-size: 11px; line-height: 14px; color: #54463d">{''.join(f'<span style="display: flex; align-items: center; gap: 4px"><span style="width: 10px; height: 10px; border-radius: 3px; background: {c}"></span>{nm}</span>' for nm,c in SUB)}</div>
    </section>

    <div style="display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px">
      {stat('今週の合計','TOTAL',hm(14,20),'先週より 2h 10m 多い','#1b6d3b','arrow_upward')}
      {stat('週の目標','WEEKLY GOAL','72<span style="font-size: 16px; color: #54463d">%</span>','20h まで あと 5h 40m')}
    </div>

    <section style="display: flex; flex-direction: column; gap: 12px">
      <h2 style="margin: 0; padding: 0 4px; font-size: 16px; line-height: 24px; font-weight: 600">科目ごとの内訳</h2>
      <div style="display: flex; gap: 3px; height: 16px"><span style="flex: 40; border-radius: 999px; background: #a8330f"></span><span style="flex: 32; border-radius: 999px; background: #2c6765"></span><span style="flex: 8; border-radius: 999px; background: #7a4e8f"></span><span style="flex: 20; border-radius: 999px; background: #85736a"></span></div>
    </section>'''
open(P+'TrailWeek.dc.html','w').write(page(0,week_body,'Trail 週'))
# ---------- YEAR ----------
random.seed(7)
start=datetime.date(2026,1,1); today=datetime.date(2026,12,18)
g0=start-datetime.timedelta(days=start.weekday())
cols=[]; d=g0
monthpos={}
while d<=datetime.date(2026,12,31):
  col=[]
  for r in range(7):
    day=d+datetime.timedelta(days=r)
    if day.year!=2026: col.append(('transparent','0')); continue
    if day.day==1: monthpos.setdefault(day.month,len(cols))
    if day>today: col.append(('transparent','1px dashed #d9c7bc')); continue
    if day==today: col.append(('#a8330f','2px solid #fbf6ee')); continue
    base=0.55+0.25*(day.month/12)
    if day.month==8: base=0.35
    x=random.random()
    l=0 if x>base+0.12 else (1 if x>base-0.1 else (2 if x>base-0.3 else (3 if x>0.12 else 4)))
    col.append((LV[l],'0'))
  cols.append(col); d+=datetime.timedelta(days=7)
n=len(cols); cw=5; gap=1
grid=''.join('<span style="display: flex; flex-direction: column; gap: 1px">'+''.join(f'<span style="width: {cw}px; height: {cw}px; border-radius: 1.5px; box-sizing: border-box; background: {bg}; outline: {o}; outline-offset: -1px"></span>' if o!='2px solid #fbf6ee' else f'<span style="width: {cw}px; height: {cw}px; border-radius: 999px; background: {bg}; box-shadow: 0 0 0 1.5px #fbf6ee, 0 0 0 3px #a8330f"></span>' for bg,o in c)+'</span>' for c in cols)
mlabels=''.join(f'<span style="position: absolute; left: {monthpos[m]*(cw+gap)}px; font-size: 9px; line-height: 12px; color: #54463d">{m}</span>' for m in range(1,13) if m in monthpos)
width=n*(cw+gap)-gap
months=[22,18,31,26,28,30,27,12,29,33,35,21]
mx=max(months)
mbars=''.join(f'''<span style="flex: 1 1 0; display: flex; flex-direction: column; align-items: center; gap: 4px">
          <span style="align-self: stretch; height: {round(v/mx*96)}px; border-radius: 6px 6px 3px 3px; background: {"#a8330f" if v==mx else ("#e9805a" if m==12 else "#ffb59c")}; {"outline: 1.5px dashed #a8330f; outline-offset: 1px; background: #ffdbcf;" if m==12 else ""}"></span>
          <span style="font-family: 'Google Sans Code', monospace; font-size: 9px; line-height: 12px; color: {"#a8330f" if v==mx else "#54463d"}; font-weight: {700 if v==mx else 500}">{m}</span>
        </span>''' for m,v in zip(range(1,13),months))
year_body=f'''    <section style="display: flex; flex-direction: column; gap: 10px; padding: 20px 12px 16px; border-radius: 28px; background: #f6efe6">
      {pager('2026年')}
      <div style="display: flex; gap: 6px; justify-content: center">
        <div aria-hidden="true" style="display: flex; flex-direction: column; gap: 1px; padding-top: 16px; font-size: 8px; line-height: 5px; color: #54463d"><span>月</span><span style="height:5px"></span><span style="height:5px"></span><span>木</span><span style="height:5px"></span><span style="height:5px"></span><span>日</span></div>
        <div style="display: flex; flex-direction: column; gap: 4px">
          <div aria-hidden="true" style="position: relative; height: 12px; width: {width}px">{mlabels}</div>
          <div role="img" aria-label="2026年の轍。1日1マス" style="display: flex; gap: {gap}px">{grid}</div>
        </div>
      </div>
      <div style="display: flex; align-items: center; justify-content: space-between; font-size: 11px; line-height: 14px; color: #54463d">
        <span>勉強した日 <b style="color: #1f1a16">241日</b> / 352日</span>
        <span style="display: flex; align-items: center; gap: 3px">少ない{''.join(f'<span style="width: 10px; height: 10px; border-radius: 3px; background: {c}"></span>' for c in LV)}多い</span>
      </div>
    </section>

    <div style="display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px">
      {stat('今年の合計','TOTAL','312<span style="font-size: 16px; color: #54463d">h</span>','1日あたり 53m')}
      {stat('いちばん長い連続','LONGEST STREAK','41<span style="font-size: 16px; color: #54463d"> 日</span>','10/24 – 12/3')}
    </div>

    <section style="display: flex; flex-direction: column; gap: 12px">
      <h2 style="margin: 0; padding: 0 4px; font-size: 16px; line-height: 24px; font-weight: 600">月ごとの合計</h2>
      <div role="img" aria-label="月ごとの合計。11月がいちばん長い" style="display: flex; flex-direction: column; gap: 8px; padding: 18px 18px 14px; border-radius: 28px; background: #f6efe6">
        <span style="font-size: 13px; line-height: 18px; color: #54463d"><b style="color: #1f1a16">11月</b>がいちばん長く 35h。8月は少なめでした。</span>
        <div style="display: flex; align-items: flex-end; gap: 6px; height: 112px">{mbars}</div>
      </div>
    </section>'''
open(P+'TrailYear.dc.html','w').write(page(2,year_body,'Trail 年'))
print(n,width)
