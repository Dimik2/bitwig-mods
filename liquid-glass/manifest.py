import json,sys
V=sys.argv[1]; T={}; H=[]
C='com.bitwig.graphics.mew'; D='Lcom/bitwig/graphics/mew;'; ES='Ljava/util/EnumSet;'
def t(o,n,d,kind='method'):
    k=f"{o.split('.')[-1]}-{n.strip('<>')}-{sum(ord(c)*(i+7) for i,c in enumerate(o+d))%99991}"
    T[k]={'kind':kind,'owner':o,'name':n,'descriptor':d}; return k
def hook(i,target,how,method,desc,args=None,call=None,occ=1,op=None):
    h={'id':i,'target':target,'transform':how}
    if call: h['match']={'opcode':op,'target':call,'occurrence':occ}
    h['bridge']={'method':method,'descriptor':desc,'args':args or []}; H.append(h)
R='REPLACE_INVOKE'; IV='INVOKEVIRTUAL'; II='INVOKEINTERFACE'
theme=t('egT','sxw','(Ldws;)LiK;'); setc=t(C,'oUy','(LiK;)V'); back=t('dws','a_',f'({D})V')
hook('widget-background',t('dws','oUy',f'({D})V'),R,'backing',f'(Ldws;{D})V',call=back,op=IV)
hook('plain-background',back,R,'background','(LegT;Ldws;)LiK;',call=theme,op=IV)
def colour(i,target,n=1):
    for k in range(1,n+1): hook(f'{i}-colour-{k}',target,R,'colour',f'({D}LiK;)V',call=setc,op=II)   # each replacement leaves the next call as the first
frame=t('doR','a_',f'({D})V'); hook('frame-colour',frame,R,'frameColour',f'({D}LiK;)V',call=setc,op=II)
plain=t('dAa','PDZ',f'({D}DDDD)V'); cornered=t('dAa','PDZ',f'({D}DDDD{ES})V')
hook('frame-shape',frame,R,'shape',f'(LdAa;{D}DDDD)V',call=plain,op=II)
hook('frame-corners',t('doR','t3',f'({D})V'),R,'corners',f'(LdAa;{D}Ldws;DDDD{ES})V',call=t('dAa','sxw',f'({D}Ldws;DDDD{ES})V'),op=II)
time=t('dOR','sxw',f'({D})V'); colour('time-field',time); hook('time-field-shape',time,R,'shape',f'(LdAa;{D}DDDD)V',call=plain,op=II)
num=t('dPb','sxw',f'({D})V'); colour('number-field',num); hook('number-field-shape',num,R,'shapeWithCorners',f'(LdAa;{D}DDDD{ES})V',call=cornered,op=II)
hook('device-face',t('aOX','a_',f'({D})V'),R,'gradientColour','(LegT;Ldws;)LiK;',call=theme,op=IV)
hook('device-row',t('com.bitwig.flt.widget.core.device.nB3','a_',f'({D})V'),R,'gradientColour','(LegT;Ldws;)LiK;',call=theme,op=IV)
for i,o,n in(('scene','beK',1),('group-scene','beD',2),('track-colour-row','beY',1),('launcher-surround','bdJ',1),('panel-aad','aAd',1),('panel-acg','aCg',1),('panel-ajh','aJh',1)):
    colour(i,t(o,'a_',f'({D})V'),n)
slot=t('bcQ','sxw',f'({D}ZLfx;)V'); colour('launcher-slot',slot,3)
hook('launcher-slot-end',slot,'INSERT_BEFORE_FINAL_RETURN','done','()V',[])
div=t('dXW','sxw',f'({D}LiK;)V')
hook('divider-enter',div,'INSERT_AT_ENTRY','enter',f'(Ldws;{D})V',['this','arg1']); colour('divider',div)
hook('divider-end',div,'INSERT_BEFORE_FINAL_RETURN','done','()V',[])
lane=t('com.bitwig.flt.widget.core.timeline.zNp','sxw',f'({D}DDLcom/bitwig/base/geom/PPh;)V')
hook('lane-enter',lane,'INSERT_AT_ENTRY','enter',f'(Ldws;{D})V',['this','arg1'])
hook('lane-base',lane,R,'lane',f'({D}DDDDLiK;)V',call=t(C,'sxw','(DDDDLiK;)V'),op=II)
hook('scroll-shadow',t('dVk','sxw',f'({D}Lcom/bitwig/base/geom/xF;I)V'),R,'scrollShadow','(LegT;Ldws;)LiK;',call=theme,op=IV)
meter=t('aFy','sxw',f'({D})V')
hook('meter-track',meter,R,'meterTrack',f'({D}LiK;)V',call=setc,op=II)
hook('meter-track-fill',meter,R,'lastFill',f'({D})V',call=t(C,'Nr','()V'),op=II)
for i,o in(('midi-light','dJn'),('midi-light-track','dJm')):
    hook(i,t(o,'sxw',f'({D}LdJh;)V'),R,'light','(LiK;LiK;F)LiK;',call=t('iK','sxw','(LiK;F)LiK;'),op=IV)
for i,o,n,d in(('sampler','aup','sxw',f'({D})V'),('sampler-area','aup','sxw',f'({D}Lcom/bitwig/base/geom/PPh;LiK;)V'),('graph','avx','oUy',f'({D})V'),('range-display','bAT','sxw',f'({D})V')):
    x=t(o,n,d); colour(i,x); hook(i+'-fill',x,R,'lastFill',f'({D})V',call=t(C,'Nr','()V'),op=II)
BTN=f'({D}Ldws;DDDDLjava/util/EnumSet;LiK;)V'; btn=t('egG','sxw',BTN); G='com.bitwig.graphics.Gvk'
hook('button',btn,'INSERT_AT_ENTRY','button','(Ldws;LiK;)V',['arg2','arg12'])
for k in range(3): hook(f'button-colour-{k+1}',btn,R,'buttonColour','(Lcom/bitwig/graphics/Gvk;DLiK;)V',call=t(G,'sxw','(DLiK;)V'),op=II)
knob=t('dOI','sxw',f'({D})V')
hook('knob-body',knob,R,'knob',f'(Lcom/bitwig/graphics/IbV;{D}DD)V',call=t('com.bitwig.graphics.IbV','PDZ',f'({D}DD)V'),op=II)
hook('knob-ring',knob,R,'knobRing',f'({D}LiK;)V',call=setc,op=II)
OUT=f'({D}Ldws;DDDD{ES})V'
for i,o,occ in(('filled-1','dAe',1),('filled-2','dAe',1),('filled','dAe',1),('gradient-1','dAg',1),('gradient-2','dAg',1),('line','dAi',1),('square-1','dAd',1),('square-2','dAd',1),('square','dAd',1),('plain','dAh',2)):
    hook('outline-'+i,t(o,'PDZ',OUT),R,'outline','(LegT;Ldws;)LiK;',call=theme,op=IV,occ=occ)
hook('grid-label',t('com.bitwig.flt.widget.core.timeline.yMk','sxw',f'({D}Lcom/bitwig/base/geom/PPh;DD)V'),R,'textPatch',f'({D}LiK;)V',call=setc,op=II)
hook('cue-name',t('brq','sxw',f'({D}LNUv;DZZDDDD)V'),R,'textPatch',f'({D}LiK;)V',call=setc,op=II)
for i,o,d in(('notice','ecx','(LMQg;)V'),('message','dNR','(LWtU;)V')):
    x=t(o,'PDZ',d); hook(i+'-building',x,'INSERT_AT_ENTRY','building','(Ldws;)V',['this'])
    hook(i+'-title',x,R,'notificationTitle','(LegZ;Ljava/lang/String;)LegT;',call=t('egZ','sxw','(Ljava/lang/String;)LegT;'),op=IV)
    if o=='ecx': hook(i+'-text',x,R,'notificationText','(LegZ;)LegT;',call=t('egZ','cGX','()LegT;'),op=IV)
    else: hook(i+'-close',x,R,'notificationClose','(LdBm;Ljava/lang/String;)V',call=t('dBm','z31','(Ljava/lang/String;)V'),op=IV)
    hook(i+'-details',x,R,'notificationDetails','(LegZ;)LegT;',call=t('egZ','Mnm','()LegT;'),op=IV)
group=t('dws','sxw',f'({D}D)V'); whole=t('dws','oUy',f'({D})V')
hook('fading',group,R,'fading',f'(Ldws;{D})V',call=whole,op=IV,occ=2)
hook('fade',group,R,'fade',f'(Lcom/bitwig/graphics/IbV;{D}DDD)V',call=t('com.bitwig.graphics.IbV','sxw',f'({D}DDD)V'),op=II)
made=t('dom','<init>','(Ldok;Ldws;J)V'); laid=t('dom','sxw',f'({D}Lcom/bitwig/base/geom/PPh;)V'); I='com.bitwig.graphics.IbV'
hook('snapshot',made,R,'snapshot',f'(Ldws;{D}D)V',call=group,op=IV)
hook('layer-made',made,'INSERT_BEFORE_FINAL_RETURN','layerMade','(Ldom;)V',['this'])
hook('layer',laid,'INSERT_AT_ENTRY','layer','(Ldom;)V',['this'])
hook('layer-solid',laid,R,'layerSolid',f'(Lcom/bitwig/graphics/IbV;{D}DD)V',call=t(I,'PDZ',f'({D}DD)V'),op=II)
hook('layer-faded',laid,R,'layerFaded',f'(Lcom/bitwig/graphics/IbV;{D}DDD)V',call=t(I,'sxw',f'({D}DDD)V'),op=II)
hook('popup-opened',t('dvT','PFc','()V'),'INSERT_BEFORE_FINAL_RETURN','opened','(LdvT;)V',['this'])
hook('timeline-picture',t('dqc','sxw',f'({D}D)V'),R,'timelinePicture','(Lrp2;)Z',call=t('rp2','getBoolValue','()Z'),op=II)
hook('window-canvas',t('com.bitwig.graphics.render_commands.vTe','sxw',f'(){D}'),'INSERT_AT_ENTRY','beforeRepaint','(Lcom/bitwig/graphics/zvK;)V',['this'])
m={'manifest_version':2,'mod':{'id':'liquid-glass','name':'Interface: Liquid Glass','version':V,'author':'BADWOR7H',
 'description':"Turns Bitwig's grey interface into see-through glass on macOS: Liquid Glass, frosted blur or your wallpaper's tint behind the window, with separate opacity for panels, lists, devices, buttons and menus. macOS only.",
 'area':'Interface','documentation':'readme','tags':['glass','transparency','interface','look','macOS']},
 'built_against':{'bitwig_version':'6.1.10','platform':'macos','architecture':'universal'},
 'targets':T,'hooks':H,'opens':[back,whole],
 'helper':{'jar':'helper.jar','class':'io.github.badwor7h.glass.SeeThrough'},
 'requires':[{'id':'preferences-composition-framework','min_version':'1.0.0'}],
 'resources':{'readme':{'kind':'file','path':'README.md','media_type':'text/markdown'}},
 'registrations':[{'id':'preferences','consumer':'preferences-composition-framework','descriptor':'preferences.properties','jar':'helper.jar'}]}
json.dump(m,open(sys.argv[2],'w'),indent=1,ensure_ascii=False); print(len(H),'hooks',len(T),'targets')
