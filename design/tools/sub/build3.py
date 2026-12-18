import re
D=__import__('os').path.dirname(__import__('os').path.abspath(__file__))+'/'
O=__import__('os').path.join(__import__('os').path.dirname(__import__('os').path.abspath(__file__)),'../../canvas/')
head=open(D+'ehead.html').read(); nav=open(D+'nav.html').read(); road=open(D+'road.svg').read()
R=['32px 12px 12px 32px','12px','12px 32px 32px 12px']
def navf(k):
  s=nav
  for i in range(3):
    on=i==k
    s=s.replace('__CUR%d__'%i,'aria-current="page"' if on else '').replace('__R%d__'%i,'999px' if on else R[i]).replace('__B%d__'%i,'#a8330f' if on else '#ffdbcf').replace('__F%d__'%i,'#ffffff' if on else '#3b0900')
  return s.rstrip('\n')
for name,title in [('MainEmpty','Home（記録なし）'),('LogEmpty','Log（記録なし）'),('TrailEmpty','Trail（記録なし）')]:
  b=open(D+name+'.body').read()
  b=re.sub(r'@@NAV (\d)@@',lambda m:navf(int(m.group(1))),b)
  b=re.sub(r'@@ROAD (\d+) (\d+)@@',lambda m:road.replace('__W__',m.group(1)).replace('__H__',m.group(2)).rstrip('\n'),b)
  open(O+name+'.dc.html','w').write(head.replace('__TITLE__',title)+b); print(name)
