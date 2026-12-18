import re
D=__import__('os').path.dirname(__import__('os').path.abspath(__file__))+'/'
O=__import__('os').path.join(__import__('os').path.dirname(__import__('os').path.abspath(__file__)),'../../canvas/')
head=open(D+'head.html').read(); card=open(D+'card.html').read(); nj=open(D+'notif.js').read()
SVG='<svg width="14" height="14" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2.5l2.3 1.6 2.8-.2 1.1 2.6 2.4 1.4-.4 2.8 1.3 2.5-1.9 2.1-.1 2.8-2.7.7-1.6 2.3-2.6-1-2.6 1-1.6-2.3-2.7-.7-.1-2.8L3.6 13l1.3-2.5-.4-2.8 2.4-1.4 1.1-2.6 2.8.2z" fill="#fff"/><path d="M11 7.5 8.2 16.5M13 7.5l2.8 9" stroke="#a8330f" stroke-width="2" stroke-linecap="round"/></svg>'
card=card.replace(' html="{{ICON}}"></span>','>'+SVG+'</span>')
for name,title in [('NotifyKinds','計測中の通知（種類）'),('NotifyShade','通知シェード'),('NotifyLock','ロック画面'),('NotifyHeadsUp','切り替えの通知')]:
  b=open(D+name+'.body').read()
  b=re.sub(r'@@CARD (.*?)@@',lambda m:card.replace('__SH__',m.group(1)).rstrip('\n'),b)
  b=b.replace('@@NOTIFJS@@',nj.rstrip('\n'))
  open(O+name+'.dc.html','w').write(head.replace('__TITLE__',title)+b); print(name)
