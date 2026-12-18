import re
D=__import__('os').path.dirname(__import__('os').path.abspath(__file__))+'/'
O=__import__('os').path.join(__import__('os').path.dirname(__import__('os').path.abspath(__file__)),'../../canvas/')
head=open(D+'head.html').read(); hdr=open(D+'header.html').read(); dial=open(D+'dial.html').read(); dj=open(D+'dial.js').read()
for name,title in [('Subjects','科目'),('SubjectEdit','科目の編集'),('Goal','目標の設定'),('Pomodoro','ポモドーロの設定'),('Reminders','リマインダー')]:
  b=open(D+name+'.body').read()
  b=re.sub(r'@@HEADER (.*?)\|(.*?)@@',lambda m:hdr.replace('__H__',m.group(1)).replace('__EN__',m.group(2)).rstrip('\n'),b)
  b=re.sub(r'@@DIAL (.*?)@@',lambda m:dial.replace('__L__',m.group(1)).rstrip('\n'),b)
  b=b.replace('@@DIALJS@@',dj.rstrip('\n'))
  out='GoalSet' if name=='Goal' else ('PomodoroSet' if name=='Pomodoro' else name)
  open(O+out+'.dc.html','w').write(head.replace('__TITLE__',title)+b)
  print(out)
