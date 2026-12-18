import re,sys,os
P=__import__('os').path.join(__import__('os').path.dirname(__import__('os').path.abspath(__file__)),'../canvas/')
M={'#fbf6ee':'#1a1310','#f6efe6':'#221a16','#f1e9df':'#271f1a','#ebe2d6':'#322924','#e4dacd':'#3d332d',
'#1f1a16':'#efe0d7','#54463d':'#d8c2b7','#85736a':'#a08d83','#d9c7bc':'#53433a',
'#a8330f':'#ffb59c','#ffdbcf':'#73290f','#3b0900':'#ffdbcf','#5c2a17':'#ffb59c',
'#ffb59c':'#6a2a14','#e9805a':'#97401f','#c9522a':'#d9663f',
'#ffffff':'#561f0b','#fff':'#561f0b',
'#2c6765':'#8fd0cc','#7a4e8f':'#dcb7ee','#9a6a00':'#f0c048','#1b6d3b':'#8fd8a2'}
R={'rgba(251,246,238,':'rgba(26,19,16,','rgba(31,26,22,':'rgba(0,0,0,','rgba(59,9,0,':'rgba(0,0,0,'}
names=['Main','Start','Timer','Log','Trail','Settings']
pat=re.compile('|'.join(sorted([re.escape(k)+r'\b' for k in M],key=len,reverse=True)),re.I)
for n in names:
  src=open(P+n+'.dc.html').read().split('\n')
  out=[]
  for line in src:
    if 'lum >' in line or 'var swatches' in line: out.append(line); continue
    line=pat.sub(lambda m:M[m.group(0).lower()],line)
    for a,b in R.items(): line=line.replace(a,b)
    out.append(line)
  s='\n'.join(out)
  for m in names: s=s.replace('href="%s.dc.html"'%m,'href="%sDark.dc.html"'%m).replace('name="%s"'%m,'name="%sDark"'%m)
  s=s.replace('<title>wadachi ','<title>wadachi ダーク ',1)
  open(P+n+'Dark.dc.html','w').write(s)
  print(n, len(s))
